package pl.sepaok.luckvisuals.lyrics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Teksty z czasami: najpierw lokalny plik .lrc, potem (opcjonalnie) LRCLIB. Wyniki są cache'owane. */
public final class LyricsProvider {
    private LyricsProvider() {}

    private static final Logger LOG = LoggerFactory.getLogger("luckvisuals-lyrics");

    public static final class Line {
        public final double t;
        public final String text;
        Line(double t, String text) { this.t = t; this.text = text; }
    }

    private static final Map<String, Line[]> cache = new ConcurrentHashMap<>();
    private static final Map<String, String> states = new ConcurrentHashMap<>();
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "luckvisuals-lyrics-fetch"); t.setDaemon(true); return t; });
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private static final Pattern STAMP = Pattern.compile("\\[(\\d+):(\\d+(?:[.:]\\d+)?)]");

    private static final Map<String, Long> retryAt = new ConcurrentHashMap<>();

    public static String state(String key) { return states.getOrDefault(key, ""); }

    /** Zwraca teksty, jeśli są w cache; w przeciwnym razie zleca pobranie w tle i zwraca null. */
    public static Line[] get(String artist, String title, double duration, boolean online) {
        String key = artist + "|" + title;
        Long retry = retryAt.get(key);
        if (retry != null && System.currentTimeMillis() > retry) { retryAt.remove(key); forget(key); }
        Line[] c = cache.get(key);
        if (c != null) return c;
        if (cache.size() > 200) { cache.clear(); states.clear(); retryAt.clear(); }
        if (states.putIfAbsent(key, "szukam tekstu…") != null) return null;
        EXEC.submit(() -> {
            try {
                Line[] res = local(artist, title);
                if (res == null && online) res = fetch(artist, title, duration);
                if (res == null || res.length == 0) { cache.put(key, new Line[0]); states.put(key, online ? "brak tekstu z czasami" : "brak lokalnego pliku .lrc"); }
                else { cache.put(key, res); states.put(key, "tekst: " + res.length + " linii"); }
            } catch (Exception e) {
                LOG.warn("[lyrics] błąd pobierania ({}): {}", key, e.toString());
                states.put(key, "błąd sieci: " + e.getClass().getSimpleName());
                cache.put(key, new Line[0]);
                retryAt.put(key, System.currentTimeMillis() + 60_000);
            }
        });
        return null;
    }

    public static void forget(String key) { cache.remove(key); states.remove(key); }

    private static String sanitize(String s) { return s.replaceAll("[\\\\/:*?\"<>|]", "_").trim(); }

    private static Line[] local(String artist, String title) {
        try {
            Path f = FabricLoader.getInstance().getConfigDir().resolve("luckvisuals").resolve("lyrics").resolve(sanitize(artist + " - " + title) + ".lrc");
            if (Files.exists(f)) return parse(Files.readString(f, StandardCharsets.UTF_8));
        } catch (Exception e) { LOG.warn("[lyrics] lokalny plik: {}", e.toString()); }
        return null;
    }

    private static String clean(String t) {
        return t.replaceAll("(?i)\\s*[\\(\\[](feat|ft|with|remaster|remastered|live|radio edit|official)[^\\)\\]]*[\\)\\]]", "")
                .replaceAll("(?i)\\s*-\\s*(remaster(ed)?( \\d{4})?|\\d{4} remaster(ed)?|radio edit|single version)$", "").trim();
    }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    private static String http(String url) throws Exception {
        HttpRequest rq = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8))
                .header("User-Agent", "LuckVisuals/0.5 (https://github.com/sepaok/LuckVisuals)").GET().build();
        HttpResponse<String> rs = HTTP.send(rq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return rs.statusCode() == 200 ? rs.body() : null;
    }

    private static Line[] fetch(String artist, String title, double dur) throws Exception {
        String a = artist.split("[,;]")[0].trim(), t = clean(title);
        // 1) dokładne dopasowanie z czasem trwania
        String body = http("https://lrclib.net/api/get?artist_name=" + enc(a) + "&track_name=" + enc(t) + (dur > 0 ? "&duration=" + Math.round(dur) : ""));
        Line[] r = synced(body);
        if (r != null) return r;
        // 2) wyszukiwanie
        body = http("https://lrclib.net/api/search?track_name=" + enc(t) + "&artist_name=" + enc(a));
        if (body != null) {
            JsonElement el = JsonParser.parseString(body);
            if (el.isJsonArray()) {
                JsonArray arr = el.getAsJsonArray();
                for (JsonElement e : arr) { r = synced(e.toString()); if (r != null) return r; }
            }
        }
        body = http("https://lrclib.net/api/search?q=" + enc(a + " " + t));
        if (body != null) {
            JsonElement el = JsonParser.parseString(body);
            if (el.isJsonArray()) for (JsonElement e : el.getAsJsonArray()) { r = synced(e.toString()); if (r != null) return r; }
        }
        return null;
    }

    private static Line[] synced(String json) {
        if (json == null) return null;
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            if (!o.has("syncedLyrics") || o.get("syncedLyrics").isJsonNull()) return null;
            Line[] l = parse(o.get("syncedLyrics").getAsString());
            return l.length > 0 ? l : null;
        } catch (Exception e) { return null; }
    }

    static Line[] parse(String lrc) {
        List<Line> out = new ArrayList<>();
        for (String raw : lrc.split("\\r?\\n")) {
            Matcher m = STAMP.matcher(raw);
            List<Double> times = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                double mins = Double.parseDouble(m.group(1)), secs = Double.parseDouble(m.group(2).replace(':', '.'));
                times.add(mins * 60 + secs);
                end = m.end();
            }
            if (times.isEmpty()) continue;
            String text = raw.substring(end).trim();
            for (double t : times) out.add(new Line(t, text));
        }
        out.sort((x, y) -> Double.compare(x.t, y.t));
        return out.toArray(new Line[0]);
    }
}
