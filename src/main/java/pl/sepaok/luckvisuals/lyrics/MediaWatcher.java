package pl.sepaok.luckvisuals.lyrics;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Odczyt aktualnie granego utworu z Windows (SMTC) przez długo żyjący proces PowerShell. Działa tylko na Windows. */
public final class MediaWatcher {
    private MediaWatcher() {}

    private static final Logger LOG = LoggerFactory.getLogger("luckvisuals-lyrics");

    public static final class Info {
        public final String title, artist, app;
        public final double pos, end;
        public final boolean playing;
        public final long updatedUtc, anchorLocal;
        Info(String title, String artist, String app, double pos, double end, boolean playing, long updatedUtc, long anchorLocal) {
            this.title = title; this.artist = artist; this.app = app; this.pos = pos; this.end = end;
            this.playing = playing; this.updatedUtc = updatedUtc; this.anchorLocal = anchorLocal;
        }
        /** Aktualna pozycja w sekundach (ekstrapolowana od ostatniej aktualizacji systemu). */
        public double position() {
            if (!playing) return pos;
            long now = System.currentTimeMillis();
            long ref = (updatedUtc > 0 && updatedUtc <= now + 2000 && now - updatedUtc < 6L * 3600_000L) ? updatedUtc : anchorLocal;
            double p = pos + (now - ref) / 1000.0;
            return end > 0 && p > end ? end : Math.max(0, p);
        }
        public String key() { return artist + "|" + title; }
    }

    private static volatile Info info;
    private static volatile String status = "wyłączone";
    private static Process proc;
    private static Thread reader;

    public static Info get() { return info; }
    public static String status() { return status; }

    private static final String SCRIPT = String.join("\r\n",
            "$ErrorActionPreference = 'Stop'",
            "[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding $false",
            "Add-Type -AssemblyName System.Runtime.WindowsRuntime",
            "$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]",
            "$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime]",
            "$artKey = ''; $artData = ''; $artTries = 0",
            "$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]",
            "function Await($op, $type) {",
            "  $m = $asTaskGeneric.MakeGenericMethod($type)",
            "  $t = $m.Invoke($null, @($op))",
            "  $null = $t.Wait(-1)",
            "  $t.Result",
            "}",
            "$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])",
            "[Console]::Out.WriteLine('{\"state\":\"ready\"}')",
            "[Console]::Out.Flush()",
            "while ($true) {",
            "  $line = '{\"state\":\"none\"}'",
            "  try {",
            "    $pick = $null; $pickPlaying = $false",
            "    foreach ($s in $mgr.GetSessions()) {",
            "      $playing = ([int]$s.GetPlaybackInfo().PlaybackStatus -eq 4)",
            "      if ($s.SourceAppUserModelId -like '*Spotify*') { $pick = $s; break }",
            "      if ($null -eq $pick -or ($playing -and -not $pickPlaying)) { $pick = $s; $pickPlaying = $playing }",
            "    }",
            "    if ($null -ne $pick) {",
            "      $props = Await ($pick.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])",
            "      $tl = $pick.GetTimelineProperties()",
            "      $pb = $pick.GetPlaybackInfo()",
            "      $o = [ordered]@{ state = 'ok'; title = [string]$props.Title; artist = [string]$props.Artist; app = [string]$pick.SourceAppUserModelId;",
            "        pos = [double]$tl.Position.TotalSeconds; end = [double]$tl.EndTime.TotalSeconds; status = [int]$pb.PlaybackStatus;",
            "        updated = [int64]$tl.LastUpdatedTime.ToUnixTimeMilliseconds() }",
            "      $line = ($o | ConvertTo-Json -Compress)",
            "      $k = [string]$props.Artist + '|' + [string]$props.Title",
            "      if ($k -ne $artKey) { $artKey = $k; $artTries = 0 }",
            "      if ($artTries -lt 8 -and $null -ne $props.Thumbnail) {",
            "        $artTries++",
            "        try {",
            "          $null = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]",
            "          $ras = Await ($props.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])",
            "          $read = [System.IO.WindowsRuntimeStreamExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsStreamForRead' -and $_.GetParameters().Count -eq 1 } | Select-Object -First 1",
            "          $net = $read.Invoke($null, @($ras))",
            "          $ms = New-Object System.IO.MemoryStream",
            "          $net.CopyTo($ms)",
            "          $b64 = [Convert]::ToBase64String($ms.ToArray())",
            "          $net.Dispose(); $ms.Dispose()",
            "          if ($b64.Length -gt 0 -and $b64.Length -lt 4000000 -and ($artTries -eq 1 -or $b64 -ne $artData)) {",
            "            $artData = $b64",
            "            [Console]::Out.WriteLine((@{ state = 'art'; key = $k; data = $b64 } | ConvertTo-Json -Compress))",
            "          }",
            "        } catch { }",
            "      }",
            "    }",
            "  } catch { $line = (@{ state = 'error'; message = [string]$_.Exception.Message } | ConvertTo-Json -Compress) }",
            "  [Console]::Out.WriteLine($line)",
            "  [Console]::Out.Flush()",
            "  Start-Sleep -Milliseconds 400",
            "}");

