package pl.sepaok.luckvisuals.knife;

/** Animacje noża (bez zależności od gry). Kąty w stopniach, przesunięcia w jednostkach widoku. */
public final class KnifeAnim {
    private KnifeAnim() {}

    public static final double DRAW = 1.05;

    /** Długość oglądania w sekundach, osobno dla każdego noża. */
    public static double inspectLength(int knife) {
        return switch (knife) {
            case KnifeGeo.BAYONET, KnifeGeo.FLIP -> 5.4;
            case KnifeGeo.STILETTO -> 4.6;
            default -> 4.8;
        };
    }

    public static final class Frame {
        public float x, y, z, rx, ry, rz;          // cała ręka z nożem
        public float spinX, spinY, spinZ;          // sam nóż wokół chwytu
        public float a1, a2;                       // części ruchome
        public float ab;                           // motylek: ostrze z wolną rączką wokół trzymanej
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

    /** Klatki kluczowe: czas, wartość, czas, wartość... z płynnym przejściem. */
    private static float kf(double t, double... k) {
        if (t <= k[0]) return (float) k[1];
        for (int i = 2; i < k.length; i += 2)
            if (t < k[i]) return (float) (k[i - 1] + (k[i + 1] - k[i - 1]) * smooth((t - k[i - 2]) / (k[i] - k[i - 2])));
        return (float) k[k.length - 1];
    }

