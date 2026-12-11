package pl.sepaok.luckvisuals.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.sepaok.luckvisuals.Config;
import pl.sepaok.luckvisuals.Theme;
import pl.sepaok.luckvisuals.module.Category;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;
import pl.sepaok.luckvisuals.setting.*;

import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends Screen {
    private static final int W = 130, HEAD_H = 22, MOD_H = 18, SET_H = 16, SLIDER_H = 22, GAP = 10;

    private static final class Row {
        int x, y, w, h; Module m; Setting s;
    }

    private final List<Row> rows = new ArrayList<>();
    private NumSetting dragging;
    private Row dragRow;

    public ClickGuiScreen() { super(Component.literal("Luck Visuals")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void removed() { Config.save(); super.removed(); }

    private int rowHeight(Setting s) { return s instanceof NumSetting ? SLIDER_H : SET_H; }

    private void layout() {
        rows.clear();
        Category[] cats = Category.values();
        int total = cats.length * W + (cats.length - 1) * GAP;
        int x0 = Math.max(6, (width - total) / 2);
        for (int ci = 0; ci < cats.length; ci++) {
            int x = x0 + ci * (W + GAP);
            int y = 30 + HEAD_H;
            for (Module m : Modules.ALL) {
                if (m.category != cats[ci]) continue;
                Row r = new Row(); r.x = x; r.y = y; r.w = W; r.h = MOD_H; r.m = m; rows.add(r);
                y += MOD_H;
                if (m.expanded) {
                    for (Setting s : m.settings) {
                        Row sr = new Row(); sr.x = x; sr.y = y; sr.w = W; sr.h = rowHeight(s); sr.m = m; sr.s = s; rows.add(sr);
                        y += sr.h;
                    }
                }
            }
        }
    }

    private static boolean in(Row r, double mx, double my) {
        return mx >= r.x && mx < r.x + r.w && my >= r.y && my < r.y + r.h;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0x99000000);
        layout();

        if (dragging != null && dragRow != null) {
            double frac = (mx - (dragRow.x + 6)) / (double) (dragRow.w - 12);
            dragging.set(dragging.min + Math.max(0, Math.min(1, frac)) * (dragging.max - dragging.min));
        }

        // panele kategorii
        Category[] cats = Category.values();
        for (Category c : cats) {
            int x = -1, top = 30, bottom = top + HEAD_H;
            for (Row r : rows) if (r.m.category == c) { x = r.x; bottom = Math.max(bottom, r.y + r.h); }
            if (x < 0) continue;
            g.fill(x, top, x + W, bottom + 2, Theme.PANEL);
            g.renderOutline(x, top, W, bottom + 2 - top, Theme.BORDER);
            g.fill(x, top, x + W, top + HEAD_H, Theme.BG);
            g.fill(x, top + HEAD_H - 1, x + W, top + HEAD_H, Theme.GREEN);
            g.drawString(font, c.label, x + 8, top + 7, Theme.GREEN, true);
        }

        g.drawString(font, "Luck Visuals  |  LPM: włącz   PPM: ustawienia", 8, 10, Theme.TEXT_DIM, false);

        String tip = null;
        for (Row r : rows) {
            boolean hover = in(r, mx, my);
            if (r.s == null) {
                g.fill(r.x + 2, r.y, r.x + r.w - 2, r.y + r.h - 1, hover ? Theme.ROW_HOVER : Theme.ROW);
                if (r.m.on()) g.fill(r.x + 2, r.y, r.x + 4, r.y + r.h - 1, Theme.GREEN);
                g.drawString(font, r.m.name, r.x + 10, r.y + 5, r.m.on() ? Theme.TEXT : Theme.TEXT_DIM, true);
                if (!r.m.settings.isEmpty()) g.drawString(font, r.m.expanded ? "-" : "+", r.x + r.w - 12, r.y + 5, Theme.GREEN_DIM, false);
                if (hover) tip = r.m.description;
            } else {
                g.fill(r.x + 2, r.y, r.x + r.w - 2, r.y + r.h, 0xFF0D1511);
                Setting s = r.s;
                if (s instanceof BoolSetting b) {
                    g.drawString(font, s.name, r.x + 10, r.y + 4, Theme.TEXT_DIM, false);
                    int bx = r.x + r.w - 20;
                    g.fill(bx, r.y + 3, bx + 10, r.y + 13, b.value ? Theme.GREEN : 0xFF222B26);
                } else if (s instanceof ModeSetting md) {
                    g.drawString(font, s.name, r.x + 10, r.y + 4, Theme.TEXT_DIM, false);
                    g.drawString(font, md.current(), r.x + r.w - 8 - font.width(md.current()), r.y + 4, Theme.GREEN, false);
                } else if (s instanceof NumSetting n) {
                    g.drawString(font, s.name, r.x + 10, r.y + 3, Theme.TEXT_DIM, false);
                    String v = n.display();
                    g.drawString(font, v, r.x + r.w - 8 - font.width(v), r.y + 3, Theme.GREEN, false);
                    int tx = r.x + 6, tw = r.w - 12, ty = r.y + SLIDER_H - 6;
                    g.fill(tx, ty, tx + tw, ty + 3, 0xFF1B2820);
                    int fw = (int) (tw * ((n.value - n.min) / (n.max - n.min)));
                    g.fill(tx, ty, tx + fw, ty + 3, Theme.GREEN);
                    g.fill(tx + fw - 1, ty - 2, tx + fw + 2, ty + 5, Theme.TEXT);
                }
            }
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
        int btn = event.button();
        for (Row r : rows) {
            if (!in(r, mx, my)) continue;
            if (r.s == null) {
                if (btn == 0) r.m.toggle();
                else if (btn == 1 && !r.m.settings.isEmpty()) r.m.expanded = !r.m.expanded;
                return true;
            }
            if (btn == 0) {
                if (r.s instanceof BoolSetting b) b.value = !b.value;
                else if (r.s instanceof ModeSetting md) md.cycle();
                else if (r.s instanceof NumSetting n) { dragging = n; dragRow = r; }
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null; dragRow = null;
        return super.mouseReleased(event);
    }
}
