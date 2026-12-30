package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Health HUD, powiadomienia (toasty) i śnieg na ekranie – własne implementacje. */
public final class HudMore {
    private HudMore() {}

    // ───────── Health HUD ─────────
    private static float hpAnim = 20f, foodAnim = 20f;

    public static void health(GuiGraphics g, Minecraft mc, int W, int H) {
        Module m = Modules.HEALTH_HUD;
        Font f = mc.font;
        var p = mc.player;
        float hp = p.getHealth(), max = Math.max(1f, p.getMaxHealth()), abs = p.getAbsorptionAmount();
        hpAnim += (hp - hpAnim) * Anim.k(0.2f);
        int food = p.getFoodData().getFoodLevel();
        foodAnim += (food - foodAnim) * Anim.k(0.2f);
        int w = m.n("width").i(), h = 16 + (m.b("hunger").value ? 12 : 0) + (m.b("xp").value ? 8 : 0);
        int x = W / 2 - w / 2 + m.n("x").i(), y = H - 62 - h;
        HudLayout.bounds("health", x, y, w, h);
        Draw.panel(g, x, y, w, h);
        float frac = Math.min(1f, hp / max), shown = Math.min(1f, hpAnim / max);
        int hc = frac > 0.5f ? Theme.accent() : (frac > 0.25f ? Theme.YELLOW : Theme.RED);
        Draw.bar(g, x + 10, y + 5, w - 20, 6, shown, Theme.a(hc, 110));   // opóźniona warstwa
        Draw.bar(g, x + 10, y + 5, w - 20, 6, frac, hc);
        if (abs > 0) Draw.bar(g, x + 10, y + 5, w - 20, 2, Math.min(1f, abs / max), 0xFFFFD54A);
        String s = String.format("%.0f", hp) + (abs > 0 ? " +" + (int) abs : "");
        Draw.str(g, f, s, x + w / 2 - f.width(s) / 2, y + 4, Theme.TEXT, true);
        int yy = y + 14;
        if (m.b("hunger").value) {
            Draw.bar(g, x + 10, yy, w - 20, 4, foodAnim / 20f, 0xFFE0A63A);
            yy += 8;
            int armor = p.getArmorValue();
            if (armor > 0 && m.b("armor").value) Draw.str(g, f, "⛨" + armor, x + w - 10 - f.width("⛨" + armor), yy - 12, Theme.custom() ? Theme.icon() : Theme.TEXT_DIM, false);
        }
        if (m.b("xp").value) {
            Draw.bar(g, x + 10, yy + 1, w - 20, 3, p.experienceProgress, 0xFF7CFFB0);
            if (p.experienceLevel > 0) Draw.centered(g, f, String.valueOf(p.experienceLevel), x + w / 2, yy - 6, Theme.accent(), true);
        }
    }

    // ───────── Notifications ─────────
    private static final class Toast { String text; long start; int color; }
    private static final List<Toast> toasts = new ArrayList<>();

    public static void notify(String text, int rgb) {
        if (!Modules.NOTIFICATIONS.on()) return;
        Toast t = new Toast(); t.text = text; t.start = System.currentTimeMillis(); t.color = rgb;
        toasts.add(t);
        if (toasts.size() > 5) toasts.remove(0);
    }

