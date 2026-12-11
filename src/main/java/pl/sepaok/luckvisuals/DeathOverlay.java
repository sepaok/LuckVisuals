package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import pl.sepaok.luckvisuals.module.Modules;

/** Własny baner na ekranie śmierci (rysowany nad standardowym DeathScreen). */
public final class DeathOverlay {
    private DeathOverlay() {}
    private static long shownAt = 0;

    public static void onOpen() { shownAt = System.currentTimeMillis(); }

    public static void render(GuiGraphics g) {
        if (!Modules.DEATH.on()) return;
        Minecraft mc = Minecraft.getInstance();
        float t = Math.min(1f, (System.currentTimeMillis() - shownAt) / 600f);
        int w = g.guiWidth(), h = g.guiHeight();

        g.fill(0, 0, w, h, ((int) (150 * t) << 24) | 0x020604);
        int bandH = 46;
        int top = h / 4 - bandH / 2;
        g.fill(0, top, w, top + bandH, ((int) (230 * t) << 24) | 0x070B09);
        g.fill(0, top, w, top + 1, ((int) (255 * t) << 24) | 0x39E07A);
        g.fill(0, top + bandH - 1, w, top + bandH, ((int) (255 * t) << 24) | 0x39E07A);

        String title = Modules.DEATH.m("text").current();
        float scale = 3.0f;
        g.pose().pushMatrix();
        g.pose().scale(scale, scale);
        int tw = mc.font.width(title);
        g.drawString(mc.font, title, (int) ((w / 2f) / scale - tw / 2f), (int) ((top + 12) / scale), Theme.GREEN, true);
        g.pose().popMatrix();
    }
}
