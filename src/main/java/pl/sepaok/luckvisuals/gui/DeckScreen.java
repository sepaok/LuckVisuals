package pl.sepaok.luckvisuals.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import pl.sepaok.luckvisuals.*;
import pl.sepaok.luckvisuals.fx.NeonLayer;
import pl.sepaok.luckvisuals.fx.NeonShapes;
import pl.sepaok.luckvisuals.gfx.Quads;
import pl.sepaok.luckvisuals.module.Category;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;
import pl.sepaok.luckvisuals.setting.*;

import java.util.*;

/** Menu główne: okno z bocznym paskiem, listą modułów, panelem ustawień i przebieralnią (przeciąganie kosmetyków). */
public class DeckScreen extends Screen {
    private static final int SIDE = 108, CARD_H = 38, GAP = 6;

    private enum K { TOGGLE, FAV, OPEN, CLOSE, BOOL, SLIDER, MODE, CAT, FILTER, HUD, CONFIGS, KNIFE, FINISH, KSWITCH, COLOR, SKIN, TAB, ITEM, SLOT, RANDOM, CLEAR, STYLE, THEME, HEADLESS, MODELS }
    private record Hit(int x, int y, int w, int h, K k, Module m, Setting s, int idx) {}

    private static final String[] SLOTS = {"back", "head", "face", "arms", "feet", "aura"};
    private static final String[] TABS = {"Plecy", "Głowa", "Twarz", "Ręce", "Stopy", "Aura", "Skin"};
    private static final String[] ICON = {"⚔", "▤", "◎", "❖", "☁", "✦", "🗡", "♪", "⚙"};

    private static Category lastCat = Category.COMBAT;
    private static int lastFilter = 0, lastTab = 0;
    private static boolean lastSkin = false;

    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, Float> anims = new HashMap<>();
    private EditBox search;
    private String filter = "";
    private Module sel;
    private Category cat = lastCat;
    private int fil = lastFilter;              // 0 wszystkie, 1 włączone, 2 ulubione
    private boolean skinTab = lastSkin;
    private int tab = lastTab;
    private float scroll, scrollTarget, dScroll, dScrollTarget;
    private NumSetting dragging;
    private ColorSetting dragColor;
    private int dragChannel;
    private int dragX, dragW;
    private int dragItem = -1;                 // przeciągany kosmetyk z aktualnej zakładki
    private double pressX, pressY;
    private int clipT = 0, clipB = Integer.MAX_VALUE;
    private int wx, wy, ww, wh;
    private int[] gridRect = new int[4], drawerRect = new int[4], preview = new int[4], searchRect = new int[4];

    public DeckScreen() { super(Component.literal("Luck Visuals")); }

    @Override public boolean isPauseScreen() { return false; }

    private void layout() {
        ww = Math.min(width - 16, 620);
        wh = Math.min(height - 16, 350);
        wx = (width - ww) / 2;
        wy = (height - wh) / 2;
    }

    @Override
    protected void init() {
        layout();
        search = new EditBox(font, 0, 0, 100, 12, Component.literal("search"));
        search.setBordered(false);
        search.setMaxLength(24);
        search.setHint(Component.literal("Szukaj…"));
        search.setValue(filter);
        search.setResponder(s -> { filter = s.toLowerCase(Locale.ROOT).trim(); scrollTarget = 0; if (!filter.isEmpty()) skinTab = false; });
        addWidget(search);
    }