    private static volatile boolean running;
    private static int generation;

    /** Nie blokuje: plik skryptu i proces powstają w osobnym wątku. */
    public static synchronized void start() {
        if (running) return;
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) { status = "tylko Windows"; return; }
        running = true;
        int gen = ++generation;
        status = "uruchamianie PowerShell…";
        reader = new Thread(() -> launch(gen), "luckvisuals-media");
        reader.setDaemon(true);
        reader.start();
    }

    private static void launch(int gen) {
        try {
            Path dir = FabricLoader.getInstance().getConfigDir().resolve("luckvisuals");
            Files.createDirectories(dir);
            Path script = dir.resolve("media-watcher.ps1");
            Files.writeString(script, SCRIPT, StandardCharsets.UTF_8);
            Process p;
            synchronized (MediaWatcher.class) {
                if (gen != generation) return; // w międzyczasie wyłączono
                p = new ProcessBuilder("powershell.exe", "-NoLogo", "-NoProfile", "-NonInteractive",
                        "-ExecutionPolicy", "Bypass", "-File", script.toAbsolutePath().toString()).start();
                proc = p;
            }
            Thread err = new Thread(() -> {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getErrorStream(), StandardCharsets.UTF_8))) {
                    String l;
                    while ((l = r.readLine()) != null) if (!l.isBlank()) LOG.warn("[lyrics] powershell stderr: {}", l);
                } catch (Exception ignored) {}
            }, "luckvisuals-media-err");
            err.setDaemon(true);
            err.start();
            readLoop(p);
        } catch (Exception e) {
            status = "błąd startu: " + e.getMessage();
            LOG.error("[lyrics] nie udało się uruchomić PowerShell", e);
        }
    }

    public static synchronized void stop() {
        generation++;
        running = false;
        if (proc != null) { proc.destroyForcibly(); proc = null; }
        info = null;
        status = "wyłączone";
    }

    private static void readLoop(Process p) {
        Info prev = null;
        int misses = 0;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.isEmpty() && line.charAt(0) == '\uFEFF') line = line.substring(1);
                if (line.isBlank()) continue;
                JsonObject o;
                try { o = JsonParser.parseString(line).getAsJsonObject(); } catch (Exception e) { LOG.warn("[lyrics] nieczytelna linia ({} znaków)", line.length()); continue; }
                String st = o.has("state") ? o.get("state").getAsString() : "";
                switch (st) {
                    case "ready": status = "połączono z systemem (brak utworu)"; break;
                    case "none": // chwilowy brak (np. między utworami) nie czyści ekranu
                        if (++misses >= 5) { info = null; prev = null; status = "nic nie gra (uruchom Spotify)"; }
                        break;
                    case "art": Cover.decode(o.get("key").getAsString(), o.get("data").getAsString()); break;
                    case "error": status = "błąd odczytu: " + (o.has("message") ? o.get("message").getAsString() : "?"); LOG.warn("[lyrics] {}", status); break;
                    case "ok": {
                        misses = 0;
                        String title = o.get("title").getAsString(), artist = o.get("artist").getAsString(), app = o.get("app").getAsString();
                        double pos = o.get("pos").getAsDouble(), end = o.get("end").getAsDouble();
                        boolean playing = o.get("status").getAsInt() == 4;
                        long upd = o.get("updated").getAsLong(), now = System.currentTimeMillis();
                        long anchor = now;
                        if (prev != null && prev.title.equals(title) && prev.artist.equals(artist) && prev.pos == pos) anchor = prev.anchorLocal;
                        prev = new Info(title, artist, app, pos, end, playing, upd, anchor);
                        info = prev;
                        status = (playing ? "gra: " : "pauza: ") + artist + " – " + title;
                        break;
                    }
                    default: break;
                }
            }
        } catch (Exception e) {
            status = "proces PowerShell zakończony";
            LOG.warn("[lyrics] pętla odczytu zakończona: {}", e.toString());
        }
    }
}
