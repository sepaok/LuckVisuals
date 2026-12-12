package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.Sfx;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Spirit Kill: własny duszek-koniczynka spada na miejsce zabójstwa i uderza falą. */
public final class Spirit {
    private Spirit() {}

    private static boolean active, slammed;
    private static long start, dur;
    private static double ax, ay, az;
    private static Meshes.Mesh ball;

    public static void start(LivingEntity e) {
        Module m = Modules.SPIRIT;
        active = true; slammed = false; start = System.currentTimeMillis();
        dur = (long) (2200 / m.n("speed").value);
        ax = e.getX(); ay = e.getY(); az = e.getZ();
        if (m.b("sound").value) Sfx.play(SoundEvents.AMETHYST_BLOCK_CHIME, m.n("volume").f(), 0.7f);
        if (ball == null) ball = Meshes.sphere(90);
    }

    public static void clear() { active = false; }

    public static void render(GuiGraphics g, Minecraft mc) {
        if (!active) return;
        Module m = Modules.SPIRIT;
        long now = System.currentTimeMillis();
        double t = (now - start) / (double) dur;
        if (t >= 1) { active = false; return; }
        double sc = m.n("scale").value;
        int main = Palette.rgb(m.m("color").index, Palette.phase());
        double hover = ay + 3.2 * sc;

        // fazy: 0–.35 pojawienie i unoszenie, .35–.55 zamach, .55–.65 uderzenie, reszta fala i zanik
        double y, squash = 1, appear;
        if (t < 0.35) { double k = t / 0.35; appear = k; y = hover + Math.sin(now / 120.0) * 0.08 * sc - (1 - k) * 0.8; }
        else if (t < 0.55) { double k = (t - 0.35) / 0.2; appear = 1; y = hover + k * 0.6 * sc; }
        else if (t < 0.65) { double k = (t - 0.55) / 0.1; appear = 1; y = hover + 0.6 * sc - (hover + 0.6 * sc - (ay + 0.5 * sc)) * k * k; }
        else { appear = 1; y = ay + 0.5 * sc; squash = 0.65 + 0.35 * Math.min(1, (t - 0.65) / 0.1); }
        double fade = t > 0.82 ? 1 - (t - 0.82) / 0.18 : 1;

        if (!slammed && t >= 0.65) {
            slammed = true;
            if (m.b("sound").value) {
                Sfx.play(SoundEvents.ANVIL_LAND, m.n("volume").f() * 0.6f, 0.8f);
                Sfx.play(SoundEvents.GENERIC_EXPLODE, m.n("volume").f() * 0.35f, 1.4f);
            }
        }

        Fx3D.begin(g, mc);
        double R = 0.45 * sc;
        // ciało – świecąca kula
        for (int i = 0; i < ball.n; i++) {
            double px = ball.x[i] * R, py = ball.y[i] * R * squash, pz = ball.z[i] * R;
            int c = Fx3D.shade(Fx3D.blend(main, 0xFFFFFF, 0.25), 0.55 + 0.6 * ball.shade[i]);
            Fx3D.dot(ax + px, y + py, az + pz, 0.07 * sc * appear * fade, c, 0.4);
        }
        // oczy – dwie ciemne kropki z przodu (w stronę kamery)
        double ex = mc.gameRenderer.getMainCamera().position().x - ax, ez = mc.gameRenderer.getMainCamera().position().z - az;
        double el = Math.max(0.001, Math.hypot(ex, ez)); ex /= el; ez /= el;
        for (int s = -1; s <= 1; s += 2) {
            double ox = ex * R * 0.9 + (-ez) * s * R * 0.35, oz = ez * R * 0.9 + ex * s * R * 0.35;
            Fx3D.dot(ax + ox, y + R * 0.15 * squash, az + oz, 0.13 * sc * appear * fade, 0x04140A, 0);
        }
        // aureola
        for (int i = 0; i < 36; i++) {
            double a = i * Math.PI * 2 / 36 + now / 700.0;
            Fx3D.dot(ax + Math.cos(a) * R * 0.9, y + R * 1.35 * squash, az + Math.sin(a) * R * 0.9, 0.05 * sc * fade, 0xFFD54A, 0.8);
        }
        // krążące listki koniczyny (po 4 kropkowe płatki)
        for (int k = 0; k < 4; k++) {
            double a = now / 500.0 + k * Math.PI / 2, orbit = R * 1.9 * (t < 0.55 ? 1 : 1 - (t - 0.55) * 1.2 * 0);
            double lcx = ax + Math.cos(a) * orbit, lcz = az + Math.sin(a) * orbit, lcy = y + Math.sin(a * 2 + k) * 0.15;
            for (int i = 0; i < 14; i++) {
                double b = i * Math.PI * 2 / 14, lr = 0.17 * sc;
                Fx3D.dot(lcx + Math.cos(b) * lr * Math.cos(a + Math.PI / 2) , lcy + Math.sin(b) * lr * 0.9,
                        lcz + Math.cos(b) * lr * Math.sin(a + Math.PI / 2), 0.045 * sc * appear * fade, Fx3D.shade(main, 0.8 + 0.3 * Math.sin(b)), 0.6);
            }
        }
        // cień na ziemi i smuga podczas spadania
        if (t < 0.65) {
            double sh = 0.35 * sc * (1 - Math.min(1, (y - ay) / (4 * sc)) * 0.5);
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI * 2 / 24;
                Fx3D.dot(ax + Math.cos(a) * sh, ay + 0.03, az + Math.sin(a) * sh, 0.05, 0x0A2A14, 0);
            }
        }
        if (t >= 0.55 && t < 0.65) {
            for (int i = 0; i < 12; i++) {
                double yy = y + (i + 1) * 0.28 * sc;
                Fx3D.dot(ax, yy, az, 0.12 * sc * (1 - i / 12.0), Fx3D.blend(main, 0xFFFFFF, 0.5), 0.8);
            }
        }
        // fala uderzeniowa (dwa pierścienie)
        if (t >= 0.65) {
            double k = Math.min(1, (t - 0.65) / 0.25);
            for (int ring = 0; ring < 2; ring++) {
                double rr = (0.4 + 3.6 * sc * (k - ring * 0.12)) ;
                if (rr < 0.2) continue;
                int n = (int) (rr * 22);
                double a1 = 1 - Math.max(0, k - 0.5) * 2;
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / n;
                    Fx3D.dot(ax + Math.cos(a) * rr, ay + 0.05, az + Math.sin(a) * rr, 0.10 * a1 * fade + 0.01, ring == 0 ? main : 0xFFFFFF, 0.9);
                }
            }
        }
        Fx3D.flush(g);
    }
}