    /** Łuk podrzutu: 0 poza przedziałem, 1 w połowie. */
    private static double arc(double t, double a, double b) { return t <= a || t >= b ? 0 : Math.sin(Math.PI * (t - a) / (b - a)); }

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
            drawing(f, knife, draw / DRAW);
        } else if (inspect >= 0 && inspect < inspectLength(knife)) {
            inspecting(f, knife, inspect);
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

    /** Wyciąganie; k = 0..1. Ręka wjeżdża z dołu, a każdy nóż otwiera się po swojemu. */
    private static void drawing(Frame f, int knife, double k) {
        double in = out(k / 0.35);
        f.y += (float) (-0.5 * (1 - in));
        f.x += (float) (0.12 * (1 - in));
        switch (knife) {
            case KnifeGeo.KARAMBIT -> { // ręka w górę, dwa obroty na palcu i opada do chwytu
                f.y += kf(k, 0.15, 0, 0.4, 0.16, 0.6, 0.12, 0.9, 0);
                f.x += kf(k, 0.15, 0, 0.45, -0.08, 0.9, 0);
                f.rx += kf(k, 0, 40, 0.3, -18, 0.65, -8, 0.9, 0);
                f.spinZ += (float) (-720 * (1 - out((k - 0.1) / 0.68)));
            }
            case KnifeGeo.BUTTERFLY -> { // złożony w dłoni, rączki zataczają dwa koła i domykają się
                f.y += kf(k, 0.15, 0, 0.45, 0.18, 0.7, 0.14, 0.95, 0);
                f.x += kf(k, 0.15, 0, 0.45, -0.1, 0.95, 0);
                f.rz += kf(k, 0.1, -25, 0.45, 20, 0.7, -10, 0.95, 0);
                f.ab = kf(k, 0.1, 180, 0.42, 0, 0.52, 0, 0.72, 180, 0.9, 0);
                f.a1 = kf(k, 0.24, -180, 0.55, 40, 0.68, -200, 0.86, 18, 0.97, 0);
            }
            case KnifeGeo.BAYONET -> { // wyrzut ostrzem w dół, obrót w palcach do pionu, potem do chwytu
                f.y += kf(k, 0.2, 0, 0.5, 0.17, 0.72, 0.15, 0.92, 0);
                f.x += kf(k, 0.2, 0, 0.5, -0.1, 0.92, 0);
                f.spinZ += kf(k, 0.12, -215, 0.3, -150, 0.62, -30, 0.74, -14, 0.92, 0);
                f.spinY += kf(k, 0.2, 0, 0.45, 160, 0.66, 360);
                f.lift += (float) (0.09 * arc(k, 0.22, 0.6));
            }
            case KnifeGeo.FLIP -> { // zamknięty leży w poziomie, ostrze wyskakuje i nóż siada w dłoni
                f.y += kf(k, 0.2, 0, 0.42, 0.13, 0.7, 0.08, 0.9, 0);
                f.x += kf(k, 0.2, 0, 0.42, -0.14, 0.9, 0);
                f.a1 = kf(k, 0.3, 180, 0.52, 0);
                f.spinZ += kf(k, 0.15, 68, 0.3, 55, 0.55, -18, 0.68, -8, 0.9, 0);
                f.spinX += kf(k, 0.1, 55, 0.45, 20, 0.6, 0);
            }
            default -> { // sztylet: rękojeść w pionie, ostrze strzela ze środka i opada w dół
                f.y += kf(k, 0.2, 0, 0.4, 0.18, 0.72, 0.16, 0.95, 0);
                f.x += kf(k, 0.2, 0, 0.4, -0.12, 0.95, 0);
                f.a1 = kf(k, 0.34, 180, 0.48, -8, 0.56, 0);
                f.spinZ += kf(k, 0.2, -5, 0.45, -62, 0.6, -55, 0.74, -30, 0.95, 0);
            }
        }
    }

    /** Oglądanie noża; t w sekundach. */
    private static void inspecting(Frame f, int knife, double t) {
        double end = inspectLength(knife);
        double hold = span(t, 0, 0.45) * (1 - span(t, end - 0.6, end));
        f.x += (float) (-0.2 * hold); f.y += (float) (0.14 * hold); f.z += (float) (-0.04 * hold);
        switch (knife) {
            case KnifeGeo.KARAMBIT -> { // obrót na palcu, długie pokazanie z kółkiem u góry, obrót z powrotem
                f.spinZ += (float) (360 * out((t - 0.1) / 0.85) + 360 * span(t, 3.6, 4.5));
                f.rz += kf(t, 0, 0, 0.9, 24, 3.5, 30, 4.4, 0);
                f.spinY += (float) (hold * 9 * Math.sin(t * 1.9));
                f.y += kf(t, 0, 0, 0.5, 0.1, 1.1, 0.04, 3.5, 0.06, 4.0, -0.05, 4.6, 0);
            }
            case KnifeGeo.BUTTERFLY -> { // otwarcie, wachlarz z rozłożonymi rączkami, podwójny obrót, zamknięcie
                f.ab = kf(t, 0.2, 0, 0.5, 180, 0.8, 0, 2.2, 0, 2.55, 180, 2.9, 360, 3.7, 360, 3.95, 180, 4.25, 0);
                f.a1 = kf(t, 0.3, 0, 0.62, -190, 1.0, -34, 2.15, -34, 2.45, -380, 2.85, -394, 3.6, -394, 3.9, -180, 4.3, -360);
                f.spinZ += kf(t, 0, 0, 0.9, -26, 2.2, -30, 2.7, 10, 3.0, -22, 3.7, -18, 4.5, 0);
                f.spinY += (float) (hold * 14 * Math.sin((t - 1.0) * 2.1));
                f.y += (float) (0.06 * arc(t, 0.3, 0.9) + 0.08 * arc(t, 2.3, 3.0));
            }
            case KnifeGeo.BAYONET, KnifeGeo.FLIP -> { // ostrze w pion, druga strona, powrót
                f.spinZ += kf(t, 0, 0, 0.55, -30, 4.5, -30, 5.2, 0);
                f.spinX += kf(t, 1.7, 0, 2.3, 180, 3.3, 180, 3.9, 360);
                f.ry += kf(t, 0, 0, 0.7, 14, 1.7, 8, 2.6, -16, 3.6, 12, 4.8, 0);
                f.spinY += (float) (hold * 16 * Math.sin((t - 0.6) * 1.7));
            }
            default -> { // sztylet: pokazanie, dwa podrzuty z obrotem i złapanie
                f.spinZ += kf(t, 0, 0, 0.5, -52, 1.0, -52, 1.2, 0)
                        + (t > 1.0 ? (float) (-360 * span(t, 1.05, 1.95) - 360 * span(t, 2.3, 3.2)) : 0)
                        + kf(t, 3.2, 0, 3.6, -52, 4.0, -52, 4.6, 0);
                f.lift += (float) (0.3 * arc(t, 1.05, 1.95) + 0.36 * arc(t, 2.3, 3.2));
                f.y += (float) (-0.06 * arc(t, 0.85, 1.15) - 0.06 * arc(t, 2.1, 2.4));
                f.ry += kf(t, 0, 0, 0.6, 12, 4.0, 10, 4.6, 0);
            }
        }
    }
}
