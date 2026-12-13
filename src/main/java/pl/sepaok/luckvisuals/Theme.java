package pl.sepaok.luckvisuals;

import pl.sepaok.luckvisuals.module.Modules;

/** Paleta zielono-czarna; akcent zmienia się w ustawieniach Click GUI. */
public final class Theme {
    private Theme() {}

    private static final int[] ACCENTS = {0x39E07A, 0x9BE03A, 0x5CF0C0, 0x2FBF5F, 0x2ED3B7, 0x3AA8FF, 0xA66CFF, 0xFFB23A, 0xFF5C8A};

    public static int accentRgb() { return ACCENTS[Modules.CLICK_GUI.m("accent").index % ACCENTS.length]; }
    public static int accent() { return 0xFF000000 | accentRgb(); }
    public static int accentDim() { return mix(accent(), 0xFF050807, 0.55f); }
    public static int accentSoft(int alpha) { return (alpha << 24) | accentRgb(); }

    public static final int TEXT     = 0xFFE6F8EC;
    public static final int TEXT_DIM = 0xFF86A894;
    public static final int BG       = 0xFF070C09;
    public static final int PANEL    = 0xF0090F0B;
    public static final int ROW      = 0xFF101A14;
    public static final int ROW_HOVER= 0xFF18291F;
    public static final int SUB      = 0xFF0B130E;
    public static final int RED      = 0xFFE0463A;
    public static final int YELLOW   = 0xFFE0B63A;

    public static int a(int rgb, int alpha) { return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF); }

    public static int mix(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (((c1 >>> 24) & 255) * (1 - t) + ((c2 >>> 24) & 255) * t);
        int r = (int) (((c1 >> 16) & 255) * (1 - t) + ((c2 >> 16) & 255) * t);
        int g = (int) (((c1 >> 8) & 255) * (1 - t) + ((c2 >> 8) & 255) * t);
        int b = (int) ((c1 & 255) * (1 - t) + (c2 & 255) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
