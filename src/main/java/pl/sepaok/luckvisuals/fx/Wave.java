package pl.sepaok.luckvisuals.fx;

import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Rozchodzące się fale: Hit Wave (przy trafieniu) i Block Shockwave (przy blokach). */
public final class Wave {
    private Wave() {}

    private static final class W { double x, y, z, maxR; long start, dur; int color; boolean vertical; }
    private static final List<W> waves = new ArrayList<>();

    public static void spawn(double x, double y, double z, double maxR, long durMs, int color, boolean vertical) {
        W w = new W(); w.x = x; w.y = y; w.z = z; w.maxR = maxR; w.dur = durMs; w.color = color; w.vertical = vertical; w.start = System.currentTimeMillis();
        waves.add(w);
        if (waves.size() > 12) waves.remove(0);
    }

    public static void clear() { waves.clear(); }

    public static void render() {
        if (waves.isEmpty()) return;
        long now = System.currentTimeMillis();
        Iterator<W> it = waves.iterator();
        while (it.hasNext()) {
            W w = it.next();
            double t = (now - w.start) / (double) w.dur;
            if (t >= 1) { it.remove(); continue; }
            double e = 1 - Math.pow(1 - t, 3), r = w.maxR * e, fade = 1 - t;
            double size = 0.07 * fade + 0.015;
            int n = Math.max(14, (int) (r * 16));
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI * 2 / n;
                double c = Math.cos(a) * r, s = Math.sin(a) * r;
                if (w.vertical) Fx3D.dot(w.x + c, w.y + s * 0.0 + 0.0, w.z + s, size, Fx3D.blend(w.color, 0xFFFFFF, t * 0.4), 0.8 * fade);
                else Fx3D.dot(w.x + c, w.y + 0.03, w.z + s, size, Fx3D.blend(w.color, 0xFFFFFF, t * 0.4), 0.8 * fade);
            }
            if (w.vertical) { // druga fala pionowa (kula „bąbla”)
                int m = Math.max(10, (int) (r * 10));
                for (int i = 0; i < m; i++) {
                    double a = i * Math.PI * 2 / m;
                    Fx3D.dot(w.x + Math.cos(a) * r, w.y + Math.sin(a) * r * 0.6, w.z, size * 0.8, w.color, 0.5 * fade);
                }
            }
        }
    }
}
