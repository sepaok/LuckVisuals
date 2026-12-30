package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Random;

/** Świecąca smuga za graczem, obracające się własne symbole, iskry i pierścień pod nogami. */
public final class Trail {
    private Trail() {}

    private record Point(double x, double y, double z, long at) {}
    private record Mark(double x, double y, double z, double vx, double vy, double vz, int kind, double size, double spin, long at, long life) {}

    private static final ArrayDeque<Point> path = new ArrayDeque<>();
    private static final ArrayDeque<Mark> marks = new ArrayDeque<>();
    private static final Random RNG = new Random();
    private static Object level;

    public static void render(Minecraft mc, float partial) {
        Module m = Modules.TRAILS;
        Player p = mc.player;
        if (!m.on() || p == null || mc.level == null || mc.level != level) {
            path.clear(); marks.clear(); level = mc.level;
            return;
        }
        long now = System.currentTimeMillis(), life = (long) (m.n("length").value * 1000);
        double x = Mth.lerp(partial, p.xo, p.getX()), y = Mth.lerp(partial, p.yo, p.getY()), z = Mth.lerp(partial, p.zo, p.getZ());

        Point last = path.peekLast();
        double moved = last == null ? 0 : Math.sqrt((x - last.x) * (x - last.x) + (y - last.y) * (y - last.y) + (z - last.z) * (z - last.z));
        if (moved > 4) { path.clear(); marks.clear(); last = null; } // teleport
        if (last == null || moved > 0.12) {
            path.add(new Point(x, y, z, now));
            if (last != null && !p.isInvisible()) spawn(m, x, y, z, now, life);
        }
        while (!path.isEmpty() && now - path.peekFirst().at > life) path.removeFirst();
        marks.removeIf(k -> now - k.at >= k.life);
        if (p.isInvisible()) return;

        int main = Palette.rgb(m.m("color")), second = Palette.rgb(m.m("color2"));
        double width = m.n("width").value;

        // smuga: szeroka poświata, kolor i jasny rdzeń, dwa poziomy (nogi i pas)
        Point prev = null;
        for (Point q : path) {
            if (prev != null) {
                double f = 1 - (now - q.at) / (double) life;
                for (double h : new double[]{0.12, 0.85}) {
                    double w = width * f * (h < 0.5 ? 1 : 0.55);
                    Fx3D.ribbon(prev.x, prev.y + h, prev.z, q.x, q.y + h, q.z, 0.42 * w, main, (int) (70 * f));
                    Fx3D.ribbon(prev.x, prev.y + h, prev.z, q.x, q.y + h, q.z, 0.14 * w, main, (int) (210 * f));
                    Fx3D.ribbon(prev.x, prev.y + h, prev.z, q.x, q.y + h, q.z, 0.045 * w, Fx3D.blend(main, 0xFFFFFF, 0.65), (int) (240 * f));
                }
            }
            prev = q;
        }

        // symbole i iskry
        double[] r = Fx3D.right(), u = Fx3D.up();
        for (Iterator<Mark> it = marks.iterator(); it.hasNext() && !Fx3D.full(); ) {
            Mark k = it.next();
            double age = (now - k.at) / 1000.0, f = 1 - (now - k.at) / (double) k.life;
            double mx = k.x + k.vx * age, my = k.y + k.vy * age, mz = k.z + k.vz * age;
            int alpha = (int) (255 * Math.min(1, f * 1.6)), rgb = k.kind % 2 == 0 ? main : second;
            if (k.kind == 4) Fx3D.dotA(mx, my, mz, k.size * 0.45 * f, rgb, alpha, 1.0);
            else symbol(k.kind, mx, my, mz, k.size * (0.6 + 0.4 * f), k.spin * age, r, u, rgb, alpha);
        }

        // pulsujący pierścień pod nogami
        if (m.b("ring").value) {
            double t = (now % 100000) / 1000.0, pulse = (t * 0.9) % 1.0;
            ring(x, y + 0.04, z, 0.62, t * 1.6, main, 235, 0.06 * width);
            ring(x, y + 0.04, z, 0.45, -t * 2.2, second, 150, 0.03 * width);
            ring(x, y + 0.04, z, 0.62 + pulse * 0.6, 0, main, (int) (160 * (1 - pulse)), 0.04 * width);
        }
    }

    private static void spawn(Module m, double x, double y, double z, long now, long life) {
        for (int i = 0; i < m.n("symbols").i(); i++) {
            marks.add(new Mark(x + rnd(0.35), y + 0.1 + RNG.nextDouble() * 1.1, z + rnd(0.35), rnd(0.25), 0.05 + RNG.nextDouble() * 0.3, rnd(0.25),
                    RNG.nextInt(5), 0.07 + RNG.nextDouble() * 0.08, rnd(5), now, (long) (life * (0.6 + RNG.nextDouble() * 0.6))));
        }
        while (marks.size() > 110) marks.removeFirst();
    }

    private static double rnd(double range) { return (RNG.nextDouble() * 2 - 1) * range; }

    /** 0 romb, 1 krzyżyk, 2 trójkąt, 3 kółko z kropką; zawsze przodem do kamery. */
    private static void symbol(int kind, double x, double y, double z, double s, double a, double[] r, double[] u, int rgb, int alpha) {
        double w = s * 0.22;
        if (kind == 1) {
            for (int i = 0; i < 2; i++) edge(x, y, z, s, a + i * Math.PI / 2, a + i * Math.PI / 2 + Math.PI, r, u, w, rgb, alpha);
            return;
        }
        int sides = kind == 0 ? 4 : kind == 2 ? 3 : 10;
        for (int i = 0; i < sides; i++) edge(x, y, z, s, a + i * Math.PI * 2 / sides, a + (i + 1) * Math.PI * 2 / sides, r, u, w, rgb, alpha);
        if (kind == 3) Fx3D.dotA(x, y, z, s * 0.4, rgb, alpha, 0);
    }

    private static void edge(double x, double y, double z, double s, double a, double b, double[] r, double[] u, double w, int rgb, int alpha) {
        double ax = Math.cos(a) * s, ay = Math.sin(a) * s, bx = Math.cos(b) * s, by = Math.sin(b) * s;
        Fx3D.ribbon(x + r[0] * ax + u[0] * ay, y + r[1] * ax + u[1] * ay, z + r[2] * ax + u[2] * ay,
                x + r[0] * bx + u[0] * by, y + r[1] * bx + u[1] * by, z + r[2] * bx + u[2] * by, w, rgb, alpha);
    }

    /** Pierścień z przerwami, żeby było widać obrót. */
    private static void ring(double x, double y, double z, double radius, double turn, int rgb, int alpha, double width) {
        int n = 36;
        for (int i = 0; i < n; i++) {
            if (turn != 0 && i % 12 >= 10) continue;
            double a = turn + i * Math.PI * 2 / n, b = turn + (i + 1) * Math.PI * 2 / n;
            Fx3D.ribbon(x + Math.cos(a) * radius, y, z + Math.sin(a) * radius, x + Math.cos(b) * radius, y, z + Math.sin(b) * radius, width, rgb, alpha);
        }
    }
}