    public static void notifications(GuiGraphics g, Minecraft mc, int W, int H) {
        Module m = Modules.NOTIFICATIONS;
        Font f = mc.font;
        long now = System.currentTimeMillis(), life = (long) (m.n("duration").value * 1000);
        int y = H - 110;
        int bx = W - 110, bw = 104;
        HudLayout.bounds("notify", bx, y - 28, bw, 26);
        Iterator<Toast> it = toasts.iterator();
        float base = Theme.alpha;
        while (it.hasNext()) {
            Toast t = it.next();
            long age = now - t.start;
            long fade = pl.sepaok.luckvisuals.fx.TextFx.duration();
            if (age > life + fade) { it.remove(); continue; }
            float in = Math.min(1f, age / 220f), gone = age > life ? (age - life) / (float) fade : 0f, out = 1f - gone;
            int w = f.width(t.text) + 24, h = 18;
            int x = (int) (W - w - 6 + (1f - in) * (w + 10));
            Theme.alpha = base * Math.max(0f, Math.min(in, out));
            g.pose().pushMatrix();
            Draw.panel(g, x, y - h, w, h);
            Draw.fill(g, x + 3, y - h + 4, x + 5, y - 4, 0xFF000000 | t.color);
            pl.sepaok.luckvisuals.fx.TextFx.draw(g, f, t.text, x + 11, y - h + 5, i -> Theme.TEXT, base, true, gone);
            g.pose().popMatrix();
            y -= Math.round((h + 4) * Math.min(in, out));
        }
        Theme.alpha = base;
    }

    // ───────── Snow ─────────
    private static float[] fx, fy, fs, fp;
    private static final Random R = new Random(7);

    public static void snow(GuiGraphics g, Minecraft mc, int W, int H) {
        Module m = Modules.SNOW;
        int n = m.n("density").i();
        if (fx == null || fx.length != n) {
            fx = new float[n]; fy = new float[n]; fs = new float[n]; fp = new float[n];
            for (int i = 0; i < n; i++) { fx[i] = R.nextFloat(); fy[i] = R.nextFloat(); fs[i] = 0.4f + R.nextFloat() * 0.9f; fp[i] = R.nextFloat() * 6.28f; }
        }
        float speed = m.n("speed").f(), wind = m.n("wind").f(), size = m.n("size").f();
        long now = System.currentTimeMillis();
        float dt = Math.min(0.05f, (now - lastSnow) / 1000f);
        lastSnow = now;
        int rgb = m.m("color").index == 3 ? 0xFFFFFF : Palette.rgb(m.m("color").index, Palette.phase());
        pl.sepaok.luckvisuals.fx.Sprites.begin();
        for (int i = 0; i < n; i++) {
            fy[i] += dt * 0.09f * speed * fs[i];
            fx[i] += dt * (wind * 0.03f + (float) Math.sin(now / 1500.0 + fp[i]) * 0.012f) * fs[i];
            if (fy[i] > 1f) { fy[i] = -0.02f; fx[i] = R.nextFloat(); }
            if (fx[i] > 1.02f) fx[i] -= 1.04f; if (fx[i] < -0.02f) fx[i] += 1.04f;
            int s = Math.max(1, Math.round(size * fs[i] * 1.6f));
            int px = (int) (fx[i] * W), py = (int) (fy[i] * H);
            int a = (int) (110 + 120 * fs[i] / 1.3f);
            pl.sepaok.luckvisuals.fx.Sprites.draw(g, pl.sepaok.luckvisuals.fx.Sprites.FLAKE, px, py, s * 2.6f, now / 1400f + fp[i], Theme.a(rgb, Math.min(255, a)));
        }
        pl.sepaok.luckvisuals.fx.Sprites.end(g);
    }
    private static long lastSnow = System.currentTimeMillis();

    // ───────── Edge Glow ─────────
    public static void edgeGlow(GuiGraphics g, Minecraft mc, int W, int H) {
        Module m = Modules.EDGE_GLOW;
        int size = m.n("size").i();
        double inten = m.n("intensity").value;
        if (m.b("pulse").value) inten *= 0.75 + 0.25 * Math.sin(System.currentTimeMillis() / 500.0);
        int rgb = Palette.rgb(m.m("color").index, Palette.phase());
        if (m.b("low_hp").value && mc.player.getHealth() <= 6f) { rgb = 0xE0463A; inten = Math.max(inten, 0.9); }
        int a = (int) Math.min(255, 150 * inten);
        int c0 = (a << 24) | rgb, c1 = rgb & 0xFFFFFF;
        g.fillGradient(0, 0, W, size, c0, c1);
        g.fillGradient(0, H - size, W, H, c1, c0);
        int steps = Math.max(4, Math.min(10, size / 4)), sw = Math.max(1, size / steps);
        for (int i = 0; i < steps; i++) {
            float f = 1f - i / (float) steps;
            int ca = (int) (a * f * f);
            Draw.fill(g, i * sw, size, i * sw + sw, H - size, (ca << 24) | rgb);
            Draw.fill(g, W - i * sw - sw, size, W - i * sw, H - size, (ca << 24) | rgb);
        }
    }

