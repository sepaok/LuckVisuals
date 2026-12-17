package pl.sepaok.luckvisuals.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import pl.sepaok.luckvisuals.*;
import pl.sepaok.luckvisuals.module.Category;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;
import pl.sepaok.luckvisuals.setting.*;

import java.util.*;

public class ClickGuiScreen extends Screen {
    private static final int HEAD_H = 26, MOD_H = 21, GAP = 10, TOP = 50, BOTTOM_PAD = 26;

    private record Hit(int x, int y, int w, int h, Module m, Setting s, int kind) {}
    // kind: 0 przełącz moduł, 1 rozwiń, 2 bool, 3 mode, 4 suwak

    private final Map<Object, Float> anims = new HashMap<>();
    private final Map<Category, Float> scroll = new EnumMap<>(Category.class);
    private final List<Hit> hits = new ArrayList<>();
    private final Map<Category, int[]> panelRects = new EnumMap<>(Category.class);
    private EditBox search;
    private String filter = "";
    private NumSetting dragging;
    private int dragX, dragW;
    private int clipT, clipB;
    private String tip;

    public ClickGuiScreen() { super(Component.literal("Luck Visuals")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        search = new EditBox(font, width - 190, 17, 160, 14, Component.literal("search"));
        search.setBordered(false);
        search.setMaxLength(24);
        search.setHint(Component.literal("Filtruj moduły…"));
        search.setValue(filter);
        search.setResponder(s -> filter = s.toLowerCase(Locale.ROOT).trim());
        addWidget(search);
    }

    @Override
    public void removed() { Config.save(); super.removed(); }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        if (Modules.CLICK_GUI.b("blur").value) super.renderBackground(g, mx, my, pt);
        g.fill(0, 0, width, height, ((int) (Modules.CLICK_GUI.n("dim").value * 255) << 24) | 0x020805);
    }

    private float anim(Object key, float target, float speed) {
        float v = anims.getOrDefault(key, target);
        v += (target - v) * speed;
        if (Math.abs(target - v) < 0.004f) v = target;
        anims.put(key, v);
        return v;
    }

    private boolean hov(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= Math.max(y, clipT) && my < Math.min(y + h, clipB);
    }

    private void hit(int x, int y, int w, int h, Module m, Setting s, int kind) {
        int y1 = Math.max(y, clipT), y2 = Math.min(y + h, clipB);
        if (y2 > y1) hits.add(0, new Hit(x, y1, w, y2 - y1, m, s, kind));
    }

    private static int rowH(Setting s) { return s instanceof NumSetting ? 26 : 18; }

    private int setsHeight(Module m) {
        int h = 4;
        for (Setting s : m.settings) h += rowH(s);
        return h;
    }

    private List<Module> modulesOf(Category c) {
        List<Module> list = new ArrayList<>();
        for (Module m : Modules.ALL) {
            if (m.category != c) continue;
            if (!filter.isEmpty() && !m.name.toLowerCase(Locale.ROOT).contains(filter)) continue;
            list.add(m);
        }
        return list;
    }

    // ───────── rysowanie ─────────
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        hits.clear();
        panelRects.clear();
        tip = null;
        super.render(g, mx, my, pt); // tło (rozmycie) – widżety dodane przez addWidget nie są rysowane

        if (dragging != null) {
            double f = (mx - dragX) / (double) dragW;
            dragging.set(dragging.min + Math.max(0, Math.min(1, f)) * (dragging.max - dragging.min));
        }

        // nagłówek: logo
        Draw.scaledText(g, font, "luck", 18, 12, 2.2f, Theme.accent(), true);
        g.drawString(font, "VISUALS", 20 + 52, 12, Theme.accentDim(), false);
        g.drawString(font, "LPM: włącz   PPM: ustawienia   kółko: przewijanie", 20 + 52, 24, Theme.TEXT_DIM, false);

