package pl.sepaok.luckvisuals;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import pl.sepaok.luckvisuals.module.CombatState;
import pl.sepaok.luckvisuals.module.Modules;

public final class HudRenderer {
    private HudRenderer() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (Modules.WATERMARK.isEnabled()) watermark(g, mc);
        if (Modules.COORDS.isEnabled()) coords(g, mc);
        if (Modules.HIT_MARKER.isEnabled()) hitMarker(g);
        if (Modules.COMBO.isEnabled()) combo(g, mc);
    }

    private static void box(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, Theme.BG);
        g.fill(x, y, x + 2, y + h, Theme.GREEN);
        g.renderOutline(x, y, w, h, Theme.BORDER);
    }

    private static int ping(Minecraft mc) {
        if (mc.getConnection() == null || mc.player == null) return 0;
        PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return info == null ? 0 : info.getLatency();
    }

    private static void watermark(GuiGraphics g, Minecraft mc) {
        Font f = mc.font;
        String brand = "Luck Visuals";
        String info = "  " + ping(mc) + " ms  " + mc.getFps() + " FPS";
        int w = f.width(brand) + f.width(info) + 14;
        box(g, 6, 6, w, 16);
        g.drawString(f, brand, 12, 10, Theme.GREEN, true);
        g.drawString(f, info, 12 + f.width(brand), 10, Theme.TEXT_DIM, true);
    }

    private static void coords(GuiGraphics g, Minecraft mc) {
        Font f = mc.font;
        String pos = String.format("XYZ  %.0f / %.0f / %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
        String dir = "Kierunek: " + mc.player.getDirection().getSerializedName();
        int w = Math.max(f.width(pos), f.width(dir)) + 14;
        box(g, 6, 26, w, 28);
        g.drawString(f, pos, 12, 30, Theme.TEXT, true);
        g.drawString(f, dir, 12, 41, Theme.TEXT_DIM, true);
    }

    private static void hitMarker(GuiGraphics g) {
        float s = CombatState.markerStrength();
        if (s <= 0f) return;
        int color = ((int) (255 * s) << 24) | 0x39E07A;
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        int gap = 3 + (int) ((1f - s) * 3);
        for (int i = 0; i < 4; i++) {
            int sx = (i % 2 == 0) ? -1 : 1;
            int sy = (i < 2) ? -1 : 1;
            for (int k = 0; k < 4; k++) {
                int x = cx + sx * (gap + k);
                int y = cy + sy * (gap + k);
                g.fill(x, y, x + 1, y + 1, color);
            }
        }
    }

    private static void combo(GuiGraphics g, Minecraft mc) {
        int c = CombatState.combo();
        if (c <= 0) return;
        Font f = mc.font;
        String t = c + " COMBO";
        int w = f.width(t) + 14;
        int x = g.guiWidth() / 2 - w / 2;
        int y = g.guiHeight() / 2 + 24;
        box(g, x, y, w, 16);
        g.drawString(f, t, x + 8, y + 4, Theme.GREEN, true);
        int bar = (int) ((w - 4) * CombatState.comboTimeLeft());
        g.fill(x + 2, y + 14, x + 2 + bar, y + 15, Theme.GREEN_DIM);
    }
}
