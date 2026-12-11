package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.sepaok.luckvisuals.module.Modules;

/** Pigułka na środku góry ekranu: małe kółko w spoczynku, rozwija się przy powiadomieniu. */
public final class Island {
    private Island() {}
    private static String text = null;
    private static long until = 0;
    private static float width = 40f;

    public static void push(String t, long ms) {
        if (!Modules.ISLAND.on()) return;
        text = t;
        until = System.currentTimeMillis() + ms;
    }

    public static void render(GuiGraphics g, Minecraft mc) {
        Font f = mc.font;
        boolean active = text != null && System.currentTimeMillis() < until;
        float target = active ? f.width(text) + 24 : 40f;
        width += (target - width) * 0.2f;
        int w = Math.round(width);
        int h = 14;
        int x = g.guiWidth() / 2 - w / 2;
        int y = 4;
        g.fill(x + 2, y, x + w - 2, y + h, 0xFF050807);
        g.fill(x, y + 2, x + w, y + h - 2, 0xFF050807);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF050807);
        g.fill(x + 3, y + h, x + w - 3, y + h + 1, Theme.GREEN_DIM);
        if (active) {
            int tw = f.width(text);
            g.drawString(f, text, g.guiWidth() / 2 - tw / 2, y + 3, Theme.GREEN, false);
        } else {
            int cx = g.guiWidth() / 2;
            for (int i = -1; i <= 1; i++) g.fill(cx + i * 6 - 1, y + 6, cx + i * 6 + 1, y + 8, Theme.GREEN_DIM);
        }
    }
}
