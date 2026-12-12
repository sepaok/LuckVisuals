package pl.sepaok.luckvisuals;

import pl.sepaok.luckvisuals.setting.ModeSetting;

/** Wspólna lista kolorów wybieranych w opcjach modułów. */
public final class Palette {
    private Palette() {}
    public static final String[] NAMES = {"Accent", "Mint", "Lime", "White", "Gold", "Red", "Cyan", "Pink", "Rainbow"};

    public static double phase() { return (System.currentTimeMillis() % 4000L) / 4000.0; }

    public static int rgb(ModeSetting m) { return rgb(m.index, phase()); }

    public static int rgb(int i, double phase) {
        switch (i) {
            case 0: return Theme.accentRgb();
            case 1: return 0x5CF0C0;
            case 2: return 0xA6F03A;
            case 3: return 0xFFFFFF;
            case 4: return 0xFFD54A;
            case 5: return 0xFF5A4A;
            case 6: return 0x4AE0FF;
            case 7: return 0xFF6AD5;
            default: return hsv((float) (phase % 1.0), 0.65f, 1f);
        }
    }

    public static int hsv(float h, float s, float v) {
        float r = 0, g = 0, b = 0;
        int i = (int) (h * 6);
        float f = h * 6 - i, p = v * (1 - s), q = v * (1 - f * s), t = v * (1 - (1 - f) * s);
        switch (i % 6) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q;
        }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }
}
