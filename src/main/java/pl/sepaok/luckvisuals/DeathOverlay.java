package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Własny baner na ekranie śmierci (rysowany nad standardowym DeathScreen). */
public final class DeathOverlay {
    private DeathOverlay() {}
    private static long shownAt = 0;
    private static String where = "";

    public static void onOpen() {
        shownAt = System.currentTimeMillis();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) where = String.format("%.0f / %.0f / %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
    }

    public static void render(GuiGraphics g) {
        Module d = Modules.DEATH;
        if (!d.on()) return;
        Minecraft mc = Minecraft.getInstance();
        float t = Math.min(1f, (System.currentTimeMillis() - shownAt) / 700f);
        float e = 1f - (1f - t) * (1f - t);
        int w = g.guiWidth(), h = g.guiHeight();
        int rgb = Theme.accentRgb();

        int dark = (int) (230 * d.n("intensity").value * e);
        g.fill(0, 0, w, h, (dark << 24) | 0x010403);

        int band = d.n("band").i();
        int top = h / 4 - band / 2;
        int grow = (int) (band * e);
        int cy = top + band / 2;
        int y1 = cy - grow / 2;
        g.fillGradient(0, y1, w, y1 + grow, ((int) (235 * e) << 24) | 0x0B140E, ((int) (235 * e) << 24) | 0x040806);
        g.fill(0, y1, w, y1 + 1, Theme.a(rgb, (int) (255 * e)));
        g.fill(0, y1 + grow - 1, w, y1 + grow, Theme.a(rgb, (int) (255 * e)));

        String title = d.m("text").current();
        float scale = d.n("scale").f();
        int tw = mc.font.width(title);
        float sy = cy - 4.5f * scale;
        // poświata pod napisem
        Draw.scaledText(g, mc.font, title, w / 2f - tw * scale / 2f + 1, sy + 1, scale, Theme.a(rgb, (int) (70 * e)), false);
        Draw.scaledText(g, mc.font, title, w / 2f - tw * scale / 2f, sy, scale, Theme.a(rgb, (int) (255 * e)), true);

        if (d.b("coords").value && e > 0.6f) {
            String s = "Zginąłeś na  " + where;
            Draw.centered(g, mc.font, s, w / 2, y1 + grow + 8, Theme.a(0xBFD8C8, (int) (255 * e)), true);
        }
    }
}