        // przycisk edytora HUD
        boolean hb = mx >= width - 330 && mx < width - 212 && my >= 12 && my < 34;
        Draw.rrect(g, width - 330, 12, 118, 22, 11, hb ? 0xFF18291F : 0xE6090F0B);
        Draw.outline(g, width - 330, 12, 118, 22, 11, hb ? Theme.accent() : Theme.accentSoft(0x55));
        Draw.centered(g, font, "Edytuj HUD", width - 271, 19, hb ? Theme.TEXT : Theme.TEXT_DIM, false);

        // pole wyszukiwania
        Draw.shadow(g, width - 200, 12, 176, 22, 11);
        Draw.rrect(g, width - 200, 12, 176, 22, 11, 0xE6090F0B);
        Draw.outline(g, width - 200, 12, 176, 22, 11, search.isFocused() ? Theme.accent() : Theme.accentSoft(0x55));
        search.setX(width - 188);
        search.setY(19);
        search.render(g, mx, my, pt);

        Category[] cats = Category.values();
        int pw = Math.max(96, Math.min(138, (width - 24 - (cats.length - 1) * GAP) / cats.length));
        int total = cats.length * pw + (cats.length - 1) * GAP;
        int x0 = Math.max(6, (width - total) / 2);

        for (int ci = 0; ci < cats.length; ci++) {
            Category c = cats[ci];
            List<Module> mods = modulesOf(c);
            if (mods.isEmpty()) continue;
            int px = x0 + ci * (pw + GAP), py = TOP;

            float contentH = 4;
            for (Module m : mods) {
                contentH += MOD_H;
                contentH += setsHeight(m) * anim(m, m.expanded ? 1f : 0f, 0.22f) ;
            }
            int maxView = height - py - HEAD_H - BOTTOM_PAD;
            int viewH = Math.min((int) contentH, maxView);
            int panelH = HEAD_H + viewH + 4;

            float sc = scroll.getOrDefault(c, 0f);
            float maxScroll = Math.max(0, contentH - viewH);
            sc = Math.max(0, Math.min(maxScroll, sc));
            scroll.put(c, sc);
            panelRects.put(c, new int[]{px, py, pw, panelH});

            // panel
            Draw.shadow(g, px, py, pw, panelH, 8);
            Draw.rrect(g, px, py, pw, panelH, 8, 0xEE080E0A);
            Draw.rrect(g, px + 1, py + 1, pw - 2, HEAD_H - 2, 7, 0xFF0C1510);
            Draw.outline(g, px, py, pw, panelH, 8, Theme.accentSoft(0x66));
            g.fill(px + 10, py + HEAD_H - 1, px + pw - 10, py + HEAD_H, Theme.accentSoft(0x88));
            Draw.rrect(g, px + 10, py + 9, 6, 6, 3, Theme.accent());
            g.drawString(font, c.label, px + 22, py + 9, Theme.TEXT, true);
            String cnt = String.valueOf(mods.size());
            g.drawString(font, cnt, px + pw - 10 - font.width(cnt), py + 9, Theme.TEXT_DIM, false);

            // zawartość z przycinaniem
            int top = py + HEAD_H, bottom = top + viewH;
            clipT = top; clipB = bottom;
            g.enableScissor(px, top, px + pw, bottom);
            int y = top + 2 - (int) sc;
            for (Module m : mods) {
                y = drawModule(g, mx, my, m, px + 5, y, pw - 10, top, bottom);
            }
            g.disableScissor();
            clipT = 0; clipB = height;

            // pasek przewijania
            if (maxScroll > 0) {
                int th = Math.max(14, (int) (viewH * (viewH / contentH)));
                int ty = top + (int) ((viewH - th) * (sc / maxScroll));
                Draw.rrect(g, px + pw - 3, ty, 2, th, 1, Theme.accentSoft(0x88));
            }
        }

