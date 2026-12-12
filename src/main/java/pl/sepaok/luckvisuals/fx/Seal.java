package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Jump Seal: magiczny krąg (pieczęć) rysowany na ziemi po skoku. */
public final class Seal {
    private Seal() {}

    private static final class S { double x, y, z; long start; int color; int shape; }
    private static final List<S> seals = new ArrayList<>();

    public static void spawn(double x, double y, double z) {
        Module m = Modules.JUMP_SEAL;
        S s = new S();
        s.x = x; s.y = y + 0.03; s.z = z; s.start = System.currentTimeMillis();
        s.color = Palette.rgb(m.m("color").index, Palette.phase());
        s.shape = m.m("shape").index;
        seals.add(s);
        if (seals.size() > 6) seals.remove(0);
    }

    public static void clear() { seals.clear(); }

    public static void render(GuiGraphics g, Minecraft mc) {
        if (seals.isEmpty()) return;
        Module m = Modules.JUMP_SEAL;
        double R = m.n("radius").value, dur = m.n("duration").value * 1000, spin = m.n("spin").value;
        double thick = m.n("thickness").value * 0.045, glow = m.n("glow").value;
        int layers = m.n("layers").i();
        long now = System.currentTimeMillis();
        Fx3D.begin(g, mc);
        Iterator<S> it = seals.iterator();
        while (it.hasNext()) {
            S s = it.next();
            double t = (now - s.start) / dur;
            if (t >= 1) { it.remove(); continue; }
            double grow = 1 - Math.pow(1 - Math.min(1, t / 0.25), 3);   // szybkie rozwinięcie
            double fade = t < 0.6 ? 1 : 1 - (t - 0.6) / 0.4;              // zanikanie na końcu
            for (int l = 0; l < layers; l++) {
                double rr = R * grow * (1 - l * 0.28);
                double rot = (now / 1000.0) * spin * (l % 2 == 0 ? 1 : -1) + l * 0.6;
                shape(s, s.shape, rr, rot, thick * fade, s.color, glow * fade, l);
            }
        }
        Fx3D.flush(g);
    }

    private static void ring(S s, double r, double size, int c, double glow, double a0, double a1) {
        int n = Math.max(12, (int) (Math.abs(a1 - a0) * r / (size * 0.7)));
        for (int i = 0; i < n; i++) {
            double a = a0 + (a1 - a0) * i / n;
            Fx3D.dot(s.x + Math.cos(a) * r, s.y, s.z + Math.sin(a) * r, size, c, glow);
        }
    }

    private static void seg(S s, double r, double a, double b, double rot, double size, int c, double glow) {
        Fx3D.line(s.x + Math.cos(a + rot) * r, s.y, s.z + Math.sin(a + rot) * r,
                s.x + Math.cos(b + rot) * r, s.y, s.z + Math.sin(b + rot) * r, size, c, glow);
    }

    private static void shape(S s, int shape, double r, double rot, double size, int c, double glow, int layer) {
        if (size < 0.004 || r < 0.05) return;
        int bright = Fx3D.blend(c, 0xFFFFFF, 0.35);
        double pi2 = Math.PI * 2;
        switch (shape) {
            case 1: // gwiazda (pentagram)
                ring(s, r, size, c, glow, 0, pi2);
                for (int i = 0; i < 5; i++) seg(s, r * 0.97, i * pi2 / 5, ((i + 2) % 5) * pi2 / 5, rot, size, bright, glow);
                break;
            case 2: { // koniczyna – cztery płatki
                ring(s, r * 1.0, size * 0.8, c, glow, 0, pi2);
                for (int k = 0; k < 4; k++) {
                    double a = rot + k * Math.PI / 2;
                    double pcx = s.x + Math.cos(a) * r * 0.45, pcz = s.z + Math.sin(a) * r * 0.45, pr = r * 0.34;
                    int n = Math.max(14, (int) (pr * 22));
                    for (int i = 0; i < n; i++) {
                        double b = i * pi2 / n;
                        Fx3D.dot(pcx + Math.cos(b) * pr, s.y, pcz + Math.sin(b) * pr, size, bright, glow);
                    }
                }
                break;
            }
            case 3: // heksagram
                ring(s, r, size, c, glow, 0, pi2);
                for (int i = 0; i < 3; i++) seg(s, r * 0.97, i * pi2 / 3, ((i + 1) % 3) * pi2 / 3 + (i == 2 ? pi2 : 0) - pi2 / 3 * 0, rot, size, bright, glow);
                for (int i = 0; i < 3; i++) seg(s, r * 0.97, i * pi2 / 3 + Math.PI, ((i + 1) % 3) * pi2 / 3 + Math.PI, rot, size, bright, glow);
                break;
            case 4: { // spirala
                int n = (int) (60 + r * 40);
                for (int i = 0; i < n; i++) {
                    double t = i / (double) n, a = rot + t * pi2 * 2.5, rr = r * t;
                    Fx3D.dot(s.x + Math.cos(a) * rr, s.y, s.z + Math.sin(a) * rr, size * (0.7 + t * 0.5), Fx3D.blend(c, 0xFFFFFF, t * 0.5), glow);
                }
                break;
            }
            default: // pierścień z ząbkami
                ring(s, r, size, c, glow, 0, pi2);
                ring(s, r * 0.82, size * 0.7, bright, glow, rot, rot + pi2);
                for (int i = 0; i < 12; i++) {
                    double a = rot + i * pi2 / 12;
                    Fx3D.line(s.x + Math.cos(a) * r * 0.82, s.y, s.z + Math.sin(a) * r * 0.82,
                            s.x + Math.cos(a) * r, s.y, s.z + Math.sin(a) * r, size * 0.8, bright, glow);
                }
        }
    }
}
