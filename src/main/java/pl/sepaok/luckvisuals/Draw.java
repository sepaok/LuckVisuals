package pl.sepaok.luckvisuals;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.sepaok.luckvisuals.gfx.Quads;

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

    public static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int c) {
        if (w <= 0 || h <= 0) return;
        c = faded(c);
        if ((c >>> 24) == 0) return;
        if (r <= 0) { g.fill(x, y, x + w, y + h, c); return; }
        Quads q = new Quads();
        q.round(x, y, w, h, r, c, c);
        q.submit(g);
    }

    /** Cienki (1 px) zaokrąglony obrys. */
    public static void outline(GuiGraphics g, int x, int y, int w, int h, int r, int c) {
        Quads q = new Quads();
        q.outline(x, y, w, h, r, faded(c), faded(c));
        q.submit(g);
    }

    /** Miękki cień pod panelem. */
    public static void shadow(GuiGraphics g, int x, int y, int w, int h, int r) {
        Quads q = new Quads();
        q.soft(x - 5, y - 3, w + 10, h + 10, r + 7, faded(0x70000000));
        q.submit(g);
    }

    private static int alpha(int c, float k) { return ((int) Math.min(255, (c >>> 24) * k) << 24) | (c & 0xFFFFFF); }

    /** Panel HUD w jednym elemencie: cień, gradientowe tło, połysk, ramka i pasek akcentu. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        int r = Style.radius();
        int mode = Style.panelMode();
        Quads q = new Quads();
        if (Style.shadow() && mode != 2) q.soft(x - 5, y - 3, w + 10, h + 10, r + 7, faded(0x70000000));
        int a = (int) (255 * Style.opacity());
        int bg = Theme.bgRgb();
        if (mode == 1) a = 255;
        if (mode == 2) a /= 3;
        int top = Theme.mix(0xFF000000 | bg, 0xFF000000 | Theme.accentRgb(), Style.glow() ? 0.13f : 0.04f);
        int bottom = 0xFF000000 | bg;
        if (mode == 3) q.soft(x - 6, y - 6, w + 12, h + 12, r + 9, faded(Theme.accentSoft(0x60)));
        q.round(x, y, w, h, r, faded((a << 24) | (top & 0xFFFFFF)), faded((a << 24) | (bottom & 0xFFFFFF)));
        if (Style.sheen() && mode != 1) {
            q.fill(x + r, y + 1, x + w - r, y + Math.max(3, h / 2), faded(0x16FFFFFF), faded(0x00FFFFFF));
            q.fill(x + r, y + 1, x + w - r, y + 2, faded(0x1EFFFFFF), faded(0x1EFFFFFF));
        }
        if (Style.border() || mode >= 2) {
            int border = Style.animBorder() ? (0xFF000000 | Palette.rgb(16, Palette.phase()))
                    : mode == 3 ? 0xFF000000 | Theme.borderRgb() : Theme.borderSoft(0x80);
            q.outline(x, y, w, h, r, faded(border), faded(alpha(border, 0.25f)));
        }
        if (Style.bar()) {
            if (Style.glow()) q.soft(x + 0.5f, y + 2, 7, Math.max(6, h - 4), 3.5f, faded(Theme.accentSoft(0x55)));
            q.round(x + 3, y + 5, 2, Math.max(2, h - 10), 1, faded(Theme.accent()), faded(Theme.accentDim()));
        }
        q.submit(g);
    }

    /** Nagłówek panelu z cienką linią oddzielającą. */
    public static void header(GuiGraphics g, Font f, String title, int x, int y, int w) {
        str(g, f, title, x + 10, y + 6, Theme.accent(), true);
        fill(g, x + 10, y + 17, x + w - 8, y + 18, Theme.accentSoft(0x30));
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color) {
        frac = Math.max(0f, Math.min(1f, frac));
        Quads q = new Quads();
        q.round(x, y, w, h, h / 2f, faded(Theme.ui(0xFF0E1611, 0.05f)), faded(Theme.ui(0xFF1A281F, 0.12f)));
        float fw = w * frac;
        if (fw > 0.5f) {
            fw = Math.min(w, Math.max(fw, h));
            if (Style.glow()) {
                int a = color >>> 24, rgb = color & 0xFFFFFF;
                q.soft(x - 3, y - 3, fw + 6, h + 6, h / 2f + 3, faded(((a * 110 / 255) << 24) | rgb));
                q.round(x, y, fw, h, h / 2f, faded(Theme.mix(color, (a << 24) | 0xFFFFFF, 0.35f)), faded(Theme.mix(color, a << 24, 0.3f)));
            } else q.round(x, y, fw, h, h / 2f, faded(color), faded(color));
        }
        q.submit(g);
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
