package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.CombatState;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Target Aura: świecące pierścienie, runy i słupy światła 3D wokół celu. */
public final class TargetAura {
    private TargetAura() {}

    private static LivingEntity cur;
    private static long born, lastSeen;

    public static void render(GuiGraphics g, Minecraft mc, float partial) {
        Module m = Modules.TARGET_AURA;
        if (!m.on() || mc.level == null || mc.player == null) return;
        long now = System.currentTimeMillis();
        LivingEntity t = null;
        if (m.b("aim").value) {
            Entity e = mc.crosshairPickEntity;
            if (e instanceof LivingEntity le && le != mc.player && !le.isRemoved() && le.isAlive()) t = le;
        }
        if (t == null && m.b("hit").value) {
            LivingEntity h = CombatState.target();
            if (h != null && !h.isRemoved() && h.isAlive()) t = h;
        }
        if (t != null) {
            if (t != cur) { cur = t; born = now; }
            lastSeen = now;
        } else if (cur != null && (now - lastSeen > 350 || cur.isRemoved() || !cur.isAlive())) {
            cur = null;
        }
        if (cur == null) return;

        double in = Math.min(1, (now - born) / 300.0);
        double out = t != null ? 1 : Math.max(0, 1 - (now - lastSeen) / 350.0);
        double alpha = in * out;
        if (alpha < 0.03) return;

        Fx3D.begin(g, mc);
        aura(mc, cur, m, alpha, partial);
        Fx3D.flush(g);
    }

    /** Rysuje aurę wokół dowolnej istoty według ustawień modułu (Target Aura / Player Aura). */
    public static void aura(Minecraft mc, LivingEntity e, Module m, double alpha, float partial) {
        long now = System.currentTimeMillis();
        double x = Mth.lerp(partial, e.xo, e.getX()), y = Mth.lerp(partial, e.yo, e.getY()), z = Mth.lerp(partial, e.zo, e.getZ());
        double r = (e.getBbWidth() * 0.5 + 0.45) * m.n("radius").value * (0.7 + 0.3 * Math.min(1.0, alpha));
        double speed = m.n("speed").value, thick = m.n("thickness").value * 0.032 * alpha, glow = m.n("glow").value * alpha;
        double time = now / 1000.0 * speed;
        double ph = Palette.phase();
        int c1 = Palette.rgb(m.m("color").index, ph), c2 = Palette.rgb(m.m("color2").index, ph);
        int layers = m.n("layers").i();
        int style = m.m("look").index;
        double h = e.getBbHeight();

        switch (style) {
            case 1: rune(x, y + 0.02, z, r, time, thick, glow, c1, c2, layers, m); break;
            case 2: halo(x, y + 0.02, z, r, time, thick, glow, c1, c2, layers, m); break;
            case 3: pillar(x, y, z, r, h, time, thick, glow, c1, c2, layers, m); break;
            case 4: crown(x, y + h + 0.25, z, r, time, thick, glow, c1, c2, layers, m); break;
            case 5: orbit(x, y, z, r, h, time, thick, glow, c1, c2, m); break;
            default: swirl(x, y, z, r, h, time, m.n("thickness").value, alpha, c1, c2, layers, e.getBbWidth());
        }
    }

    // ───────── Swirl: świecące wstęgi owijające postać + krąg na ziemi ─────────
    private static final double[][] ORBITS = { // pochylenie x, pochylenie z, wysokość (ułamek), faza
            {0.42, 0.12, 0.58, 0.3}, {-0.35, 0.30, 0.42, 2.4}, {0.12, -0.48, 0.74, 4.4}, {-0.20, -0.25, 0.25, 1.4}};

    // obrys postaci na ekranie: to, co jest za nią, przygasa (GUI nie ma testu głębokości)
    private static double bodyX, bodyTop, bodyBottom, bodyHalf, bodyDepth;

    private static double hiding(double x, double y, double z) {
        if (!Fx3D.project(x, y, z)) return 1;
        boolean behind = Fx3D.lastDepth() > bodyDepth && Math.abs(Fx3D.lastX() - bodyX) < bodyHalf
                && Fx3D.lastY() > bodyTop && Fx3D.lastY() < bodyBottom;
        return behind ? 0.12 : 1;
    }

    private static void band(double x1, double y1, double z1, double x2, double y2, double z2, double width, int rgb, double a) {
        int alpha = (int) (a * hiding((x1 + x2) / 2, (y1 + y2) / 2, (z1 + z2) / 2));
        Fx3D.ribbon(x1, y1, z1, x2, y2, z2, width, rgb, alpha);
    }

