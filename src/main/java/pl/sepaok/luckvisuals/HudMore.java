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
        hpAnim += (hp - hpAnim) * 0.2f;
        int food = p.getFoodData().getFoodLevel();
        foodAnim += (food - foodAnim) * 0.2f;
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
        g.drawString(f, s, x + w / 2 - f.width(s) / 2, y + 4, Theme.TEXT, true);
        int yy = y + 14;
        if (m.b("hunger").value) {
            Draw.bar(g, x + 10, yy, w - 20, 4, foodAnim / 20f, 0xFFE0A63A);
            yy += 8;
            int armor = p.getArmorValue();
            if (armor > 0 && m.b("armor").value) g.drawString(f, "⛨" + armor, x + w - 10 - f.width("⛨" + armor), yy - 12, Theme.TEXT_DIM, false);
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
        while (it.hasNext()) {
            Toast t = it.next();
            long age = now - t.start;
            if (age > life + 300) { it.remove(); continue; }
            float in = Math.min(1f, age / 220f), out = age > life ? 1f - (age - life) / 300f : 1f;
            int w = f.width(t.text) + 24, h = 18;
            int x = (int) (W - w - 6 + (1f - in) * (w + 10));
            g.pose().pushMatrix();
            Draw.panel(g, x, y - h, w, h);
            g.fill(x + 3, y - h + 4, x + 5, y - 4, 0xFF000000 | t.color);
            g.drawString(f, t.text, x + 11, y - h + 5, Theme.a(0xE6F8EC, (int) (255 * out)), true);
            g.pose().popMatrix();
            y -= h + 4;
        }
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
        for (int i = 0; i < n; i++) {
            fy[i] += dt * 0.09f * speed * fs[i];
            fx[i] += dt * (wind * 0.03f + (float) Math.sin(now / 1500.0 + fp[i]) * 0.012f) * fs[i];
            if (fy[i] > 1f) { fy[i] = -0.02f; fx[i] = R.nextFloat(); }
            if (fx[i] > 1.02f) fx[i] -= 1.04f; if (fx[i] < -0.02f) fx[i] += 1.04f;
            int s = Math.max(1, Math.round(size * fs[i] * 1.6f));
            int px = (int) (fx[i] * W), py = (int) (fy[i] * H);
            int a = (int) (110 + 120 * fs[i] / 1.3f);
            g.fill(px, py, px + s, py + s, Theme.a(rgb, Math.min(255, a)));
        }
    }
    private static long lastSnow = System.currentTimeMillis();
}
