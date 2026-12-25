package pl.sepaok.luckvisuals.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import pl.sepaok.luckvisuals.*;
import pl.sepaok.luckvisuals.module.Category;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;
import pl.sepaok.luckvisuals.setting.*;

import java.util.*;

/** Menu główne: siatka kart modułów, panel ustawień z boku i pasek kategorii na dole. */
public class DeckScreen extends Screen {
    private static final int M = 26, GAP = 10, GRID_TOP = 74, DOCK_H = 40, DRAWER_W = 300, CARD_H = 84;

    private enum K { TOGGLE, FAV, OPEN, CLOSE, BOOL, SLIDER, MODE, CAT, FILTER, HUD, DRAWER_TOGGLE, COLOR }
    private record Hit(int x, int y, int w, int h, K k, Module m, Setting s, int idx) {}

    private static Category lastCat = Category.COMBAT;
    private static int lastFilter = 0;

    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, Float> anims = new HashMap<>();
    private EditBox search;
    private String filter = "";
    private Module sel;
    private Category cat = lastCat;
    private int fil = lastFilter;              // 0 wszystkie, 1 włączone, 2 ulubione
    private float scroll, scrollTarget, dScroll, dScrollTarget;
    private NumSetting dragging;
    private ColorSetting dragColor;
    private int dragChannel;
    private int dragX, dragW;
    private int clipT = 0, clipB = Integer.MAX_VALUE;
    private int gridBottom, dockY;
    private int[] gridRect = new int[4], drawerRect = new int[4];

    public DeckScreen() { super(Component.literal("Luck Visuals")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        search = new EditBox(font, width / 2 - 96, 28, 192, 14, Component.literal("search"));
        search.setBordered(false);
        search.setMaxLength(24);
        search.setHint(Component.literal("Szukaj modułów i ustawień…"));
        search.setValue(filter);
        search.setResponder(s -> { filter = s.toLowerCase(Locale.ROOT).trim(); scrollTarget = 0; });
        addWidget(search);
    }

    @Override
    public void removed() { lastCat = cat; lastFilter = fil; Config.save(); super.removed(); }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        if (Modules.CLICK_GUI.b("blur").value) super.renderBackground(g, mx, my, pt);
        g.fill(0, 0, width, height, ((int) (Modules.CLICK_GUI.n("dim").value * 255) << 24) | 0x020805);
    }

    // ───────── pomocnicze ─────────
    private float anim(String key, float target, float speed) {
        float v = anims.getOrDefault(key, target);
        v += (target - v) * speed;
        if (Math.abs(target - v) < 0.004f) v = target;
        anims.put(key, v);
        return v;
    }

    private boolean hov(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= Math.max(y, clipT) && my < Math.min(y + h, clipB);
    }

    private void hit(int x, int y, int w, int h, K k, Module m, Setting s, int idx) {
        int y1 = Math.max(y, clipT), y2 = Math.min(y + h, clipB);
        if (y2 > y1) hits.add(0, new Hit(x, y1, w, y2 - y1, k, m, s, idx));
    }

    private void clickSound() {
        if (Modules.CLICK_GUI.b("click_sound").value) Sfx.play(SoundEvents.UI_BUTTON_CLICK, 0.35f, 1.4f);
    }

    private List<Module> visible() {
        List<Module> out = new ArrayList<>();
        boolean searching = !filter.isEmpty();
        for (Module m : Modules.ALL) {
            if (m.noToggle && m.category == Category.CLIENT && m.settings.isEmpty()) continue;
            if (searching) {
                boolean match = m.name.toLowerCase(Locale.ROOT).contains(filter) || m.description.toLowerCase(Locale.ROOT).contains(filter);
                if (!match) for (Setting s : m.settings) if (s.name.toLowerCase(Locale.ROOT).contains(filter)) { match = true; break; }
                if (!match) continue;
            } else if (fil != 2 && m.category != cat) continue;
            if (fil == 1 && !m.on()) continue;
            if (fil == 2 && !m.favorite) continue;
            out.add(m);
        }
        return out;
    }