    // ───────── Color Grading ─────────
    private static final int[][] LOOKS = {
            {0xFFB347, 0xFF5E3A}, {0x5CC8FF, 0x3A5CFF}, {0x39E07A, 0x0B5A3A}, {0xFF9A3A, 0xFF4F9A}, {0xA66CFF, 0x3A2A8A}, {0xFF6A9A, 0x8A2A5A}};

    public static void colorGrading(GuiGraphics g, int W, int H) {
        Module m = Modules.COLOR_GRADING;
        int[] look = LOOKS[m.m("look").index % LOOKS.length];
        int a = (int) (m.n("strength").value * 70);
        if (a <= 0) return;
        g.fillGradient(0, 0, W, H, (a << 24) | look[0], ((int) (a * 1.25) << 24) | look[1]);
    }

    // ───────── Target Health (pasek nad głową celu) ─────────
    public static void targetHealth(GuiGraphics g, Minecraft mc, float partial) {
        Module m = Modules.TARGET_HEALTH;
        var t = pl.sepaok.luckvisuals.module.CombatState.target();
        if (t == null || t.isRemoved() || !t.isAlive() || mc.level == null) return;
        pl.sepaok.luckvisuals.fx.Fx3D.begin(g, mc);
        double x = net.minecraft.util.Mth.lerp(partial, t.xo, t.getX()), y = net.minecraft.util.Mth.lerp(partial, t.yo, t.getY()) + t.getBbHeight() + 0.55,
                z = net.minecraft.util.Mth.lerp(partial, t.zo, t.getZ());
        if (!pl.sepaok.luckvisuals.fx.Fx3D.project(x, y, z)) return;
        double d = pl.sepaok.luckvisuals.fx.Fx3D.lastDepth();
        float sc = (float) Math.max(0.6, Math.min(1.6, m.n("scale").value * 6.0 / Math.max(3.0, d)));
        int cxp = (int) pl.sepaok.luckvisuals.fx.Fx3D.lastX(), cyp = (int) pl.sepaok.luckvisuals.fx.Fx3D.lastY();
        int w = 60, h = 14;
        g.pose().pushMatrix();
        g.pose().translate(cxp, cyp);
        g.pose().scale(sc, sc);
        float frac = Math.max(0f, Math.min(1f, t.getHealth() / Math.max(1f, t.getMaxHealth())));
        int hc = frac > 0.5f ? Theme.accent() : (frac > 0.25f ? Theme.YELLOW : Theme.RED);
        Draw.rrect(g, -w / 2, -h, w, h, 4, Theme.ui(0xC0070C09, 0f));
        Draw.outline(g, -w / 2, -h, w, h, 4, Theme.borderSoft(0x66));
        Draw.bar(g, -w / 2 + 4, -h + 8, w - 8, 3, frac, hc);
        Font f = mc.font;
        String s = m.b("name").value ? t.getName().getString() : "";
        if (!s.isEmpty()) Draw.str(g, f, s, -f.width(s) / 2, -h + 1, Theme.TEXT, false);
        if (m.b("value").value) { String hp = String.format("%.0f", t.getHealth()); Draw.str(g, f, hp, w / 2 - 4 - f.width(hp), -h + 1, hc, false); }
        g.pose().popMatrix();
    }
}
