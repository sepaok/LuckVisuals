package pl.sepaok.luckvisuals;

import pl.sepaok.luckvisuals.setting.ModeSetting;

/** Wspólna lista kolorów wybieranych w opcjach modułów. */
public final class Palette {
    private Palette() {}
    public static final String[] NAMES = {"Accent", "Mint", "Lime", "White", "Gold", "Red", "Cyan", "Pink", "Sky", "Violet", "Orange", "Ice", "Crimson", "Sunset", "Ocean", "Aurora", "Rainbow"};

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
            case 8: return 0x3AA8FF;
            case 9: return 0xA66CFF;
            case 10: return 0xFF9A3A;
            case 11: return 0xBDEBFF;
            case 12: return 0xDC143C;
            case 13: return grad(0xFF9A3A, 0xFF4F9A, phase);
            case 14: return grad(0x2AE0FF, 0x3A5CFF, phase);
            case 15: return grad(0x39E07A, 0xA66CFF, phase);
            default: return hsv((float) (phase % 1.0), 0.65f, 1f);
        }
    }

    private static int grad(int a, int b, double phase) {
        double t = 0.5 + 0.5 * Math.sin(phase * Math.PI * 2);
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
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
