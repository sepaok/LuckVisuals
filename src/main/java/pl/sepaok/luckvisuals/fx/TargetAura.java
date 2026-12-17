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
        int style = m.m("style").index;
        double h = e.getBbHeight();

        switch (style) {
            case 1: halo(x, y + 0.02, z, r, time, thick, glow, c1, c2, layers, m); break;
            case 2: pillar(x, y, z, r, h, time, thick, glow, c1, c2, layers, m); break;
            case 3: crown(x, y + h + 0.25, z, r, time, thick, glow, c1, c2, layers, m); break;
            case 4: orbit(x, y, z, r, h, time, thick, glow, c1, c2, m); break;
            default: rune(x, y + 0.02, z, r, time, thick, glow, c1, c2, layers, m);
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
