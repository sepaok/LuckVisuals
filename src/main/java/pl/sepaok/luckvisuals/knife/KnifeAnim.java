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
                f.a2 = kf(k, 0.24, 180, 0.55, -40, 0.68, 200, 0.86, -18, 0.97, 0);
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

    /** Oglądanie noża; sekwencje inspirowane charakterystycznymi inspectami CS2. */
    private static void inspecting(Frame f, int knife, double t) {
        double end = inspectLength(knife);
        double settle = span(t, 0, 0.22) * (1 - span(t, end - 0.35, end));
        f.x += (float) (-0.16 * settle);
        f.y += (float) (0.10 * settle);
        f.z += (float) (-0.035 * settle);

        switch (knife) {
            case KnifeGeo.KARAMBIT -> {
                // Krótki flick na pierścieniu, pokazanie zakrzywionego ostrza i kontrolowany powrót.
                f.spinZ += (float) (kf(t, 0, 0, 0.22, -95, 0.62, 18, 1.05, 360, 1.42, 360, 2.15, 350, 2.72, 405, 3.35, 360, 4.12, 360, 4.62, 0));
                f.spinX += kf(t, 0, 0, 0.45, -12, 0.9, 8, 1.5, 0, 3.7, 0, 4.35, 10, 4.7, 0);
                f.spinY += (float) (settle * (7 * Math.sin(t * 2.2)));
                f.rz += kf(t, 0, 0, 0.65, 16, 1.25, 22, 2.9, 22, 3.65, -8, 4.35, 0);
                f.y += kf(t, 0, 0, 0.42, 0.08, 0.9, 0.02, 2.6, 0.03, 3.2, -0.035, 4.5, 0);
            }
            case KnifeGeo.BUTTERFLY -> {
                // Otworzenie dwóch rączek, obrót noża w dłoni, pełny flourish i złożenie.
                f.ab = kf(t, 0, 0, 0.18, 55, 0.42, 180, 0.72, 360, 1.05, 360, 1.42, 180, 1.72, 0,
                        2.45, 0, 2.72, 180, 3.02, 360, 3.55, 360, 3.82, 180, 4.18, 0, 4.55, 0);
                f.a1 = kf(t, 0, 0, 0.22, -70, 0.55, -185, 0.92, -360, 1.25, -360, 1.62, -180, 1.92, 0,
                        2.48, 0, 2.82, -180, 3.15, -360, 3.62, -360, 3.96, -180, 4.28, 0, 4.55, 0);
                f.a2 = kf(t, 0, 0, 0.25, 65, 0.58, 185, 0.95, 360, 1.28, 360, 1.65, 180, 1.95, 0,
                        2.5, 0, 2.85, 180, 3.18, 360, 3.65, 360, 4.0, 180, 4.3, 0, 4.55, 0);
                f.spinZ += kf(t, 0, 0, 0.55, -24, 1.15, -38, 1.85, -18, 2.35, 8, 2.9, -18, 3.65, -24, 4.45, 0);
                f.spinY += (float) (settle * 11 * Math.sin((t - 0.8) * 2.0));
                f.rx += kf(t, 0, 0, 0.65, -5, 1.25, 4, 2.4, 0, 3.3, -4, 4.4, 0);
                f.y += (float) (0.045 * arc(t, 0.25, 0.85) + 0.065 * arc(t, 2.45, 3.15));
            }
            case KnifeGeo.BAYONET -> {
                // Stabilny chwyt: pokazanie obu płaszczyzn bagnetu i powrót do pozycji bazowej.
                f.spinZ += kf(t, 0, 0, 0.45, -18, 1.05, -32, 3.85, -32, 4.55, 0);
                f.spinX += kf(t, 0, 0, 0.55, 8, 1.35, 4, 1.95, 180, 2.75, 180, 3.25, 360, 4.2, 360, 4.8, 0);
                f.spinY += kf(t, 0, 0, 0.7, 12, 1.55, 8, 2.5, -12, 3.6, 8, 4.8, 0);
                f.ry += kf(t, 0, 0, 0.65, 10, 1.5, 14, 2.45, -14, 3.45, 10, 4.8, 0);
                f.y += (float) (0.025 * arc(t, 0.4, 1.0));
            }
            case KnifeGeo.FLIP -> {
                // Wysunięcie ostrza, ekspozycja profilu i złożenie mechanizmu.
                f.a1 = kf(t, 0, 0, 0.35, 15, 0.72, 180, 1.05, 180, 1.38, 0, 2.4, 0, 2.75, 180, 3.15, 180, 3.5, 0);
                f.spinZ += kf(t, 0, 0, 0.45, -22, 1.1, -48, 2.7, -48, 3.35, -8, 4.15, 0);
                f.spinX += kf(t, 0, 0, 0.8, 12, 1.6, 0, 2.55, -8, 3.45, 8, 4.8, 0);
                f.ry += kf(t, 0, 0, 0.65, 12, 1.45, 18, 2.5, -18, 3.5, 10, 4.8, 0);
            }
            default -> {
                // Stiletto: odsłonięcie wąskiego ostrza, dwa lekkie podrzuty i chwyt.
                f.a1 = kf(t, 0, 0, 0.32, 35, 0.62, 180, 0.95, 180, 1.18, 0,
                        2.0, 0, 2.25, 180, 2.58, 180, 2.85, 0);
                f.spinZ += kf(t, 0, 0, 0.42, -38, 0.85, -52, 1.12, 0, 1.45, -360, 1.85, -360, 2.08, 0,
                        2.38, -360, 2.78, -360, 3.02, 0, 3.55, -35, 4.05, -35, 4.55, 0);
                f.lift += (float) (0.22 * arc(t, 1.42, 1.95) + 0.25 * arc(t, 2.35, 2.9));
                f.y += (float) (-0.045 * arc(t, 1.35, 1.75) - 0.05 * arc(t, 2.25, 2.65));
                f.ry += kf(t, 0, 0, 0.55, 10, 1.2, 8, 3.8, 8, 4.55, 0);
            }
        }
    }
}
