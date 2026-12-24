package pl.sepaok.luckvisuals;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Pomocnicze rysowanie: zaokrąglone prostokąty, cienie, panele, paski. */
public final class Draw {
    private Draw() {}

    private static int inset(int r, int i) {
        double dy = r - i - 0.5;
        return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    public static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int c) {
        if (w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) { g.fill(x, y, x + w, y + h, c); return; }
        g.fill(x, y + r, x + w, y + h - r, c);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            g.fill(x + in, y + i, x + w - in, y + i + 1, c);
            g.fill(x + in, y + h - 1 - i, x + w - in, y + h - i, c);
        }
    }

    /** Cienki (1 px) zaokrąglony obrys. */
    public static void outline(GuiGraphics g, int x, int y, int w, int h, int r, int c) {
        if (w <= 1 || h <= 1) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) { g.renderOutline(x, y, w, h, c); return; }
        g.fill(x, y + r, x + 1, y + h - r, c);
        g.fill(x + w - 1, y + r, x + w, y + h - r, c);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            int to = (i == 0) ? (w - in) : Math.max(in + 1, inset(r, i - 1));
            if (i == 0) {
                g.fill(x + in, y, x + w - in, y + 1, c);
                g.fill(x + in, y + h - 1, x + w - in, y + h, c);
            } else {
                g.fill(x + in, y + i, x + to, y + i + 1, c);
                g.fill(x + w - to, y + i, x + w - in, y + i + 1, c);
                g.fill(x + in, y + h - 1 - i, x + to, y + h - i, c);
                g.fill(x + w - to, y + h - 1 - i, x + w - in, y + h - i, c);
            }
        }
    }

    /** Lekki cień: 2 warstwy zamiast 5 (każda warstwa to kilkanaście wywołań fill). */
    public static void shadow(GuiGraphics g, int x, int y, int w, int h, int r) {
        rrect(g, x - 1, y, w + 2, h + 2, r + 1, 0x14000000);
        rrect(g, x - 2, y - 1, w + 4, h + 4, r + 2, 0x0A000000);
    }

    /** Panel HUD zgodny z ustawieniami HUD Style (Glass / Solid / Outline / Neon). */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        int r = Style.radius();
        int mode = Style.panelMode();
        if (Style.shadow() && mode != 2) shadow(g, x, y, w, h, r);
        int a = (int) (255 * Style.opacity());
        int border = Style.animBorder() ? (0xFF000000 | Palette.rgb(8 + 8, Palette.phase())) : Theme.accentSoft(0x60);
        switch (mode) {
            case 1: rrect(g, x, y, w, h, r, 0xFF0B130E); break;
            case 2: rrect(g, x, y, w, h, r, ((a / 3) << 24) | 0x070C09); break;
            case 3:
                rrect(g, x - 1, y - 1, w + 2, h + 2, r + 1, Theme.accentSoft(0x22));
                rrect(g, x, y, w, h, r, (a << 24) | 0x040806);
                break;
            default: rrect(g, x, y, w, h, r, (a << 24) | 0x070C09);
        }
        if (Style.sheen() && mode != 1) rrect(g, x + 1, y + 1, w - 2, Math.max(2, h / 2), Math.max(0, r - 1), 0x0F7CFFB0);
        if (Style.border() || mode >= 2) outline(g, x, y, w, h, r, mode == 3 ? Theme.accent() : border);
        if (Style.bar()) rrect(g, x + 3, y + 4, 2, Math.max(2, h - 8), 1, Theme.accent());
    }

    /** Prostokąt ze ściętymi narożnikami i pionowym gradientem (3 wywołania). */
    private static void pill(GuiGraphics g, int x, int y, int w, int h, int top, int bottom) {
        if (w <= 2 || h <= 2) { g.fillGradient(x, y, x + w, y + h, top, bottom); return; }
        g.fillGradient(x + 1, y, x + w - 1, y + h, top, bottom);
        g.fillGradient(x, y + 1, x + 1, y + h - 1, top, bottom);
        g.fillGradient(x + w - 1, y + 1, x + w, y + h - 1, top, bottom);
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color) {
        frac = Math.max(0f, Math.min(1f, frac));
        pill(g, x, y, w, h, 0xFF0E1611, 0xFF1A281F);
        int fw = Math.round(w * frac);
        if (fw <= 0) return;
        fw = Math.min(w, Math.max(fw, h));
        if (!Style.glow()) { pill(g, x, y, fw, h, color, color); return; }
        int a = color >>> 24, rgb = color & 0xFFFFFF;
        g.fill(x - 1, y - 1, x + fw + 1, y + h + 1, ((a * 40 / 255) << 24) | rgb);
        g.fill(x - 2, y, x + fw + 2, y + h, ((a * 20 / 255) << 24) | rgb);
        pill(g, x, y, fw, h, Theme.mix(color, (a << 24) | 0xFFFFFF, 0.35f), Theme.mix(color, a << 24, 0.3f));
    }

    /** Pozioma linia 1 px z gradientem o 3 punktach (gradient pionowy obrócony o 90 stopni). */
    public static void underline(GuiGraphics g, int x, int y, int w) {
        int mid = Theme.accent(), edge = Theme.accentSoft(0x10);
        int half = w / 2;
        g.pose().pushMatrix();
        g.pose().translate(x + w, y);
        g.pose().rotate((float) (Math.PI / 2));
        g.fillGradient(0, 0, 1, w - half, edge, mid);
        g.fillGradient(0, w - half, 1, w, mid, edge);
        g.pose().popMatrix();
    }

    public static void text(GuiGraphics g, Font f, String s, int x, int y, int color, boolean shadow) {
        g.drawString(f, s, x, y, color, shadow);
    }

    public static void scaledText(GuiGraphics g, Font f, String s, float x, float y, float scale, int color, boolean shadow) {
        g.pose().pushMatrix();
        g.pose().scale(scale, scale);
        g.drawString(f, s, Math.round(x / scale), Math.round(y / scale), color, shadow);
        g.pose().popMatrix();
    }

    public static void centered(GuiGraphics g, Font f, String s, int cx, int y, int color, boolean shadow) {
        g.drawString(f, s, cx - f.width(s) / 2, y, color, shadow);
    }
}