        if (Modules.CLICK_GUI.b("credit").value) {
            g.drawString(font, "Created by sepa_ok", 12, height - 16, Theme.TEXT_DIM, true);
        }
        if (tip != null && Modules.CLICK_GUI.b("tooltips").value) {
            int tw = font.width(tip) + 12;
            int tx = Math.min(mx + 12, width - tw - 4), ty = my + 12;
            Draw.shadow(g, tx, ty, tw, 16, 5);
            Draw.rrect(g, tx, ty, tw, 16, 5, 0xF0070C09);
            Draw.outline(g, tx, ty, tw, 16, 5, Theme.accentSoft(0x77));
            g.drawString(font, tip, tx + 6, ty + 4, Theme.TEXT, false);
        }
    }

    private int drawModule(GuiGraphics g, int mx, int my, Module m, int x, int y, int w, int vTop, int vBottom) {
        boolean visible = y + MOD_H > vTop && y < vBottom;
        float expand = anim(m, m.expanded ? 1f : 0f, 0.22f);
        if (visible) {
            boolean h = hov(mx, my, x, y, w, MOD_H - 2);
            float ha = anim(m.id + "#h", h ? 1f : 0f, 0.25f);
            float on = anim(m.id + "#on", m.on() ? 1f : 0f, 0.25f);
            Draw.rrect(g, x, y, w, MOD_H - 2, 5, Theme.mix(Theme.ROW, Theme.ROW_HOVER, ha));
            if (on > 0.02f) Draw.rrect(g, x + 1, y + 4, 2, MOD_H - 10, 1, Theme.a(Theme.accentRgb(), (int) (255 * on)));
            g.drawString(font, m.name, x + 9, y + 6, Theme.mix(Theme.TEXT_DIM, Theme.TEXT, on), true);

            int right = x + w - 8;
            if (!m.noToggle) {
                int sx = right - 20, sy = y + 5;
                Draw.rrect(g, sx, sy, 20, 10, 5, Theme.mix(0xFF22302A, Theme.accentDim(), on));
                Draw.rrect(g, sx + 1 + Math.round(on * 10), sy + 1, 8, 8, 4, Theme.mix(0xFF7E9488, Theme.accent(), on));
                right = sx - 8;
            }
            if (!m.settings.isEmpty()) {
                g.drawString(font, expand > 0.5f ? "v" : ">", right - 6, y + 6, Theme.accentDim(), false);
                hit(right - 12, y, 14, MOD_H - 2, m, null, 1);
            }
            hit(x, y, w, MOD_H - 2, m, null, 0);
            if (h) tip = m.description;
        }
        y += MOD_H;

        int vis = (int) (setsHeight(m) * expand);
        if (vis > 0) {
            int sTop = Math.max(y, vTop), sBot = Math.min(y + vis, vBottom);
            if (sBot > sTop) {
                int oT = clipT, oB = clipB;
                clipT = sTop; clipB = sBot;
                g.enableScissor(x, sTop, x + w, sBot);
                Draw.rrect(g, x + 2, y - 1, w - 4, setsHeight(m), 4, Theme.SUB);
                int sy = y + 2;
                for (Setting s : m.settings) { drawSetting(g, mx, my, m, s, x + 2, sy, w - 4); sy += rowH(s); }
                g.disableScissor();
                clipT = oT; clipB = oB;
            }
            y += vis;
        }
        return y;
    }

    private void drawSetting(GuiGraphics g, int mx, int my, Module m, Setting s, int x, int y, int w) {
        int h = rowH(s);
        boolean hv = hov(mx, my, x, y, w, h);
        if (s instanceof BoolSetting b) {
            float on = anim(s, b.value ? 1f : 0f, 0.3f);
            g.drawString(font, s.name, x + 8, y + 5, hv ? Theme.TEXT : Theme.TEXT_DIM, false);
            int sx = x + w - 28;
            Draw.rrect(g, sx, y + 4, 20, 10, 5, Theme.mix(0xFF22302A, Theme.accentDim(), on));
            Draw.rrect(g, sx + 1 + Math.round(on * 10), y + 5, 8, 8, 4, Theme.mix(0xFF7E9488, Theme.accent(), on));
            hit(x, y, w, h, m, s, 2);
        } else if (s instanceof ModeSetting md) {
            g.drawString(font, s.name, x + 8, y + 5, hv ? Theme.TEXT : Theme.TEXT_DIM, false);
            String v = md.current();
            int vw = font.width(v);
            int bx = x + w - vw - 24;
            Draw.rrect(g, bx, y + 2, vw + 16, 14, 4, 0xFF111C15);
            g.drawString(font, "<", bx + 3, y + 5, Theme.accentDim(), false);
            g.drawString(font, v, bx + 8, y + 5, Theme.accent(), false);
            g.drawString(font, ">", bx + vw + 11, y + 5, Theme.accentDim(), false);
            hit(x, y, w, h, m, s, 3);
        } else if (s instanceof NumSetting n) {
            g.drawString(font, s.name, x + 8, y + 3, hv ? Theme.TEXT : Theme.TEXT_DIM, false);
            String v = n.display();
            g.drawString(font, v, x + w - 8 - font.width(v), y + 3, Theme.accent(), false);
            int tx = x + 8, tw = w - 16, ty = y + 17;
            double frac = (n.value - n.min) / (n.max - n.min);
            float a = anim(s, (float) frac, 0.35f);
            Draw.rrect(g, tx, ty, tw, 4, 2, 0xFF17241C);
            int fw = Math.round(tw * a);
            if (fw > 0) Draw.rrect(g, tx, ty, Math.max(4, fw), 4, 2, Theme.accent());
            int kx = tx + Math.max(0, Math.min(tw - 6, fw - 3));
            boolean active = dragging == n;
            Draw.rrect(g, kx, ty - 2, 6, 8, 3, active ? 0xFFFFFFFF : Theme.TEXT);
            if (hv || active) Draw.outline(g, kx - 1, ty - 3, 8, 10, 4, Theme.accentSoft(0x99));
            hit(x, y, w, h, m, s, 4);
        }
    }

    // ───────── wejście ─────────
    private void clickSound() {
        if (Modules.CLICK_GUI.b("click_sound").value) Sfx.play(SoundEvents.UI_BUTTON_CLICK, 0.35f, 1.4f);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int btn = event.button();
        if (event.button() == 0 && mx >= width - 330 && mx < width - 212 && my >= 12 && my < 34) {
            clickSound();
            net.minecraft.client.Minecraft.getInstance().setScreen(new HudEditorScreen());
            return true;
        }
        // pole wyszukiwania
        if (mx >= width - 200 && mx < width - 24 && my >= 12 && my < 34) {
            search.setFocused(true);
            setFocused(search);
            return search.mouseClicked(event, doubleClick);
        }
        search.setFocused(false);
        for (Hit h : hits) {
            if (mx < h.x || mx >= h.x + h.w || my < h.y || my >= h.y + h.h) continue;
            switch (h.kind) {
                case 0 -> {
                    if (btn == 0 && !h.m.noToggle) { h.m.toggle(); clickSound(); pl.sepaok.luckvisuals.HudMore.notify(h.m.name + (h.m.on() ? "  ON" : "  OFF"), h.m.on() ? pl.sepaok.luckvisuals.Theme.accentRgb() : 0xE0463A); }
                    else if (btn == 1 && !h.m.settings.isEmpty()) { h.m.expanded = !h.m.expanded; clickSound(); }
                }
                case 1 -> { if (btn == 0) { h.m.expanded = !h.m.expanded; clickSound(); } }
                case 2 -> { if (btn == 0) { ((BoolSetting) h.s).value = !((BoolSetting) h.s).value; clickSound(); } }
                case 3 -> {
                    ModeSetting md = (ModeSetting) h.s;
                    if (btn == 1) md.index = Math.floorMod(md.index - 1, md.options.length); else md.cycle();
                    clickSound();
                }
                case 4 -> {
                    if (btn == 0) {
                        dragging = (NumSetting) h.s;
                        dragX = h.x + 8; dragW = h.w - 16;
                        double f = (mx - dragX) / (double) dragW;
                        dragging.set(dragging.min + Math.max(0, Math.min(1, f)) * (dragging.max - dragging.min));
                    }
                }
                default -> {}
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        for (Map.Entry<Category, int[]> e : panelRects.entrySet()) {
            int[] r = e.getValue();
            if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
                scroll.merge(e.getKey(), (float) (-sy * 22), Float::sum);
                return true;
            }
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
