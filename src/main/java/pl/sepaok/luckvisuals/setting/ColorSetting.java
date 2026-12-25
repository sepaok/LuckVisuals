package pl.sepaok.luckvisuals.setting;

/** Dowolny kolor jako odcień / nasycenie / jasność (suwaki w menu). */
public class ColorSetting extends Setting {
    public final float[] hsv = new float[3];

    public ColorSetting(String id, String name, int rgb) {
        super(id, name);
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), d = max - Math.min(r, Math.min(g, b));
        float h = d == 0 ? 0 : max == r ? (g - b) / d : max == g ? (b - r) / d + 2 : (r - g) / d + 4;
        hsv[0] = ((h / 6f) + 1f) % 1f;
        hsv[1] = max == 0 ? 0 : d / max;
        hsv[2] = max;
    }

    public int rgb() { return pl.sepaok.luckvisuals.Palette.hsv(Math.min(0.999f, hsv[0]), hsv[1], hsv[2]); }
}