    @Override
    public void removed() { lastCat = cat; lastFilter = fil; lastSkin = skinTab; lastTab = tab; Config.save(); super.removed(); }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        if (Modules.CLICK_GUI.b("blur").value) super.renderBackground(g, mx, my, pt);
        g.fill(0, 0, width, height, ((int) (Modules.CLICK_GUI.n("dim").value * 255) << 24) | 0x020305);
    }

    // ───────── kolory motywu: tło lekko zabarwione akcentem ─────────
    private static int tone(int base, float k) {
        return Theme.custom() ? Theme.ui(base, k * 1.2f) : Theme.mix(base, (base & 0xFF000000) | Theme.accentRgb(), k);
    }
    private static int cWindow() { return tone(0xF20B0D12, 0.03f); }
    private static int cSide() { return tone(0xF207090D, 0.025f); }
    private static int cCard() { return tone(0xFF12151D, 0.06f); }
    private static int cField() { return tone(0xFF1A1E28, 0.09f); }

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
        Draw.rrect(g, x, y, 24, 12, 6, Theme.mix(cField(), Theme.accent(), on));
        int kx = x + 2 + Math.round(on * 12);
        Draw.rrect(g, kx, y + 2, 8, 8, 4, Theme.mix(0xFFAEB4C4, 0xFFFFFFFF, on));
    }

    private void button(GuiGraphics g, int mx, int my, String label, int x, int y, int w, boolean active, K k, int idx) {
        boolean h = hov(mx, my, x, y, w, 15);
        Draw.rrect(g, x, y, w, 15, 6, active ? Theme.a(Theme.accentRgb(), 0x66) : h ? tone(0xFF232836, 0.12f) : cField());
        if (active) Draw.outline(g, x, y, w, 15, 6, Theme.accent());
        Draw.centered(g, font, label, x + w / 2, y + 4, active || h ? Theme.TEXT : Theme.TEXT_DIM, false);
        hit(x, y, w, 15, k, null, null, idx);
    }

    // ───────── rysowanie ─────────
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        Theme.refresh();
        layout();
        if (dragColor != null) dragColor.hsv[dragChannel] = (float) Math.max(0, Math.min(1, (mx - dragX) / (double) Math.max(1, dragW)));
        if (dragging != null) {
            double f = (mx - dragX) / (double) Math.max(1, dragW);
            dragging.set(dragging.min + Math.max(0, Math.min(1, f)) * (dragging.max - dragging.min));
        }
        hits.clear();
        clipT = 0; clipB = Integer.MAX_VALUE;

        Draw.shadow(g, wx, wy, ww, wh, 12);
        Draw.rrect(g, wx, wy, ww, wh, 12, cWindow());
        Draw.rrect(g, wx, wy, SIDE, wh, 12, cSide());
        Draw.outline(g, wx, wy, ww, wh, 12, Theme.accentSoft(0x44));
        sidebar(g, mx, my);
        header(g, mx, my);
        if (skinTab) dressingRoom(g, mx, my);
        else if (cat == Category.KNIVES && filter.isEmpty() && fil != 2) knives(g, mx, my);
        else modules(g, mx, my);
        if (dragItem >= 0) { // kosmetyk „w ręce”
            Draw.rrect(g, mx - 16, my - 16, 32, 32, 8, Theme.a(Theme.accentRgb(), 0x44));
            icon(g, tab, dragItem, mx, my, 24);
        }
    }

    private void sidebar(GuiGraphics g, int mx, int my) {
        int x = wx + 6, w = SIDE - 12, y = wy + 8;
        Draw.rrect(g, x + 2, y, 18, 18, 6, Theme.a(Theme.accentRgb(), 0x55));
        Draw.centered(g, font, "✦", x + 11, y + 5, Theme.accent(), true);
        g.drawString(font, "Luck Visuals", x + 24, y + 1, Theme.TEXT, true);
        g.drawString(font, "by sepa_ok", x + 24, y + 11, Theme.TEXT_DIM, false);
        y += 27;
        int row = Math.max(12, Math.min(19, (wh - 27 - 8 - 34 - 6) / 13));
        Category[] cats = Category.values();
        for (int i = 0; i < cats.length + 4; i++) {
            boolean skin = i == cats.length, cfg = i == cats.length + 1, hud = i == cats.length + 2, models = i == cats.length + 3;
            boolean active = skin ? skinTab : !models && !hud && !cfg && !skinTab && filter.isEmpty() && fil != 2 && cats[i] == cat;
            boolean h = hov(mx, my, x, y, w, row - 1);
            float a = anim("side" + i, active ? 1f : h ? 0.45f : 0f, 0.25f);
            if (a > 0.01f) Draw.rrect(g, x, y, w, row - 1, 6, Theme.a(Theme.accentRgb(), (int) (0x40 * a)));
            if (active) Draw.rrect(g, x, y + 3, 2, row - 7, 1, Theme.accent());
            int ty = y + (row - 9) / 2;
            String ic = skin ? "★" : cfg ? "✔" : hud ? "✎" : models ? "3D" : ICON[i], label = skin ? "Skin" : cfg ? "Configi" : hud ? "Edytuj HUD" : models ? "Modele 3D" : cats[i].label;
            Draw.centered(g, font, ic, x + 11, ty, active ? Theme.accent() : Theme.TEXT_DIM, false);
            g.drawString(font, label, x + 21, ty, Theme.mix(Theme.TEXT_DIM, Theme.TEXT, Math.min(1f, a * 1.6f)), false);
            hit(x, y, w, row - 1, skin ? K.SKIN : cfg ? K.CONFIGS : hud ? K.HUD : models ? K.MODELS : K.CAT, null, null, i);
            y += row;
        }
        // kolory motywu
        int[] acc = Theme.accents();
        int dy = wy + wh - 30;
        for (int i = 0; i < acc.length; i++) {
            int dx = x + 4 + (i % 5) * 19, yy = dy + (i / 5) * 13;
            boolean active = !Theme.custom() && Modules.CLICK_GUI.m("accent").index == i;
            Draw.rrect(g, dx, yy, 10, 10, 5, 0xFF000000 | acc[i]);
            if (active) Draw.outline(g, dx - 2, yy - 2, 14, 14, 7, 0xFFFFFFFF);
            hit(dx - 3, yy - 2, 17, 13, K.THEME, null, null, i);
        }
    }

    private void header(GuiGraphics g, int mx, int my) {
        int x = wx + SIDE + 10, y = wy + 8;
        String title = skinTab ? "Skin" : !filter.isEmpty() ? "Wyniki" : fil == 2 ? "Ulubione" : cat.label;
        Draw.scaledText(g, font, title, x, y, 1.3f, Theme.TEXT, true);
        g.drawString(font, skinTab ? "Przeciągnij kosmetyk na postać" : cat == Category.KNIVES ? "Widać je, gdy trzymasz miecz (F6: oglądanie)" : "Kliknij kartę, aby zobaczyć opcje", x, y + 14, Theme.TEXT_DIM, false);
        int sw = 110, sx = wx + ww - sw - 10;
        searchRect = new int[]{sx, y + 2, sw, 18};
        Draw.rrect(g, sx, y + 2, sw, 18, 7, cField());
        if (search.isFocused()) Draw.outline(g, sx, y + 2, sw, 18, 7, Theme.accent());
        search.setX(sx + 8); search.setY(y + 7); search.setWidth(sw - 14);
        search.render(g, mx, my, 0);
        if (!skinTab && !(cat == Category.KNIVES && filter.isEmpty() && fil != 2)) {
            String[] chips = {"Wszystkie", "Włączone", "★"};
            int cx = sx - 6;
            boolean room = ww > 430;
            for (int i = chips.length - 1; i >= 0 && room; i--) {
                int w = font.width(chips[i]) + 12;
                cx -= w;
                button(g, mx, my, chips[i], cx, y + 4, w, fil == i && filter.isEmpty(), K.FILTER, i);
                cx -= 4;
            }
        }
    }

    // ───────── lista modułów + panel ustawień ─────────
    private void modules(GuiGraphics g, int mx, int my) {
        int x = wx + SIDE + 10, y = wy + 38, h = wh - 46;
        int total = ww - SIDE - 20;
        int panel = sel != null ? Math.max(170, Math.min(220, total / 2)) : 0;
        int availW = total - (panel > 0 ? panel + 8 : 0);
        int cols = availW >= 330 ? 2 : 1;
        int cw = (availW - GAP * (cols - 1)) / cols;
        List<Module> mods = visible();
        int rows = (mods.size() + cols - 1) / cols, contentH = rows * (CARD_H + GAP);
        int max = Math.max(0, contentH - h);
        scrollTarget = Math.max(0, Math.min(max, scrollTarget));
        scroll += (scrollTarget - scroll) * pl.sepaok.luckvisuals.Anim.k(0.3f);
        gridRect = new int[]{x, y, availW, h};
        if (mods.isEmpty()) Draw.centered(g, font, "Brak modułów", x + availW / 2, y + 30, Theme.TEXT_DIM, false);
        g.enableScissor(x - 1, y, x + availW + 1, y + h);
        clipT = y; clipB = y + h;
        for (int i = 0; i < mods.size(); i++) {
            Module m = mods.get(i);
            int cx = x + (i % cols) * (cw + GAP), cy = y + (i / cols) * (CARD_H + GAP) - Math.round(scroll);
            if (cy + CARD_H < y || cy > y + h) continue;
            card(g, mx, my, m, cx, cy, cw);
        }
        g.disableScissor();
        clipT = 0; clipB = Integer.MAX_VALUE;
        if (sel != null) {
            int px = x + availW + 8;
            drawerRect = new int[]{px, y, panel, h};
            Draw.rrect(g, px, y, panel, h, 8, cCard());
            Draw.outline(g, px, y, panel, h, 8, Theme.accentSoft(0x44));
            g.drawString(font, font.plainSubstrByWidth(sel.name, panel - 34), px + 10, y + 8, Theme.TEXT, true);
            g.drawString(font, "✕", px + panel - 16, y + 8, hov(mx, my, px + panel - 22, y + 2, 20, 18) ? Theme.TEXT : Theme.TEXT_DIM, false);
            hit(px + panel - 22, y + 2, 20, 18, K.CLOSE, sel, null, 0);
            g.fill(px + 8, y + 22, px + panel - 8, y + 23, Theme.accentSoft(0x33));
            scrollSettings(g, mx, my, sel, shown(sel), px, y + 26, panel, h - 30);
        }
    }

    private void card(GuiGraphics g, int mx, int my, Module m, int x, int y, int w) {
        boolean hovered = hov(mx, my, x, y, w, CARD_H);
        float hv = anim("h" + m.id, hovered ? 1f : 0f, 0.25f);
        float on = anim("o" + m.id, m.on() ? 1f : 0f, 0.2f);
        boolean selected = m == sel;
        Draw.rrect(g, x, y, w, CARD_H, 8, Theme.mix(cCard(), Theme.a(Theme.accentRgb(), 0xFF), on * 0.10f + hv * 0.05f));
        if (selected || hv > 0.02f) Draw.outline(g, x, y, w, CARD_H, 8, Theme.a(Theme.accentRgb(), selected ? 0xFF : (int) (0x70 * hv)));
        g.drawString(font, font.plainSubstrByWidth(m.name, w - 64), x + 9, y + 8, Theme.TEXT, true);
        String d = m.description;
        if (font.width(d) > w - 34) d = font.plainSubstrByWidth(d, w - 40) + "…";
        g.drawString(font, d, x + 9, y + 23, Theme.TEXT_DIM, false);
        boolean fh = hov(mx, my, x + w - 20, y + 19, 16, 16);
        g.drawString(font, m.favorite ? "★" : "☆", x + w - 16, y + 23, m.favorite ? Theme.YELLOW : fh ? Theme.TEXT : Theme.a(Theme.TEXT_DIM, 120), false);
        hit(x, y, w, CARD_H, K.OPEN, m, null, 0);
        hit(x + w - 22, y + 19, 20, 18, K.FAV, m, null, 0);
        if (!m.noToggle) {
            switchDraw(g, x + w - 32, y + 6, on);
            hit(x + w - 36, y + 2, 34, 18, K.TOGGLE, m, null, 0);
        }
    }

    /** Wybór monety pokazujemy tylko przy animacji „Coin” (albo losowej). */
    private static List<Setting> shown(Module m) {
        if (m != Modules.KILL_ANIM) return m.settings;
        int style = m.m("style").index;
        if (style == 0 || style == m.m("style").options.length - 1) return m.settings;
        List<Setting> out = new ArrayList<>(m.settings);
        out.remove(m.m("coin"));
        return out;
    }

    private void scrollSettings(GuiGraphics g, int mx, int my, Module m, List<Setting> list, int x, int y, int w, int h) {
        g.enableScissor(x + 1, y, x + w - 1, y + h);
        clipT = y; clipB = y + h;
        int contentH = settings(g, mx, my, m, list, x, y + 2 - Math.round(dScroll), w) + Math.round(dScroll) - y + 4;
        int max = Math.max(0, contentH - h);
        dScrollTarget = Math.max(0, Math.min(max, dScrollTarget));
        dScroll += (dScrollTarget - dScroll) * pl.sepaok.luckvisuals.Anim.k(0.3f);
        g.disableScissor();
        clipT = 0; clipB = Integer.MAX_VALUE;
        if (max > 0) {
            int th = Math.max(16, h * h / contentH);
            Draw.rrect(g, x + w - 5, y + Math.round((h - th) * (dScroll / max)), 3, th, 1, Theme.accentSoft(0x88));
        }
    }

    /** Rysuje ustawienia od wysokości yy; zwraca dolną krawędź. */
    private int settings(GuiGraphics g, int mx, int my, Module m, List<Setting> list, int x, int yy, int w) {
        int ix = x + 10, iw = w - 20;
        for (Setting s : list) {
            if (s instanceof BoolSetting b) {
                boolean hh = hov(mx, my, x + 6, yy, w - 12, 22);
                if (hh) Draw.rrect(g, x + 6, yy, w - 12, 22, 6, 0x14FFFFFF);
                g.drawString(font, s.name, ix, yy + 7, Theme.TEXT, false);
                float on = anim("b" + m.id + s.id, b.value ? 1f : 0f, 0.3f);
                switchDraw(g, x + w - 14 - 30, yy + 4, on);
                hit(x + 6, yy, w - 12, 22, K.BOOL, m, s, 0);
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
        return yy;
    }

    // ───────── zakładka noży: karty z modelami, kolory i ustawienia ─────────
    private void knives(GuiGraphics g, int mx, int my) {
        Module m = Modules.KNIFE;
        int x = wx + SIDE + 10, y = wy + 38, h = wh - 46, w = ww - SIDE - 20;
        drawerRect = new int[]{x, y, w, h};
        g.enableScissor(x - 2, y, x + w + 2, y + h);
        clipT = y; clipB = y + h;
        int max = Math.max(0, knifeContent - h);
        dScrollTarget = Math.max(0, Math.min(max, dScrollTarget));
        dScroll += (dScrollTarget - dScroll) * pl.sepaok.luckvisuals.Anim.k(0.3f);
        int top = y - Math.round(dScroll), yy = top;

        ModeSetting knife = m.m("knife"), finish = m.m("finish");
        // duży podgląd z włącznikiem
        Draw.rrect(g, x, yy, w, 74, 8, cCard());
        Draw.outline(g, x, yy, w, 74, 8, Theme.accentSoft(0x44));
        KnifeTab.draw(g, knife.index, finish.index, x + 20, yy + 18, w - 40, 50);
        g.drawString(font, knife.current() + " | " + finish.current(), x + 9, yy + 7, Theme.TEXT, true);
        switchDraw(g, x + w - 32, yy + 6, anim("knife", m.on() ? 1f : 0f, 0.2f));
        hit(x + w - 36, yy + 2, 34, 18, K.KSWITCH, m, null, 0);
        yy += 80;

        int cols = Math.max(3, Math.min(5, w / 80)), cw = (w - (cols - 1) * GAP) / cols, ch = 46;
        for (int i = 0; i < knife.options.length; i++) {
            int cx = x + (i % cols) * (cw + GAP), cy = yy + (i / cols) * (ch + GAP);
            boolean active = knife.index == i, hv = hov(mx, my, cx, cy, cw, ch);
            Draw.rrect(g, cx, cy, cw, ch, 8, active ? Theme.a(Theme.accentRgb(), 0x40) : hv ? tone(0xFF232836, 0.12f) : cCard());
            if (active) Draw.outline(g, cx, cy, cw, ch, 8, Theme.accent());
            if (cy + ch > y && cy < y + h) KnifeTab.draw(g, i, finish.index, cx + 6, cy + 4, cw - 12, 28);
            Draw.centered(g, font, knife.options[i], cx + cw / 2, cy + ch - 11, Theme.TEXT, false);
            hit(cx, cy, cw, ch, K.KNIFE, m, knife, i);
        }
        yy += ((knife.options.length + cols - 1) / cols) * (ch + GAP) + 2;

        g.drawString(font, "Kolor", x + 2, yy, Theme.TEXT, true);
        yy += 13;
        int fc = Math.max(3, w / 92), fw = (w - (fc - 1) * 4) / fc;
        for (int i = 0; i < finish.options.length; i++) {
            int cx = x + (i % fc) * (fw + 4), cy = yy + (i / fc) * 22;
            boolean active = finish.index == i, hv = hov(mx, my, cx, cy, fw, 19);
            Draw.rrect(g, cx, cy, fw, 19, 7, active ? Theme.a(Theme.accentRgb(), 0x50) : hv ? tone(0xFF232836, 0.12f) : cCard());
            if (active) Draw.outline(g, cx, cy, fw, 19, 7, Theme.accent());
            Draw.rrect(g, cx + 4, cy + 4, 11, 11, 5, 0xFF000000 | pl.sepaok.luckvisuals.knife.KnifeGeo.accent(i));
            g.drawString(font, font.plainSubstrByWidth(finish.options[i], fw - 20), cx + 18, cy + 6, Theme.TEXT, false);
            hit(cx, cy, fw, 19, K.FINISH, m, finish, i);
        }
        yy += ((finish.options.length + fc - 1) / fc) * 22 + 6;
        yy = settings(g, mx, my, m, m.settings.subList(2, m.settings.size()), x - 6, yy, w + 12);
        knifeContent = yy - top;
        g.disableScissor();
        clipT = 0; clipB = Integer.MAX_VALUE;
    }
    private int knifeContent;

    // ───────── przebieralnia ─────────
    private ModeSetting slot(int t) { return Modules.NEON.m(SLOTS[t]); }

    private void dressingRoom(GuiGraphics g, int mx, int my) {
        int x = wx + SIDE + 10, y = wy + 38, h = wh - 46;
        int total = ww - SIDE - 20;
        int pw = Math.max(110, Math.min(170, total * 2 / 5));
        preview = new int[]{x, y, pw, h};
        Draw.rrect(g, x, y, pw, h, 8, cCard());
        boolean over = dragItem >= 0 && hov(mx, my, x, y, pw, h);
        Draw.outline(g, x, y, pw, h, 8, over ? Theme.accent() : Theme.accentSoft(0x44));
        int bw = (pw - 14) / 2;
        button(g, mx, my, "Losuj", x + 5, y + 5, bw, false, K.RANDOM, 0);
        button(g, mx, my, "Wyczyść", x + 9 + bw, y + 5, bw, false, K.CLEAR, 0);

        int slotsY = y + h - 50;
        var mc = Minecraft.getInstance();
        if (mc.player != null) {
            int size = Math.max(24, Math.min(70, (slotsY - y - 30) / 3));
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 2, y + 22, x + pw - 2, slotsY - 2, size, 0.0625f, mx, my, mc.player);
        }
        int cw = (pw - 14) / 3;
        for (int i = 0; i < SLOTS.length; i++) {
            int cx = x + 5 + (i % 3) * (cw + 2), cy = slotsY + (i / 3) * 23;
            ModeSetting md = slot(i);
            boolean full = md.index > 0 && Modules.NEON.on();
            Draw.rrect(g, cx, cy, cw, 21, 5, full ? Theme.a(Theme.accentRgb(), 0x38) : cField());
            g.drawString(font, font.plainSubstrByWidth(TABS[i], cw - 6), cx + 3, cy + 2, Theme.TEXT_DIM, false);
            g.drawString(font, font.plainSubstrByWidth(full ? md.current() : "pusto", cw - 6), cx + 3, cy + 12, full ? Theme.TEXT : Theme.a(Theme.TEXT_DIM, 140), false);
            hit(cx, cy, cw, 21, K.SLOT, Modules.NEON, md, i);
        }

        int rx = x + pw + 8, rw = total - pw - 8;
        int tx = rx, ty = y;
        for (int i = 0; i < TABS.length; i++) {
            int w = font.width(TABS[i]) + 10;
            if (tx + w > rx + rw) { tx = rx; ty += 17; }
            button(g, mx, my, TABS[i], tx, ty, w, tab == i, K.TAB, i);
            tx += w + 3;
        }
        int gy = ty + 19;
        drawerRect = new int[]{rx, gy, rw, y + h - gy};
        Draw.rrect(g, rx, gy, rw, y + h - gy, 8, cCard());

        boolean skin = tab == 6;
        String[] names = skin ? Modules.SKIN_FX.m("style").options : slot(tab).options;
        int cols = Math.max(3, rw / 56), tw = (rw - 8 - (cols - 1) * 4) / cols, th = 40;
        int first = skin ? 0 : 1, count = names.length - first;
        int gridH = ((count + cols - 1) / cols) * (th + 4);
        g.enableScissor(rx + 1, gy + 1, rx + rw - 1, y + h - 1);
        clipT = gy + 1; clipB = y + h - 1;
        int max = Math.max(0, skinContent - (y + h - gy - 8));
        dScrollTarget = Math.max(0, Math.min(max, dScrollTarget));
        dScroll += (dScrollTarget - dScroll) * pl.sepaok.luckvisuals.Anim.k(0.3f);
        int top = gy + 4 - Math.round(dScroll);
        for (int i = 0; i < count; i++) {
            int item = i + first, cx = rx + 4 + (i % cols) * (tw + 4), cy = top + (i / cols) * (th + 4);
            boolean active = skin ? Modules.SKIN_FX.on() && Modules.SKIN_FX.m("style").index == item : Modules.NEON.on() && slot(tab).index == item;
            boolean hv = hov(mx, my, cx, cy, tw, th);
            Draw.rrect(g, cx, cy, tw, th, 7, active ? Theme.a(Theme.accentRgb(), 0x50) : hv ? tone(0xFF232836, 0.12f) : cField());
            if (active) Draw.outline(g, cx, cy, tw, th, 7, Theme.accent());
            if (skin) {
                int c1 = pl.sepaok.luckvisuals.fx.SkinFx.color1(), c2 = pl.sepaok.luckvisuals.fx.SkinFx.color2();
                int[][] sw = {{c1, c2}, {0xFFFFFF, c1}, {c1, 0x10131A}, {0xFFFFFF, c1}, {c1, 0x05060C}, {0x05070B, c1}};
                Draw.rrect(g, cx + tw / 2 - 9, cy + 5, 18, 18, 5, 0xFF000000 | sw[item][1]);
                Draw.rrect(g, cx + tw / 2 - 5, cy + 9, 10, 10, 3, 0xFF000000 | sw[item][0]);
                hit(cx, cy, tw, th, K.STYLE, Modules.SKIN_FX, null, item);
            } else {
                icon(g, tab, item, cx + tw / 2, cy + 15, 22);
                hit(cx, cy, tw, th, K.ITEM, Modules.NEON, null, item);
            }
            Draw.centered(g, font, font.plainSubstrByWidth(names[item], tw - 2), cx + tw / 2, cy + th - 10, Theme.TEXT, false);
        }
        int sy = top + gridH + 2;
        g.fill(rx + 8, sy, rx + rw - 8, sy + 1, Theme.accentSoft(0x33));
        sy += 5;
        if (skin) {
            float on = anim("headless", Modules.HEADLESS.on() ? 1f : 0f, 0.3f);
            g.drawString(font, "Bez głowy", rx + 10, sy + 3, Theme.TEXT, false);
            switchDraw(g, rx + rw - 34, sy + 1, on);
            hit(rx + 4, sy - 1, rw - 8, 17, K.HEADLESS, Modules.HEADLESS, null, 0);
            sy += 20;
            List<Setting> list = Modules.SKIN_FX.settings.subList(1, Modules.SKIN_FX.settings.size());
            sy = settings(g, mx, my, Modules.SKIN_FX, list, rx, sy, rw);
        } else {
            List<Setting> list = Modules.NEON.settings.subList(SLOTS.length, Modules.NEON.settings.size());
            sy = settings(g, mx, my, Modules.NEON, list, rx, sy, rw);
        }
        skinContent = sy + Math.round(dScroll) - gy;
        g.disableScissor();
        clipT = 0; clipB = Integer.MAX_VALUE;
    }
    private int skinContent;

    // ───────── ikonki: te same kształty co na postaci, rzut z przodu ─────────
    private void icon(GuiGraphics g, int t, int item, int cx, int cy, int size) {
        if (t > 5) return;
        NeonShapes.Look l = NeonLayer.look(t != 0 && t != 5);
        l.glow = 0; l.effect = 0; l.motion = 0; l.scale = 1; l.walk = 0;
        double[] b = {1e9, 1e9, -1e9, -1e9};
        List<double[]> polys = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        NeonShapes.Pen pen = new NeonShapes.Pen() {
            private void add(int argb, double... xyz) {
                double[] p = new double[8];
                for (int i = 0; i < 4; i++) { // lekki widok z góry, żeby pierścienie nie były płaską kreską
                    p[i * 2] = xyz[i * 3] + xyz[i * 3 + 2] * 0.25;
                    p[i * 2 + 1] = xyz[i * 3 + 1] + xyz[i * 3 + 2] * 0.35;
                    b[0] = Math.min(b[0], p[i * 2]); b[1] = Math.min(b[1], p[i * 2 + 1]);
                    b[2] = Math.max(b[2], p[i * 2]); b[3] = Math.max(b[3], p[i * 2 + 1]);
                }
                polys.add(p); colors.add(argb);
            }
            @Override public void line(double x1, double y1, double z1, double x2, double y2, double z2, double w, int argb) {
                double dx = x2 - x1, dy = y2 - y1, len = Math.sqrt(dx * dx + dy * dy);
                double nx = len < 1e-6 ? w / 2 : -dy / len * w / 2, ny = len < 1e-6 ? 0 : dx / len * w / 2;
                add(argb, x1 - nx, y1 - ny, z1, x1 + nx, y1 + ny, z1, x2 + nx, y2 + ny, z2, x2 - nx, y2 - ny, z2);
            }
            @Override public void quad(double x1, double y1, double z1, double x2, double y2, double z2,
                                       double x3, double y3, double z3, double x4, double y4, double z4, int argb) {
                add(argb, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4);
            }
        };
        switch (t) {
            case 0 -> NeonShapes.back(pen, item, l);
            case 1 -> NeonShapes.head(pen, item, l);
            case 2 -> NeonShapes.face(pen, item, l);
            case 3 -> NeonShapes.arm(pen, item, 1, l);
            case 4 -> NeonShapes.leg(pen, item, 1, l);
            default -> NeonShapes.aura(pen, item, l);
        }
        if (polys.isEmpty()) return;
        double sc = size / Math.max(0.05, Math.max(b[2] - b[0], b[3] - b[1]));
        double ox = (b[0] + b[2]) / 2, oy = (b[1] + b[3]) / 2;
        Quads q = new Quads();
        for (int i = 0; i < polys.size(); i++) {
            double[] p = polys.get(i);
            float[] v = new float[8];
            for (int k = 0; k < 4; k++) { v[k * 2] = (float) (cx + (p[k * 2] - ox) * sc); v[k * 2 + 1] = (float) (cy + (p[k * 2 + 1] - oy) * sc); }
            int c = colors.get(i);
            q.poly(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], c, c, c, c);
        }
        q.submit(g);
    }

    private void equip(int t, int item) {
        Modules.NEON.setEnabled(true);
        slot(t).index = item;
        clickSound();
    }

    // ───────── wejście ─────────
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int btn = event.button();
        if (mx >= searchRect[0] && mx < searchRect[0] + searchRect[2] && my >= searchRect[1] && my < searchRect[1] + searchRect[3]) {
            search.setFocused(true);
            setFocused(search);
            return search.mouseClicked(event, doubleClick);
        }
        search.setFocused(false);
        for (Hit h : hits) {
            if (mx < h.x || mx >= h.x + h.w || my < h.y || my >= h.y + h.h) continue;
            switch (h.k) {
                case TOGGLE -> {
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
                case CAT -> { cat = Category.values()[h.idx]; skinTab = false; sel = null; fil = fil == 2 ? 0 : fil; filter = ""; search.setValue(""); scrollTarget = 0; clickSound(); }
                case SKIN -> { skinTab = true; sel = null; dScroll = 0; dScrollTarget = 0; search.setValue(""); clickSound(); }
                case TAB -> { tab = h.idx; dScroll = 0; dScrollTarget = 0; clickSound(); }
                case ITEM -> { if (btn == 0) { dragItem = h.idx; pressX = mx; pressY = my; } }
                case SLOT -> { tab = h.idx; dScroll = 0; dScrollTarget = 0; ((ModeSetting) h.s).index = 0; clickSound(); }
                case CLEAR -> { for (int i = 0; i < SLOTS.length; i++) slot(i).index = 0; Modules.SKIN_FX.setEnabled(false); Modules.HEADLESS.setEnabled(false); clickSound(); }
                case RANDOM -> {
                    Random r = new Random();
                    for (int i = 0; i < SLOTS.length; i++) slot(i).index = r.nextInt(slot(i).options.length);
                    Modules.NEON.setEnabled(true); clickSound();
                }
                case STYLE -> {
                    ModeSetting st = Modules.SKIN_FX.m("style");
                    if (Modules.SKIN_FX.on() && st.index == h.idx) Modules.SKIN_FX.setEnabled(false);
                    else { st.index = h.idx; Modules.SKIN_FX.setEnabled(true); }
                    clickSound();
                }
                case HEADLESS -> { Modules.HEADLESS.toggle(); clickSound(); }
                case THEME -> { Modules.HUD_COLORS.setEnabled(false); Modules.CLICK_GUI.m("accent").index = h.idx; clickSound(); }
                case FILTER -> { fil = h.idx; filter = ""; search.setValue(""); scrollTarget = 0; clickSound(); }
                case KNIFE, FINISH -> { if (btn == 0) { ((ModeSetting) h.s).index = h.idx; h.m.setEnabled(true); clickSound(); } }
                case KSWITCH -> { if (btn == 0) toggle(h.m); }
                case CONFIGS -> { clickSound(); Minecraft.getInstance().setScreen(new ConfigScreen()); }
                case HUD -> { clickSound(); Minecraft.getInstance().setScreen(new HudEditorScreen()); }
                case MODELS -> { clickSound(); Minecraft.getInstance().setScreen(new Model3DScreen()); }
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
        if (dragItem >= 0) {
            double mx = event.x(), my = event.y();
            boolean onBody = mx >= preview[0] && mx < preview[0] + preview[2] && my >= preview[1] && my < preview[1] + preview[3];
            boolean click = Math.abs(mx - pressX) < 4 && Math.abs(my - pressY) < 4;
            if (click && Modules.NEON.on() && slot(tab).index == dragItem) { slot(tab).index = 0; clickSound(); } // drugi klik zdejmuje
            else if (click || onBody) equip(tab, dragItem);
            dragItem = -1;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if ((sel != null || skinTab || cat == Category.KNIVES && filter.isEmpty() && fil != 2) && mx >= drawerRect[0] && mx < drawerRect[0] + drawerRect[2] && my >= drawerRect[1] && my < drawerRect[1] + drawerRect[3]) {
            dScrollTarget -= sy * 26;
            return true;
        }
        if (!skinTab && mx >= gridRect[0] - 6 && mx < gridRect[0] + gridRect[2] + 12 && my >= gridRect[1] && my < gridRect[1] + gridRect[3]) {
            scrollTarget -= sy * 30;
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
