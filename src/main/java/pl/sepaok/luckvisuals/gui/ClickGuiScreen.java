package pl.sepaok.luckvisuals.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.sepaok.luckvisuals.Theme;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

public class ClickGuiScreen extends Screen {
    private static final int W = 150, ROW_H = 20, HEAD_H = 24;
    private int px = 40, py = 40;
    private boolean dragging;
    private int dragDx, dragDy;

    public ClickGuiScreen() { super(Component.literal("Luck Visuals")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0x99000000);
        if (dragging) { px = mx - dragDx; py = my - dragDy; }

        int h = HEAD_H + Modules.ALL.size() * ROW_H + 4;
        g.fill(px, py, px + W, py + h, Theme.PANEL);
        g.renderOutline(px, py, W, h, Theme.BORDER);
        g.fill(px, py, px + W, py + HEAD_H, Theme.BG);
        g.fill(px, py + HEAD_H - 1, px + W, py + HEAD_H, Theme.GREEN);
        g.drawString(font, "Luck Visuals", px + 8, py + 8, Theme.GREEN, true);
        g.drawString(font, "v0.1", px + W - 28, py + 8, Theme.TEXT_DIM, false);

        String tip = null;
        int y = py + HEAD_H + 2;
        for (Module m : Modules.ALL) {
            boolean hover = mx >= px + 2 && mx < px + W - 2 && my >= y && my < y + ROW_H - 2;
            g.fill(px + 2, y, px + W - 2, y + ROW_H - 2, hover ? Theme.ROW_HOVER : Theme.ROW);
            if (m.isEnabled()) g.fill(px + 2, y, px + 4, y + ROW_H - 2, Theme.GREEN);
            g.drawString(font, m.name, px + 10, y + 5, m.isEnabled() ? Theme.TEXT : Theme.TEXT_DIM, true);
            int sx = px + W - 30, sy = y + 4;
            g.fill(sx, sy, sx + 22, sy + 10, m.isEnabled() ? Theme.GREEN_DIM : 0xFF222B26);
            int knob = m.isEnabled() ? sx + 12 : sx + 1;
            g.fill(knob, sy + 1, knob + 9, sy + 9, m.isEnabled() ? Theme.GREEN : Theme.TEXT_DIM);
            if (hover) tip = m.description;
            y += ROW_H;
        }
        if (tip != null) {
            int tw = font.width(tip) + 10;
            int tx = Math.min(mx + 10, width - tw - 2);
            g.fill(tx, my + 10, tx + tw, my + 24, Theme.BG);
            g.renderOutline(tx, my + 10, tw, 14, Theme.BORDER);
            g.drawString(font, tip, tx + 5, my + 14, Theme.TEXT, false);
        }
        super.render(g, mx, my, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (event.button() == 0) {
            if (mx >= px && mx < px + W && my >= py && my < py + HEAD_H) {
                dragging = true; dragDx = (int) mx - px; dragDy = (int) my - py; return true;
            }
            int y = py + HEAD_H + 2;
            for (Module m : Modules.ALL) {
                if (mx >= px + 2 && mx < px + W - 2 && my >= y && my < y + ROW_H - 2) { m.toggle(); return true; }
                y += ROW_H;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }
}
