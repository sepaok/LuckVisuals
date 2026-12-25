package pl.sepaok.luckvisuals;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Pomocnicze rysowanie: zaokrąglone prostokąty, cienie, panele, paski. */
public final class Draw {
    private Draw() {}

    /** Kolor z uwzględnieniem przenikania aktualnego elementu HUD. */
    public static int faded(int c) {
        if (Theme.alpha >= 0.999f) return c;
        return ((int) ((c >>> 24) * Theme.alpha) << 24) | (c & 0xFFFFFF);
    }

    public static void fill(GuiGraphics g, int x0, int y0, int x1, int y1, int c) {
        c = faded(c);
        if ((c >>> 24) != 0) g.fill(x0, y0, x1, y1, c);
    }

    public static void gradient(GuiGraphics g, int x0, int y0, int x1, int y1, int top, int bottom) {
        g.fillGradient(x0, y0, x1, y1, faded(top), faded(bottom));
    }

    public static void str(GuiGraphics g, Font f, String s, int x, int y, int color, boolean shadow) {
        color = faded(color);
        if ((color >>> 24) >= 8) g.drawString(f, s, x, y, color, shadow);
    }

    /** Skraca tekst do szerokości, dodając wielokropek. */
    public static String ellipsize(Font f, String s, int width) {
        if (f.width(s) <= width) return s;
        return f.plainSubstrByWidth(s, Math.max(0, width - f.width("…"))) + "…";
    }