    private static void swirl(double x, double y, double z, double r, double h, double time, double thick, double alpha,
                              int c1, int c2, int layers, double width) {
        bodyHalf = -1;
        if (Fx3D.project(x, y + h * 0.5, z)) {
            bodyX = Fx3D.lastX(); bodyDepth = Fx3D.lastDepth();
            bodyHalf = width * 0.55 * Fx3D.screenFocal() / bodyDepth;
            double half = h * 0.5 * Fx3D.screenFocal() / bodyDepth;
            bodyTop = Fx3D.lastY() - half; bodyBottom = Fx3D.lastY() + half;
        }
        // krąg na ziemi
        int n = 48;
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n, b = (i + 1) * Math.PI * 2 / n;
            double ca = Math.cos(a), sa = Math.sin(a), cb = Math.cos(b), sb = Math.sin(b);
            double R = r * 1.25, in = r * 0.9;
            band(x + ca * R, y + 0.03, z + sa * R, x + cb * R, y + 0.03, z + sb * R, 0.34 * thick, c1, 75 * alpha);
            band(x + ca * R, y + 0.03, z + sa * R, x + cb * R, y + 0.03, z + sb * R, 0.07 * thick, Fx3D.blend(c1, 0xFFFFFF, 0.5), 230 * alpha);
            band(x + ca * in, y + 0.03, z + sa * in, x + cb * in, y + 0.03, z + sb * in, 0.04 * thick, c2, 140 * alpha);
        }
        // wstęgi z jasną głową i gasnącym ogonem
        int ribbons = Math.min(ORBITS.length, layers + 1), seg = 30;
        for (int k = 0; k < ribbons; k++) {
            double[] o = ORBITS[k];
            int col = k % 2 == 0 ? c1 : c2;
            double head = time * (2.2 + k * 0.25) + o[3];
            double yc = y + h * o[2] + 0.08 * Math.sin(time * 1.4 + k * 2);
            double px = 0, py = 0, pz = 0;
            for (int i = 0; i <= seg; i++) {
                double a = head - 4.8 * i / seg, cx = Math.cos(a) * r, cz = Math.sin(a) * r;
                double nx = x + cx, ny = yc + cx * o[1] + cz * o[0], nz = z + cz;
                if (i > 0) {
                    double fd = 1 - (i - 1) / (double) seg;
                    band(px, py, pz, nx, ny, nz, 0.32 * thick * (0.35 + 0.65 * fd), col, 135 * fd * alpha);
                    band(px, py, pz, nx, ny, nz, 0.085 * thick * (0.3 + 0.7 * fd), Fx3D.blend(col, 0xFFFFFF, 0.65 * fd), 255 * fd * alpha);
                }
                px = nx; py = ny; pz = nz;
            }
            double cx = Math.cos(head) * r, cz = Math.sin(head) * r;
            double hx = x + cx, hy = yc + cx * o[1] + cz * o[0], hz = z + cz;
            double vis = hiding(hx, hy, hz) * alpha;
            Fx3D.sprite(hx, hy, hz, 0.5 * thick, 0f, Sprites.ORB, col, (int) (230 * vis));
            Fx3D.sprite(hx, hy, hz, 0.2 * thick, 0f, Sprites.ORB, 0xFFFFFF, (int) (255 * vis));
        }
    }

    private static void circle(double x, double y, double z, double r, double size, int c, double glow, double a0, double a1) {
        int n = Math.max(16, (int) (Math.abs(a1 - a0) * r / (size * 0.8)));
        for (int i = 0; i < n; i++) {
            double a = a0 + (a1 - a0) * i / n;
            Fx3D.dot(x + Math.cos(a) * r, y, z + Math.sin(a) * r, size, c, glow);
        }
    }

    private static void sweep(double x, double y, double z, double r, double time, double size, int c, double glow) {
        double head = time * 2.4;
        int n = 26;
        for (int i = 0; i < n; i++) {
            double k = i / (double) n, a = head - k * 1.5;
            Fx3D.dot(x + Math.cos(a) * r, y + 0.005, z + Math.sin(a) * r, size * (1.9 - k * 1.2), Fx3D.blend(0xFFFFFF, c, k), glow + 1.0 - k);
        }
    }

    private static void rune(double x, double y, double z, double r, double time, double size, double glow, int c1, int c2, int layers, Module m) {
        circle(x, y, z, r, size, c1, glow, 0, Math.PI * 2);
        circle(x, y, z, r * 0.78, size * 0.7, c2, glow * 0.6, 0, Math.PI * 2);
        if (m.b("ticks").value) {
            // pas znaczników przypominających runy między pierścieniami
            int n = (int) (36 * r + 20);
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI * 2 / n + time * 0.45;
                double hsh = Math.sin(i * 12.9898) * 43758.5453; hsh -= Math.floor(hsh);
                double len = 0.35 + 0.65 * hsh;
                double r0 = r * 0.82, r1 = r0 + (r * 0.14) * len;
                if (hsh < 0.18) continue;
                Fx3D.line(x + Math.cos(a) * r0, y, z + Math.sin(a) * r0, x + Math.cos(a) * r1, y, z + Math.sin(a) * r1, size * 0.8, Fx3D.blend(c1, c2, hsh), glow * 0.7);
            }
        }
        if (layers >= 2) {
            int d = 14;
            for (int i = 0; i < d; i++) {
                double a = -time * 0.8 + i * Math.PI * 2 / d;
                circle(x, y, z, r * 0.62, size * 0.6, c2, glow * 0.4, a, a + 0.22);
            }
        }
        if (layers >= 3) circle(x, y, z, r * 1.12, size * 0.5, c2, glow * 0.4, time, time + Math.PI * 1.2);
        if (m.b("sweep").value) sweep(x, y, z, r, time, size, c1, glow);
    }

    private static void halo(double x, double y, double z, double r, double time, double size, double glow, int c1, int c2, int layers, Module m) {
        for (int l = 0; l < layers; l++) {
            double rr = r * (1 - l * 0.2), ss = size * (1 - l * 0.15);
            circle(x, y + l * 0.01, z, rr, ss, l == 0 ? c1 : c2, glow, 0, Math.PI * 2);
        }
        if (m.b("sweep").value) sweep(x, y, z, r, time, size, c1, glow);
        if (m.b("ticks").value) {
            for (int i = 0; i < 6; i++) {
                double a = time * 0.6 + i * Math.PI / 3;
                Fx3D.dot(x + Math.cos(a) * r * 1.15, y, z + Math.sin(a) * r * 1.15, size * 1.6, c2, glow + 0.4);
            }
        }
    }

    private static void pillar(double x, double y, double z, double r, double h, double time, double size, double glow, int c1, int c2, int layers, Module m) {
        circle(x, y + 0.02, z, r, size, c1, glow, 0, Math.PI * 2);
        if (m.b("sweep").value) sweep(x, y + 0.02, z, r, time, size, c1, glow);
        int beams = 6 + layers * 3;
        for (int b = 0; b < beams; b++) {
            double a = b * Math.PI * 2 / beams + time * 0.35;
            double hsh = Math.sin(b * 78.233) * 43758.5453; hsh -= Math.floor(hsh);
            double top = h * (0.7 + 0.8 * hsh);
            int steps = (int) (top / (size * 1.3));
            for (int i = 0; i < steps; i++) {
                double k = i / (double) steps;
                double yy = y + 0.04 + k * top + 0.12 * Math.sin(time * 2 + b);
                Fx3D.dot(x + Math.cos(a) * r * (1 - k * 0.15), yy, z + Math.sin(a) * r * (1 - k * 0.15), size * (1 - k * 0.65), Fx3D.shade(Fx3D.blend(c1, c2, k), 1.0 - k * 0.35), glow * (1 - k));
            }
        }
    }

    private static void crown(double x, double y, double z, double r, double time, double size, double glow, int c1, int c2, int layers, Module m) {
        double rr = r * 0.62;
        circle(x, y, z, rr, size, c1, glow, 0, Math.PI * 2);
        int sp = 8;
        for (int i = 0; i < sp; i++) {
            double a = time * 0.9 + i * Math.PI * 2 / sp;
            double bx = x + Math.cos(a) * rr, bz = z + Math.sin(a) * rr;
            Fx3D.line(bx, y, bz, bx, y + 0.22 + 0.05 * Math.sin(time * 3 + i), bz, size * 0.9, c2, glow);
        }
        if (layers >= 2) circle(x, y + 0.08, z, rr * 0.75, size * 0.7, c2, glow * 0.6, 0, Math.PI * 2);
    }

    private static void orbit(double x, double y, double z, double r, double h, double time, double size, double glow, int c1, int c2, Module m) {
        circle(x, y + 0.02, z, r, size * 0.8, c1, glow * 0.6, 0, Math.PI * 2);
        for (int o = 0; o < 3; o++) {
            for (int tr = 0; tr < 12; tr++) {
                double a = time * 2.2 + o * Math.PI * 2 / 3 - tr * 0.07;
                double yy = y + h * (0.5 + 0.42 * Math.sin(time * 1.3 + o * 2.1 - tr * 0.05));
                Fx3D.dot(x + Math.cos(a) * r, yy, z + Math.sin(a) * r, size * (2.6 - tr * 0.17), Fx3D.blend(c1, c2, tr / 12.0), tr == 0 ? glow + 0.6 : glow * 0.3);
            }
        }
    }
}
