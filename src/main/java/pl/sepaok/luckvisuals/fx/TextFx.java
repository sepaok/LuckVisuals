package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.function.IntUnaryOperator;

/** Animacje znikania napisów: każda litera osobno, postęp p od 0 (cały napis) do 1 (nic). */
public final class TextFx {
    private TextFx() {}

    public static final String[] NAMES = {"Powolne zanikanie", "Spadające litery", "Rozsypanie", "Iskry", "Glitch", "Dekodowanie", "Wir", "Fala", "Koniczynki"};
    /** Pojawianie to te same animacje puszczone od tyłu. */
    public static String[] appearNames() {
        String[] out = new String[NAMES.length + 1];
        out[0] = "Brak";
        System.arraycopy(NAMES, 0, out, 1, NAMES.length);
        return out;
    }

    private static final String RANDOM = "#$%&*+=?@0123456789<>";

    /** Czas znikania w milisekundach. */
    public static long duration() { return (long) (Modules.TEXT_STYLE.n("time").value * 1000); }

    private static float rnd(int i, int k) {
        int h = (i * 374761393 + k * 668265263);
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0x7fffffff) / (float) Integer.MAX_VALUE;
    }

    private static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    private static void glyph(GuiGraphics g, Font f, String s, float x, float y, float scale, float rot, int rgb, float alpha, boolean shadow) {
        int a = (int) (clamp(alpha) * 255);
        if (a < 8 || scale < 0.05f) return;
        g.pose().pushMatrix();
        float w = f.width(s) / 2f;
        g.pose().translate(x + w, y + 4);
        if (rot != 0) g.pose().rotate(rot);
        if (scale != 1) g.pose().scale(scale, scale);
        g.pose().translate(-w, -4);
        g.drawString(f, s, 0, 0, (a << 24) | (rgb & 0xFFFFFF), shadow);
        g.pose().popMatrix();
    }

    /** rgb: kolor dla indeksu znaku. */
    public static void draw(GuiGraphics g, Font f, String text, int x, int y, IntUnaryOperator rgb, float alpha, boolean shadow, float p) {
        draw(g, f, text, x, y, rgb, alpha, shadow, p, Modules.TEXT_STYLE.m("anim").index);
    }

    public static void draw(GuiGraphics g, Font f, String text, int x, int y, IntUnaryOperator rgb, float alpha, boolean shadow, float p, int style) {
        p = clamp(p);
        int n = text.length();
        float total = f.width(text), t = (System.currentTimeMillis() % 100000L) / 1000f;
        float cx = x;
        for (int i = 0; i < n; ) {
            int len = Character.charCount(text.codePointAt(i));
            String s = text.substring(i, i + len);
            float w = f.width(s);
            int col = rgb.applyAsInt(i);
            float gx = cx, gy = y, scale = 1, rot = 0, a = alpha;
            cx += w;
            int seed = i + 31 * text.hashCode();
            i += len;
            if (p <= 0 || s.isBlank()) { if (!s.isBlank()) glyph(g, f, s, gx, gy, 1, 0, col, a, shadow); continue; }
            float order = (gx - x) / Math.max(1, total); // 0 = lewa strona napisu
            float own = clamp(p * 1.7f - rnd(seed, 1) * 0.7f); // własne opóźnienie litery
            switch (style) {
                case 1 -> { gy += own * own * 38; rot = (rnd(seed, 2) - 0.5f) * own * 3f; a *= 1 - own * own; }
                case 2 -> {
                    double ang = rnd(seed, 3) * Math.PI * 2;
                    float d = (1 - (1 - own) * (1 - own)) * (14 + 22 * rnd(seed, 4));
                    gx += (float) Math.cos(ang) * d; gy += (float) Math.sin(ang) * d;
                    rot = (rnd(seed, 2) - 0.5f) * own * 6f; a *= 1 - own;
                }
                case 3 -> {
                    scale = 1 - own * 0.8f; gy -= own * 4; a *= 1 - own;
                    for (int k = 0; k < 4 && own > 0.02f; k++) {
                        float sx = gx + w / 2 + (rnd(seed, 10 + k) - 0.5f) * 14 * own;
                        float sy = gy + 4 - own * (10 + 20 * rnd(seed, 20 + k));
                        int sa = (int) (clamp((1 - own) * 1.6f) * alpha * 255);
                        if (sa >= 8) g.fill((int) sx, (int) sy, (int) sx + 1, (int) sy + 1, (sa << 24) | (col & 0xFFFFFF));
                    }
                }
                case 4 -> {
                    int step = (int) (t * 18);
                    float shake = (rnd(seed, step) - 0.5f) * 10 * p;
                    boolean off = rnd(seed, step + 7) < p * p;
                    a *= off ? 0 : 1 - p * p;
                    glyph(g, f, s, gx + shake - 2 * p, gy, 1, 0, 0xFF2D55, a * 0.6f, false);
                    glyph(g, f, s, gx + shake + 2 * p, gy, 1, 0, 0x2DF0FF, a * 0.6f, false);
                    gx += shake;
                }
                case 5 -> {
                    float local = clamp(p * 1.8f - order * 0.8f);
                    if (local > 0.05f) s = String.valueOf(RANDOM.charAt((int) (rnd(seed, (int) (t * 16)) * (RANDOM.length() - 1))));
                    gy += local * local * 6;
                    a *= 1 - clamp((local - 0.45f) / 0.55f);
                    if (local > 0.05f) col = Fx3D.blend(col, 0x5CFF9A, local);
                }
                case 6 -> {
                    float mid = x + total / 2 - w / 2, e = own * own;
                    float ang = e * 7f, dx = (gx - mid) * (1 - e);
                    gx = mid + (float) Math.cos(ang) * dx;
                    gy += (float) Math.sin(ang) * dx * 0.45f;
                    rot = ang; scale = 1 - e * 0.9f; a *= 1 - e;
                }
                case 7 -> {
                    float local = clamp(p * 2f - order);
                    gy -= (float) Math.sin(local * Math.PI) * 9 + local * 5;
                    a *= 1 - local;
                }
                case 8 -> { // litery zamieniają się w koniczynki, które odlatują
                    float local = clamp(p * 1.8f - order * 0.8f);
                    if (local > 0.15f) {
                        s = "♣";
                        col = Fx3D.blend(col, 0x39E07A, clamp(local * 2));
                        float fly = local - 0.15f;
                        gx += (float) Math.sin(fly * 6 + rnd(seed, 5) * 6) * 6 * fly + (rnd(seed, 6) - 0.5f) * 18 * fly;
                        gy -= fly * fly * 34 + fly * 6;
                        rot = (rnd(seed, 7) - 0.5f) * fly * 10;
                        a *= 1 - clamp((local - 0.5f) * 2);
                    }
                }
                default -> a *= 1 - p * p * (3 - 2 * p);
            }
            glyph(g, f, s, gx, gy, scale, rot, col, a, shadow && style != 4);
        }
    }
}