    private void switchDraw(GuiGraphics g, int x, int y, float on) {
        Draw.rrect(g, x, y, 30, 14, 7, Theme.mix(Theme.ui(0xFF1B2620, 0.12f), Theme.accent(), on));
        int kx = x + 2 + Math.round(on * 16);
        Draw.rrect(g, kx, y + 2, 10, 10, 5, Theme.mix(0xFFB8C8BE, Theme.onAccent(), on));
    }

    private static final String[] ICON = {"E", "H", "C", "W", "A", "S", "♪", "⚙"};

    // ───────── rysowanie ─────────
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt); // tło (rozmycie); widżety z addWidget nie są rysowane automatycznie
        Theme.refresh();
        if (dragColor != null) dragColor.hsv[dragChannel] = (float) Math.max(0, Math.min(1, (mx - dragX) / (double) Math.max(1, dragW)));
        hits.clear();
        clipT = 0; clipB = Integer.MAX_VALUE;
        float open = anim("open", 1f, 0.2f);
        dockY = height - DOCK_H - 14 + Math.round((1 - open) * 40);
        gridBottom = height - DOCK_H - 28;

        if (dragging != null) {
            double f = (mx - dragX) / (double) Math.max(1, dragW);
            dragging.set(dragging.min + Math.max(0, Math.min(1, f)) * (dragging.max - dragging.min));
        }

        topBar(g, mx, my);
        List<Module> mods = visible();
        float drawer = anim("drawer", sel != null ? 1f : 0f, 0.22f);
        grid(g, mx, my, mods, drawer);
        if (drawer > 0.01f && sel != null) drawer(g, mx, my, drawer);
        else if (sel == null && drawer <= 0.01f) { /* nic */ }
        dock(g, mx, my);

        String credit = "Created by sepa_ok";
        g.drawString(font, credit, width - M - font.width(credit), height - 12, Theme.a(Theme.TEXT_DIM, 130), false);
    }

    private void topBar(GuiGraphics g, int mx, int my) {
        // logo + tytuł
        Draw.rrect(g, M, 18, 30, 30, 15, Theme.accentSoft(0x33));
        Draw.outline(g, M, 18, 30, 30, 15, Theme.accent());
        Draw.centered(g, font, "L", M + 15, 29, Theme.accent(), true);
        Draw.scaledText(g, font, "Luck Visuals", M + 40, 18, 1.35f, Theme.TEXT, true);
        List<Module> list = visible();
        String sub = (filter.isEmpty() ? (fil == 2 ? "Ulubione" : cat.label) : "Wyniki wyszukiwania") + "  •  " + list.size() + " modułów";
        g.drawString(font, sub, M + 41, 33, Theme.accentDim(), false);

        // pole wyszukiwania
        int sx = width / 2 - 110, sw = 220;
        Draw.rrect(g, sx, 22, sw, 22, 11, Theme.ui(0xE6090F0B, 0.03f));
        Draw.outline(g, sx, 22, sw, 22, 11, search.isFocused() ? Theme.accent() : Theme.accentSoft(0x55));
        search.setX(sx + 12); search.setY(26);
        search.render(g, mx, my, 0);

        // filtry i edytor HUD (od prawej)
        String[] chips = {"Wszystkie", "Włączone", "Ulubione"};
        int x = width - M;
        for (int i = chips.length - 1; i >= 0; i--) {
            int w = font.width(chips[i]) + 18;
            x -= w;
            boolean h = hov(mx, my, x, 22, w, 22), sel = fil == i && filter.isEmpty();
            float a = anim("chip" + i, sel ? 1f : (h ? 0.4f : 0f), 0.25f);
            Draw.rrect(g, x, 22, w, 22, 11, Theme.mix(Theme.ui(0xE6090F0B, 0.03f), Theme.a(Theme.accentRgb(), 0x55), a));
            Draw.outline(g, x, 22, w, 22, 11, Theme.mix(Theme.accentSoft(0x44), Theme.accent(), a));
            Draw.centered(g, font, chips[i], x + w / 2, 30, Theme.mix(Theme.TEXT_DIM, Theme.TEXT, a), false);
            hit(x, 22, w, 22, K.FILTER, null, null, i);
            x -= 6;
        }
        x -= 8;
        int hw = font.width("Edytuj HUD") + 22;
        x -= hw;
        boolean hh = hov(mx, my, x, 22, hw, 22);
        float ha = anim("hudbtn", hh ? 1f : 0f, 0.25f);
        Draw.rrect(g, x, 22, hw, 22, 11, Theme.mix(Theme.ui(0xE6090F0B, 0.03f), Theme.a(Theme.accentRgb(), 0x44), ha));
        Draw.outline(g, x, 22, hw, 22, 11, Theme.mix(Theme.accentSoft(0x66), Theme.accent(), ha));
        Draw.centered(g, font, "Edytuj HUD", x + hw / 2, 30, Theme.mix(Theme.TEXT_DIM, Theme.TEXT, ha), false);
        hit(x, 22, hw, 22, K.HUD, null, null, 0);
    }

    private void grid(GuiGraphics g, int mx, int my, List<Module> mods, float drawer) {
        int availW = width - 2 * M - Math.round(drawer * (DRAWER_W + GAP));
        int cols = Math.max(2, Math.min(6, (availW + GAP) / (170 + GAP)));
        int cw = (availW - GAP * (cols - 1)) / cols;
        int rows = (mods.size() + cols - 1) / cols;
        int viewH = gridBottom - GRID_TOP;
        int contentH = rows * (CARD_H + GAP);
        int max = Math.max(0, contentH - viewH);
        scrollTarget = Math.max(0, Math.min(max, scrollTarget));
        scroll += (scrollTarget - scroll) * pl.sepaok.luckvisuals.Anim.k(0.3f);
        gridRect = new int[]{M, GRID_TOP, availW, viewH};

        if (mods.isEmpty()) {
            String s = "Brak modułów do pokazania";
            Draw.centered(g, font, s, M + availW / 2, GRID_TOP + 40, Theme.TEXT_DIM, false);
            return;
        }
        g.enableScissor(M - 4, GRID_TOP, M + availW + 4, gridBottom);
        clipT = GRID_TOP; clipB = gridBottom;
        for (int i = 0; i < mods.size(); i++) {
            Module m = mods.get(i);
            int cx = M + (i % cols) * (cw + GAP), cy = GRID_TOP + (i / cols) * (CARD_H + GAP) - Math.round(scroll);
            if (cy + CARD_H < GRID_TOP - 6 || cy > gridBottom + 6) continue;
            card(g, mx, my, m, cx, cy, cw);
        }
        g.disableScissor();
        clipT = 0; clipB = Integer.MAX_VALUE;
        if (max > 0) { // pasek przewijania
            int th = Math.max(24, viewH * viewH / (contentH));
            int ty = GRID_TOP + Math.round((viewH - th) * (scroll / max));
            Draw.rrect(g, M + availW + 6, ty, 3, th, 1, Theme.accentSoft(0x77));
        }
    }

    private void card(GuiGraphics g, int mx, int my, Module m, int x, int y, int w) {
        boolean hovered = hov(mx, my, x, y, w, CARD_H);
        float hv = anim("h" + m.id, hovered ? 1f : 0f, 0.25f);
        float on = anim("o" + m.id, m.on() ? 1f : 0f, 0.2f);
        y -= Math.round(hv * 2);
        boolean selected = m == sel;
        Draw.rrect(g, x, y, w, CARD_H, 9, Theme.mix(Theme.ui(0xC20A110C, 0.03f), Theme.mix(Theme.ui(0xC8123422, 0.1f), Theme.a(Theme.accentRgb(), 0xC8), Theme.custom() ? 0.18f : 0f), Math.max(on * 0.6f, selected ? 0.8f : 0f)));
        Draw.outline(g, x, y, w, CARD_H, 9, Theme.mix(Theme.borderSoft(0x30), Theme.accent(), Math.max(selected ? 1f : 0f, Math.max(on * 0.7f, hv * 0.55f))));
        // ikona
        Draw.rrect(g, x + 10, y + 10, 22, 22, 11, Theme.mix(Theme.ui(0xFF16201A, 0.08f), Theme.a(Theme.accentRgb(), 0xFF), on * 0.5f));
        Draw.centered(g, font, m.name.substring(0, 1).toUpperCase(Locale.ROOT), x + 21, y + 17, Theme.custom() ? Theme.icon() : Theme.mix(Theme.TEXT_DIM, Theme.TEXT, on), true);
        // nazwa
        String name = font.plainSubstrByWidth(m.name, w - 38 - (m.noToggle ? 12 : 56));
        g.drawString(font, name, x + 40, y + 17, Theme.TEXT, true);
        // przełącznik
        if (!m.noToggle) {
            switchDraw(g, x + w - 40, y + 17 - 3, on);
            hit(x + w - 46, y + 10, 40, 22, K.TOGGLE, m, null, 0);
        }
        // opis (2 linie)
        List<FormattedCharSequence> lines = font.split(Component.literal(m.description), w - 20);
        for (int i = 0; i < Math.min(2, lines.size()); i++)
            g.drawString(font, lines.get(i), x + 10, y + 38 + i * 10, Theme.TEXT_DIM, false);
        // stopka
        if (!m.settings.isEmpty()) g.drawString(font, m.settings.size() + " opcji  ›", x + 10, y + CARD_H - 14, Theme.accentDim(), false);
        boolean fh = hov(mx, my, x + w - 26, y + CARD_H - 22, 22, 18);
        g.drawString(font, m.favorite ? "★" : "☆", x + w - 20, y + CARD_H - 15, m.favorite ? Theme.YELLOW : (fh ? Theme.TEXT : Theme.TEXT_DIM), false);
        hit(x, y, w, CARD_H, K.OPEN, m, null, 0);
        hit(x + w - 28, y + CARD_H - 24, 26, 22, K.FAV, m, null, 0);
        if (!m.noToggle) hit(x + w - 46, y + 10, 40, 22, K.TOGGLE, m, null, 0);
    }

    // ───────── panel ustawień ─────────
    private void drawer(GuiGraphics g, int mx, int my, float anim) {
        int x = width - M - DRAWER_W + Math.round((1 - anim) * (DRAWER_W + M)), y = GRID_TOP, h = gridBottom - GRID_TOP;
        drawerRect = new int[]{x, y, DRAWER_W, h};
        Draw.shadow(g, x, y, DRAWER_W, h, 10);
        Draw.rrect(g, x, y, DRAWER_W, h, 10, Theme.ui(0xE60A110C, 0.04f));
        Draw.outline(g, x, y, DRAWER_W, h, 10, Theme.borderSoft(0x66));
        Module m = sel;
        Draw.scaledText(g, font, m.name, x + 14, y + 12, 1.25f, Theme.TEXT, true);
        boolean ch = hov(mx, my, x + DRAWER_W - 26, y + 8, 18, 18);
        g.drawString(font, "✕", x + DRAWER_W - 22, y + 13, ch ? Theme.TEXT : Theme.TEXT_DIM, false);
        hit(x + DRAWER_W - 28, y + 8, 22, 22, K.CLOSE, m, null, 0);
        List<FormattedCharSequence> lines = font.split(Component.literal(m.description), DRAWER_W - 28);
        for (int i = 0; i < Math.min(3, lines.size()); i++) g.drawString(font, lines.get(i), x + 14, y + 30 + i * 10, Theme.TEXT_DIM, false);
        int hy = y + 30 + Math.min(3, lines.size()) * 10 + 8;
        if (!m.noToggle) {
            float on = anim("do" + m.id, m.on() ? 1f : 0f, 0.25f);
            g.drawString(font, m.on() ? "Włączony" : "Wyłączony", x + 14, hy + 3, m.on() ? Theme.accent() : Theme.TEXT_DIM, false);
            switchDraw(g, x + DRAWER_W - 14 - 30, hy, on);
            hit(x + DRAWER_W - 50, hy - 3, 40, 20, K.DRAWER_TOGGLE, m, null, 0);
        }
        int ly0 = hy + 24, ly1 = y + h - 8;
        g.fill(x + 12, ly0 - 6, x + DRAWER_W - 12, ly0 - 5, Theme.accentSoft(0x33));

        g.enableScissor(x + 1, ly0 - 4, x + DRAWER_W - 1, ly1);
        clipT = ly0 - 4; clipB = ly1;
        int yy = ly0 - Math.round(dScroll);
        int ix = x + 14, iw = DRAWER_W - 28;
        for (Setting s : m.settings) {
            if (s instanceof BoolSetting b) {
                boolean hh = hov(mx, my, x + 6, yy, DRAWER_W - 12, 22);
                if (hh) Draw.rrect(g, x + 6, yy, DRAWER_W - 12, 22, 6, 0x14FFFFFF);
                g.drawString(font, s.name, ix, yy + 7, Theme.TEXT, false);
                float on = anim("b" + m.id + s.id, b.value ? 1f : 0f, 0.3f);
                switchDraw(g, x + DRAWER_W - 14 - 30, yy + 4, on);
                hit(x + 6, yy, DRAWER_W - 12, 22, K.BOOL, m, s, 0);
                yy += 24;
            } else if (s instanceof NumSetting n) {
                g.drawString(font, s.name, ix, yy + 2, Theme.TEXT, false);
                String v = n.display();
                g.drawString(font, v, ix + iw - font.width(v), yy + 2, Theme.accent(), false);
                int ty = yy + 18;
                float frac = (float) ((n.value - n.min) / (n.max - n.min));
                Draw.rrect(g, ix, ty, iw, 4, 2, Theme.ui(0xFF1B2620, 0.12f));
                if (frac > 0) Draw.rrect(g, ix, ty, Math.max(4, Math.round(iw * frac)), 4, 2, Theme.accent());
                int kx = ix + Math.round(iw * frac);
                Draw.rrect(g, kx - 5, ty - 3, 10, 10, 5, Theme.TEXT);
                hit(ix - 4, yy + 12, iw + 8, 18, K.SLIDER, m, s, 0);
                hit(ix - 4, yy + 12, iw + 8, 18, K.SLIDER, m, s, 0);
                yy += 34;
            } else if (s instanceof ColorSetting cs) {
                g.drawString(font, s.name, ix, yy + 2, Theme.TEXT, false);
                Draw.rrect(g, ix + iw - 24, yy, 24, 12, 4, 0xFF000000 | cs.rgb());
                Draw.outline(g, ix + iw - 24, yy, 24, 12, 4, Theme.TEXT);
                for (int c = 0; c < 3; c++) {
                    int ty = yy + 18 + c * 13;
                    for (int i = 0; i < 24; i++) {
                        float t = i / 23f;
                        int col = c == 0 ? Palette.hsv(Math.min(0.999f, t), 0.85f, 1f)
                                : Palette.hsv(Math.min(0.999f, cs.hsv[0]), c == 1 ? t : cs.hsv[1], c == 2 ? t : Math.max(0.35f, cs.hsv[2]));
                        g.fill(ix + iw * i / 24, ty, ix + iw * (i + 1) / 24, ty + 7, 0xFF000000 | col);
                    }
                    int kx = ix + Math.round(iw * cs.hsv[c]);
                    g.fill(kx - 2, ty - 2, kx + 2, ty + 9, 0xFF000000);
                    g.fill(kx - 1, ty - 1, kx + 1, ty + 8, 0xFFFFFFFF);
                    hit(ix - 4, ty - 3, iw + 8, 13, K.COLOR, m, s, c);
                }
                yy += 60;
            } else if (s instanceof ModeSetting md) {
                boolean palette = md.options == Palette.NAMES;
                g.drawString(font, s.name, ix, yy + 2, Theme.TEXT, false);
                String cur = md.current();
                g.drawString(font, cur, ix + iw - font.width(cur), yy + 2, Theme.accent(), false);
                yy += 16;
                if (palette) {
                    int sz = 18, gp = 6, per = Math.max(1, (iw + gp) / (sz + gp));
                    for (int i = 0; i < md.options.length; i++) {
                        int sx = ix + (i % per) * (sz + gp), sy = yy + (i / per) * (sz + gp);
                        int col = 0xFF000000 | Palette.rgb(i, Palette.phase());
                        boolean sh = hov(mx, my, sx, sy, sz, sz);
                        Draw.rrect(g, sx, sy, sz, sz, 6, col);
                        if (md.index == i) Draw.outline(g, sx - 2, sy - 2, sz + 4, sz + 4, 8, Theme.TEXT);
                        else if (sh) Draw.outline(g, sx - 1, sy - 1, sz + 2, sz + 2, 7, Theme.a(0xFFFFFF, 140));
                        hit(sx, sy, sz, sz, K.MODE, m, s, i);
                    }
                    yy += ((md.options.length + per - 1) / per) * (sz + gp) + 6;
                } else {
                    int cx = ix, cyy = yy;
                    for (int i = 0; i < md.options.length; i++) {
                        int cwid = font.width(md.options[i]) + 14;
                        if (cx + cwid > ix + iw) { cx = ix; cyy += 20; }
                        boolean sel = md.index == i, h2 = hov(mx, my, cx, cyy, cwid, 16);
                        Draw.rrect(g, cx, cyy, cwid, 16, 8, sel ? Theme.accent() : (h2 ? Theme.ui(0xFF1F2D25, 0.18f) : Theme.ui(0xFF151F19, 0.1f)));
                        Draw.centered(g, font, md.options[i], cx + cwid / 2, cyy + 4, sel ? Theme.onAccent() : Theme.TEXT_DIM, false);
                        hit(cx, cyy, cwid, 16, K.MODE, m, s, i);
                        cx += cwid + 4;
                    }
                    yy = cyy + 24;
                }
            }
        }
        int contentH = yy + Math.round(dScroll) - ly0 + 8;
        int viewH = ly1 - ly0;
        int max = Math.max(0, contentH - viewH);
        dScrollTarget = Math.max(0, Math.min(max, dScrollTarget));
        dScroll += (dScrollTarget - dScroll) * pl.sepaok.luckvisuals.Anim.k(0.3f);
        g.disableScissor();
        clipT = 0; clipB = Integer.MAX_VALUE;
        if (max > 0) {
            int th = Math.max(20, viewH * viewH / contentH);
            int ty = ly0 + Math.round((viewH - th) * (dScroll / max));
            Draw.rrect(g, x + DRAWER_W - 6, ty, 3, th, 1, Theme.accentSoft(0x88));
        }
    }

    // ───────── pasek kategorii ─────────
    private void dock(GuiGraphics g, int mx, int my) {
        Category[] cats = Category.values();
        float[] w = new float[cats.length];
        float total = 0;
        for (int i = 0; i < cats.length; i++) {
            boolean s = cats[i] == cat && filter.isEmpty() && fil != 2;
            float a = anim("dock" + i, s ? 1f : 0f, 0.22f);
            w[i] = 36 + a * (font.width(cats[i].label) + 8);
            total += w[i] + 4;
        }
        int bx = (int) ((width - total) / 2f) - 6, bw = (int) total + 8;
        Draw.shadow(g, bx, dockY, bw, DOCK_H, 20);
        Draw.rrect(g, bx, dockY, bw, DOCK_H, 20, Theme.ui(0xE60A110C, 0.04f));
        Draw.outline(g, bx, dockY, bw, DOCK_H, 20, Theme.borderSoft(0x55));
        float x = bx + 8;
        for (int i = 0; i < cats.length; i++) {
            Category c = cats[i];
            boolean s = c == cat && filter.isEmpty() && fil != 2;
            float a = anim("dock" + i, s ? 1f : 0f, 0.22f);
            int iw = Math.round(w[i]), ix = Math.round(x), iy = dockY + 5, ih = DOCK_H - 10;
            boolean h = hov(mx, my, ix, iy, iw, ih);
            if (a > 0.02f || h) {
                Draw.rrect(g, ix, iy, iw, ih, ih / 2, Theme.mix(0x00000000, Theme.a(Theme.accentRgb(), 0x44), Math.max(a, h ? 0.4f : 0f)));
                if (a > 0.02f) Draw.outline(g, ix, iy, iw, ih, ih / 2, Theme.mix(Theme.accentSoft(0x30), Theme.accent(), a));
            }
            Draw.centered(g, font, ICON[i], ix + 18, iy + ih / 2 - 4, Theme.custom() ? Theme.icon() : Theme.mix(Theme.TEXT_DIM, Theme.accent(), Math.max(a, h ? 0.5f : 0f)), true);
            if (a > 0.5f) g.drawString(font, c.label, ix + 34, iy + ih / 2 - 4, Theme.a(Theme.TEXT, (int) (255 * a)), false);
            hit(ix, iy, iw, ih, K.CAT, null, null, i);
            x += w[i] + 4;
        }
    }

    // ───────── wejście ─────────
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int btn = event.button();
        if (mx >= width / 2 - 110 && mx < width / 2 + 110 && my >= 22 && my < 44) {
            search.setFocused(true);
            setFocused(search);
            return search.mouseClicked(event, doubleClick);
        }
        search.setFocused(false);
        for (Hit h : hits) {
            if (mx < h.x || mx >= h.x + h.w || my < h.y || my >= h.y + h.h) continue;
            switch (h.k) {
                case TOGGLE, DRAWER_TOGGLE -> {
                    if (btn == 0 && !h.m.noToggle) { toggle(h.m); }
                }
                case FAV -> { if (btn == 0) { h.m.favorite = !h.m.favorite; clickSound(); } }
                case OPEN -> {
                    if (!h.m.settings.isEmpty()) { sel = (sel == h.m) ? null : h.m; dScroll = 0; dScrollTarget = 0; clickSound(); }
                    else if (btn == 0 && !h.m.noToggle) toggle(h.m);
                }
                case CLOSE -> { sel = null; clickSound(); }
                case BOOL -> { if (btn == 0) { ((BoolSetting) h.s).value = !((BoolSetting) h.s).value; clickSound(); } }
                case MODE -> { if (btn == 0) { ((ModeSetting) h.s).index = h.idx; clickSound(); } }
                case SLIDER -> {
                    if (btn == 0) {
                        dragging = (NumSetting) h.s;
                        dragX = h.x + 4; dragW = h.w - 8;
                        double f = (mx - dragX) / (double) dragW;
                        dragging.set(dragging.min + Math.max(0, Math.min(1, f)) * (dragging.max - dragging.min));
                    }
                }
                case COLOR -> {
                    if (btn == 0) {
                        dragColor = (ColorSetting) h.s; dragChannel = h.idx;
                        dragX = h.x + 4; dragW = h.w - 8;
                        h.m.setEnabled(true); // wybór koloru od razu go włącza
                    }
                }
                case CAT -> { cat = Category.values()[h.idx]; fil = fil == 2 ? 0 : fil; filter = ""; search.setValue(""); scrollTarget = 0; clickSound(); }
                case FILTER -> { fil = h.idx; filter = ""; search.setValue(""); scrollTarget = 0; clickSound(); }
                case HUD -> { clickSound(); Minecraft.getInstance().setScreen(new HudEditorScreen()); }
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void toggle(Module m) {
        m.toggle();
        clickSound();
        HudMore.notify(m.name + (m.on() ? "  ON" : "  OFF"), m.on() ? Theme.accentRgb() : 0xE0463A);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        dragColor = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (sel != null && mx >= drawerRect[0] && mx < drawerRect[0] + drawerRect[2] && my >= drawerRect[1] && my < drawerRect[1] + drawerRect[3]) {
            dScrollTarget -= sy * 26;
            return true;
        }
        if (mx >= gridRect[0] - 6 && mx < gridRect[0] + gridRect[2] + 12 && my >= gridRect[1] && my < gridRect[1] + gridRect[3]) {
            scrollTarget -= sy * 40;
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256 && sel != null && !search.isFocused()) { sel = null; return true; } // ESC zamyka panel
        return super.keyPressed(event);
    }
}
