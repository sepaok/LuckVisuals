package pl.sepaok.luckvisuals.lyrics;

import pl.sepaok.luckvisuals.module.Modules;

/**
 * Wspólny stan muzyki dla 3D Lyrics i Dynamic Island: wygładzony zegar odtwarzania i bieżąca linia.
 * Wywoływany z wątku renderowania; nic tu nie blokuje.
 */
public final class Music {
    private Music() {}

    public static MediaWatcher.Info info;
    public static LyricsProvider.Line[] lines;
    public static String key = "";
    public static double position;
    public static int index = -1;
    public static long trackChanged, lineChanged;
    /** true, gdy w tej klatce nastąpiło przewinięcie (nie płynne przejście do kolejnej linii). */
    public static int seekCount;

    private static long lastNanos;
    private static MediaWatcher.Info seen;

    public static void update() {
        long nanos = System.nanoTime();
        double dt = Math.min(0.25, (nanos - lastNanos) / 1e9);
        if (dt < 0.002) return; // już policzone w tej klatce
        lastNanos = nanos;

        info = MediaWatcher.get();
        if (info == null) { seen = null; key = ""; lines = null; index = -1; return; }
        long now = System.currentTimeMillis();
        boolean fresh = false;
        if (info != seen) { // nowy odczyt z systemu (co ok. 400 ms), nie co klatkę
            seen = info;
            String k = info.key();
            fresh = !k.equals(key);
            if (fresh) { key = k; trackChanged = now; index = -1; lines = null; }
            lines = LyricsProvider.get(info.artist, info.title, info.end, Modules.LYRICS.b("online").value);
        }

        // zegar: płynie sam, a drobne błędy systemowe są korygowane stopniowo (bez cofania linii)
        double real = info.position() + Modules.LYRICS.n("offset").value / 1000.0;
        double predicted = position + (info.playing ? dt : 0);
        double error = real - predicted;
        boolean seek = fresh || Math.abs(error) > 1.5;
        position = seek ? real : predicted + Math.max(-dt * 0.5, Math.min(dt * 0.5, error));

        int idx = indexFor(position);
        if (idx != index) {
            if (seek || idx < index - 1 || idx > index + 1) seekCount++;
            index = idx;
            lineChanged = now;
        }
    }

    private static int indexFor(double pos) {
        if (lines == null) return -1;
        int lo = 0, hi = lines.length - 1, ans = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (lines[mid].t <= pos) { ans = mid; lo = mid + 1; } else hi = mid - 1;
        }
        return ans;
    }

    public static String line() {
        return lines != null && index >= 0 && index < lines.length ? lines[index].text : "";
    }
}
