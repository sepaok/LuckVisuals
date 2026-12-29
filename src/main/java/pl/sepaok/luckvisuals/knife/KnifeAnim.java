package pl.sepaok.luckvisuals.knife;

/** Animacje noża (bez zależności od gry). Kąty w stopniach, przesunięcia w jednostkach widoku. */
public final class KnifeAnim {
    private KnifeAnim() {}

    public static final double DRAW = 1.05, INSPECT = 3.6;

    public static final class Frame {
        public float x, y, z, rx, ry, rz;          // cała ręka z nożem
        public float spinX, spinY, spinZ;          // sam nóż wokół chwytu
        public float a1, a2;                       // części ruchome
        public float lift;                         // podrzut noża
    }

    /** Ustawienie noża w widoku: {obrót w płaszczyźnie, odchylenie, pochylenie}. */
    public static float[] base(int knife) {
        return switch (knife) {
            case KnifeGeo.KARAMBIT -> new float[]{222, -28, 8};
            case KnifeGeo.BUTTERFLY -> new float[]{82, -30, 6};
            default -> new float[]{112, -32, 10};
        };
    }

    /** Punkt rękojeści trzymany w dłoni. */
    public static float[] grip(int knife) {
        return switch (knife) {
            case KnifeGeo.KARAMBIT -> new float[]{0.4f, 0};
            case KnifeGeo.BUTTERFLY -> new float[]{-4.6f, -0.4f};
            default -> new float[]{-3.0f, 0};
        };
    }

    private static double clamp(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    private static double smooth(double v) { v = clamp(v); return v * v * (3 - 2 * v); }
    private static double span(double t, double a, double b) { return smooth((t - a) / (b - a)); }
    private static double out(double v) { v = clamp(v); return 1 - Math.pow(1 - v, 3); }

    /**
     * @param draw    sekundy od wyciągnięcia noża
     * @param inspect sekundy od rozpoczęcia oglądania albo ujemne
     * @param swing   postęp ciosu 0..1
     * @param stab    ten cios to pchnięcie
     */
    public static Frame frame(int knife, double time, double draw, double inspect, double swing, boolean stab) {
        Frame f = new Frame();
        f.y = (float) (Math.sin(time * 1.8) * 0.006); // lekki oddech
        f.rz = (float) (Math.sin(time * 1.1) * 0.8);

        if (draw < DRAW) {
            double k = draw / DRAW, in = out(k / 0.45);
            f.y += (float) (-0.45 * (1 - in));
            f.rx += (float) (35 * (1 - in));
            switch (knife) {
                case KnifeGeo.KARAMBIT -> f.spinZ += (float) (720 * (1 - out(k)));
                case KnifeGeo.BUTTERFLY -> {
                    // rączki zaczynają złożone na ostrzu i otwierają się jedna po drugiej, nóż robi obrót
                    f.a1 = (float) (-180 * (1 - smooth((k - 0.1) / 0.4)) + 25 * Math.sin(Math.PI * clamp((k - 0.5) / 0.3)));
                    f.a2 = (float) (180 * (1 - smooth((k - 0.42) / 0.45)));
                    f.spinZ += (float) (360 * (1 - out(k / 0.85)));
                }
                case KnifeGeo.FLIP -> {
                    f.a1 = (float) (180 * (1 - span(k, 0.45, 0.8)));
                    f.spinY += (float) (360 * (1 - out(k)));
                }
                default -> {
                    f.spinZ += (float) (-360 * (1 - out(k / 0.8)));
                    f.lift += (float) (Math.sin(Math.PI * clamp(k / 0.8)) * 0.12);
                }
            }
        } else if (inspect >= 0 && inspect < INSPECT) {
            double t = inspect, hold = span(t, 0, 0.45) * (1 - span(t, INSPECT - 0.5, INSPECT));
            f.x += (float) (-0.2 * hold); f.y += (float) (0.1 * hold); f.z += (float) (-0.04 * hold);
            f.rz += (float) (18 * hold);
            f.spinX += (float) (180 * span(t, 0.7, 1.3) + 180 * span(t, 2.0, 2.6));   // druga strona ostrza i powrót
            f.spinY += (float) (35 * hold * Math.sin((t - 0.3) * 2.2));
            switch (knife) {
                case KnifeGeo.KARAMBIT -> f.spinZ += (float) (360 * span(t, 2.55, 3.35));
                case KnifeGeo.BUTTERFLY -> {
                    double w = span(t, 2.4, 2.75) * (1 - span(t, 3.0, 3.35));
                    f.a2 = (float) (180 * w);
                    f.a1 = (float) (-60 * Math.sin(Math.PI * clamp((t - 2.5) / 0.8)));
                    f.spinZ += (float) (360 * span(t, 2.6, 3.4));
                }
                case KnifeGeo.FLIP -> f.a1 = (float) (180 * span(t, 2.4, 2.7) * (1 - span(t, 2.9, 3.2)));
                default -> f.lift += (float) (Math.sin(Math.PI * clamp((t - 2.5) / 0.8)) * 0.18);
            }
            if (knife == KnifeGeo.BAYONET || knife == KnifeGeo.STILETTO) f.spinZ += (float) (360 * span(t, 2.5, 3.3));
        }
        if (swing > 0 && swing < 1) {
            double a = Math.sin(swing * Math.PI), r = Math.sin(Math.sqrt(swing) * Math.PI);
            if (stab) { // pchnięcie
                f.z += (float) (-0.45 * r); f.x += (float) (-0.22 * r); f.y += (float) (0.1 * a);
                f.rx += (float) (-28 * r); f.ry += (float) (14 * r);
            } else {    // cięcie z prawej do lewej
                f.x += (float) (-0.5 * r); f.y += (float) (0.12 * Math.sin(Math.sqrt(swing) * Math.PI * 2)); f.z += (float) (-0.12 * a);
                f.ry += (float) (55 * r); f.rz += (float) (38 * a); f.rx += (float) (-22 * a);
            }
        }
        return f;
    }
}