    private static int inset(int r, int i) {
        double dy = r - i - 0.5;
        return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    public static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int c) {
        if (w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) { fill(g, x, y, x + w, y + h, c); return; }
        fill(g, x, y + r, x + w, y + h - r, c);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            fill(g, x + in, y + i, x + w - in, y + i + 1, c);
            fill(g, x + in, y + h - 1 - i, x + w - in, y + h - i, c);
        }
    }

    /** Cienki (1 px) zaokrąglony obrys. */
    public static void outline(GuiGraphics g, int x, int y, int w, int h, int r, int c) {
        if (w <= 1 || h <= 1) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) { g.renderOutline(x, y, w, h, faded(c)); return; }
        fill(g, x, y + r, x + 1, y + h - r, c);
        fill(g, x + w - 1, y + r, x + w, y + h - r, c);
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            int to = (i == 0) ? (w - in) : Math.max(in + 1, inset(r, i - 1));
            if (i == 0) {
                fill(g, x + in, y, x + w - in, y + 1, c);
                fill(g, x + in, y + h - 1, x + w - in, y + h, c);
            } else {
                fill(g, x + in, y + i, x + to, y + i + 1, c);
                fill(g, x + w - to, y + i, x + w - in, y + i + 1, c);
                fill(g, x + in, y + h - 1 - i, x + to, y + h - i, c);
                fill(g, x + w - to, y + h - 1 - i, x + w - in, y + h - i, c);
            }
        }
    }

    /** Lekki cień: 2 warstwy zamiast 5 (każda warstwa to kilkanaście wywołań fill). */
    public static void shadow(GuiGraphics g, int x, int y, int w, int h, int r) {
        rrect(g, x - 1, y, w + 2, h + 2, r + 1, 0x14000000);
        rrect(g, x - 2, y - 1, w + 4, h + 4, r + 2, 0x0A000000);
    }

    /** Panel HUD: miękki cień, tło z palety elementu, delikatne światło u góry i cienka ramka. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        int r = Style.radius();
        int mode = Style.panelMode();
        if (Style.shadow() && mode != 2) shadow(g, x, y, w, h, r);
        int a = (int) (255 * Style.opacity());
        int bg = Theme.bgRgb();
        int border = Style.animBorder() ? (0xFF000000 | Palette.rgb(16, Palette.phase())) : Theme.borderSoft(0x48);
        switch (mode) {
            case 1: rrect(g, x, y, w, h, r, 0xFF000000 | bg); break;
            case 2: rrect(g, x, y, w, h, r, ((a / 3) << 24) | bg); break;
            case 3:
                rrect(g, x - 1, y - 1, w + 2, h + 2, r + 1, Theme.accentSoft(0x22));
                rrect(g, x, y, w, h, r, (a << 24) | bg);
                break;
            default: rrect(g, x, y, w, h, r, (a << 24) | bg);
        }
        if (Style.sheen() && mode != 1) {
            gradient(g, x + r, y + 1, x + w - r, y + Math.max(3, h / 2), 0x12FFFFFF, 0x00FFFFFF);
            fill(g, x + r, y + 1, x + w - r, y + 2, 0x14FFFFFF);
        }
        if (Style.border() || mode >= 2) outline(g, x, y, w, h, r, mode == 3 ? 0xFF000000 | Theme.borderRgb() : border);
        if (Style.bar()) rrect(g, x + 3, y + 5, 2, Math.max(2, h - 10), 1, Theme.accent());
    }

    /** Nagłówek panelu z cienką linią oddzielającą. */
    public static void header(GuiGraphics g, Font f, String title, int x, int y, int w) {
        str(g, f, title, x + 10, y + 6, Theme.accent(), true);
        fill(g, x + 10, y + 17, x + w - 8, y + 18, Theme.accentSoft(0x30));
    }

    /** Prostokąt ze ściętymi narożnikami i pionowym gradientem (3 wywołania). */
    private static void pill(GuiGraphics g, int x, int y, int w, int h, int top, int bottom) {
        if (w <= 2 || h <= 2) { gradient(g, x, y, x + w, y + h, top, bottom); return; }
        gradient(g, x + 1, y, x + w - 1, y + h, top, bottom);
        gradient(g, x, y + 1, x + 1, y + h - 1, top, bottom);
        gradient(g, x + w - 1, y + 1, x + w, y + h - 1, top, bottom);
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color) {
        frac = Math.max(0f, Math.min(1f, frac));
        pill(g, x, y, w, h, Theme.ui(0xFF0E1611, 0.05f), Theme.ui(0xFF1A281F, 0.12f));
        int fw = Math.round(w * frac);
        if (fw <= 0) return;
        fw = Math.min(w, Math.max(fw, h));
        if (!Style.glow()) { pill(g, x, y, fw, h, color, color); return; }
        int a = color >>> 24, rgb = color & 0xFFFFFF;
        fill(g, x - 1, y - 1, x + fw + 1, y + h + 1, ((a * 40 / 255) << 24) | rgb);
        fill(g, x - 2, y, x + fw + 2, y + h, ((a * 20 / 255) << 24) | rgb);
        pill(g, x, y, fw, h, Theme.mix(color, (a << 24) | 0xFFFFFF, 0.35f), Theme.mix(color, a << 24, 0.3f));
    }

    /** Pozioma linia 1 px z gradientem o 3 punktach (gradient pionowy obrócony o 90 stopni). */
    public static void underline(GuiGraphics g, int x, int y, int w) {
        int mid = Theme.accent(), edge = Theme.accentSoft(0x10);
        int half = w / 2;
        g.pose().pushMatrix();
        g.pose().translate(x + w, y);
        g.pose().rotate((float) (Math.PI / 2));
        gradient(g, 0, 0, 1, w - half, edge, mid);
        gradient(g, 0, w - half, 1, w, mid, edge);
        g.pose().popMatrix();
    }

    public static void text(GuiGraphics g, Font f, String s, int x, int y, int color, boolean shadow) {
        str(g, f, s, x, y, color, shadow);
    }

    public static void scaledText(GuiGraphics g, Font f, String s, float x, float y, float scale, int color, boolean shadow) {
        g.pose().pushMatrix();
        g.pose().scale(scale, scale);
        str(g, f, s, Math.round(x / scale), Math.round(y / scale), color, shadow);
        g.pose().popMatrix();
    }

    public static void centered(GuiGraphics g, Font f, String s, int cx, int y, int color, boolean shadow) {
        str(g, f, s, cx - f.width(s) / 2, y, color, shadow);
    }
}
