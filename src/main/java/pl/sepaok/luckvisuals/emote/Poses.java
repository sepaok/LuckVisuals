package pl.sepaok.luckvisuals.emote;

/**
 * Pozy emotek, bez zależności od gry. Każda część: {x, y, z, xRot, yRot, zRot} w układzie modelu gracza
 * (y w dół, przód w stronę -z). Kolejność: głowa, tułów, prawa ręka, lewa ręka, prawa noga, lewa noga.
 */
public final class Poses {
    private Poses() {}

    public static final int HEAD = 0, BODY = 1, RARM = 2, LARM = 3, RLEG = 4, LLEG = 5;
    private static final int X = 0, Y = 1, Z = 2, RX = 3, RY = 4, RZ = 5;

    private static double smooth(double v) { v = v < 0 ? 0 : v > 1 ? 1 : v; return v * v * (3 - 2 * v); }

    private static void rot(float[] p, double x, double y, double z) { p[RX] = (float) x; p[RY] = (float) y; p[RZ] = (float) z; }

    private static double mix(double a, double b, double k) { return a + (b - a) * k; }

    /** Czas w cyklu palenia [s]; ujemny, dopóki joint nie jest jeszcze przy ustach. */
    public static double puff(double t) { return t < 1.7 ? -1 : (t - 1.7) % 4.5; }

    /** 1 = ręka przy ustach, 0 = opuszczona do klatki. */
    public static double atMouth(double t) {
        double c = puff(t);
        if (c < 0) return smooth((t - 1.1) / 0.6);
        return 1 - smooth((c - 1.8) / 0.5) * (1 - smooth((c - 4.0) / 0.5));
    }

    public static void apply(int id, double t, float[][] p) {
        double in = smooth(t / 0.3);
        switch (id) {
            case Emotes.TAKE_L -> {
                double ph = t * 4.4, k = Math.sin((ph % 1.0) * Math.PI);
                boolean right = ((int) ph) % 2 == 0;
                rot(p[RARM], -2.55, -0.55, -0.25); // prawa dłoń z "L" przy czole
                rot(p[LARM], -0.35 - 0.5 * k, 0, right ? -0.9 * k - 0.15 : 0.35 * k - 0.15);
                rot(p[RLEG], right ? -0.45 * k : 0.12 * k, 0, right ? 0.85 * k : 0);
                rot(p[LLEG], right ? 0.12 * k : -0.45 * k, 0, right ? 0 : -0.85 * k);
                p[BODY][RY] = (float) ((right ? -1 : 1) * 0.18 * k);
                p[HEAD][RZ] = (float) ((right ? 1 : -1) * 0.14 * k);
            }
            case Emotes.T_POSE -> {
                p[RARM][RZ] = (float) (in * Math.PI / 2);
                p[LARM][RZ] = (float) (-in * Math.PI / 2);
            }
            case Emotes.CAR -> {
                double up = smooth((t - 1.0) / 0.35), b = Math.sin(t * Math.PI * 3.8);
                rot(p[RLEG], -1.42 * up, 0.22 * up, 0);
                rot(p[LLEG], -1.42 * up, -0.22 * up, 0);
                rot(p[LARM], 0.45 * up, 0, -0.3 * up);
                rot(p[RARM], (-1.9 + 0.12 * b) * up, -0.85 * up, 0);
                rot(p[HEAD], 0.1 * b * up, 0, -0.08 * up);
            }
            case Emotes.TWERK -> { // lekkie pochylenie i drobne ruchy bioder
                double wob = Math.sin(t * Math.PI * 2 * 3.0);
                double bend = (0.36 + 0.09 * wob) * in;
                double hipZ = 12 * Math.sin(bend), hipY = 12 * Math.cos(bend), legX = -Math.asin(hipZ / 12.0);
                float drop = (float) (24 - (hipY + 12 * Math.cos(legX) * Math.cos(0.14 * in)));
                p[BODY][RX] = (float) bend; p[BODY][Y] += drop;
                p[BODY][RY] = (float) (Math.sin(t * Math.PI * 3.0) * 0.04 * in);
                for (int i = RLEG; i <= LLEG; i++) {
                    p[i][Y] += (float) (hipY - 12) + drop; p[i][Z] += (float) hipZ;
                    rot(p[i], legX, 0, (i == RLEG ? 0.14 : -0.14) * in);
                }
                for (int i = RARM; i <= LARM; i++) {
                    p[i][Y] += drop; p[i][Z] += (float) (2 * Math.sin(bend)); p[i][RX] = (float) (-0.45 * in);
                }
                p[HEAD][Y] += drop; p[HEAD][RY] = (float) (0.35 * in);
            }
            case Emotes.FLOSS -> { // proste ręce na boki, raz przed, raz za sobą; biodra w przeciwną stronę
                double beat = t * 3.4;
                int n = (int) beat;
                double k = smooth((beat - n) / 0.55);
                double[] side = {-1, 1, -1, 1};
                double[] rz = {-0.45, -0.45, 0.55, -0.45}, lz = {0.55, -0.45, -0.45, -0.45}; // dodatnie = za plecami
                int now = n % 4, prev = (n + 3) % 4;
                double d = mix(side[prev], side[now], k);
                double rx = mix(rz[prev], rz[now], k), lx = mix(lz[prev], lz[now], k);
                rot(p[RARM], rx * in, 0, d * 0.78 * in);
                rot(p[LARM], lx * in, 0, d * 0.78 * in);
                p[RARM][Z] += (float) (rx * 3 * in);
                p[LARM][Z] += (float) (lx * 3 * in);
                double hip = d * 2.2 * in, a = Math.asin(hip / 12);
                p[BODY][RZ] = (float) -a;
                for (int i = RLEG; i <= LLEG; i++) { p[i][X] += (float) hip; p[i][RZ] = (float) a; }
                p[HEAD][RZ] = (float) (-d * 0.07 * in);
            }
            case Emotes.GRIDDY -> { // kroki na piętach z machaniem rękami, co chwilę "okulary" z dłoni
                double beat = t * 3.2, s = Math.sin(beat * Math.PI);
                double g = beat % 12.0, glasses = smooth((g - 8) / 0.6) * (1 - smooth((g - 11.3) / 0.6));
                double step = Math.max(0, s), other = Math.max(0, -s);
                rot(p[RLEG], -0.75 * step * in + 0.2 * other, 0, 0.08);
                rot(p[LLEG], -0.75 * other * in + 0.2 * step, 0, -0.08);
                rot(p[RARM], mix(1.0 * s, -2.05, glasses) * in, mix(0, -0.34, glasses) * in, mix(0.28, 0.1, glasses) * in);
                rot(p[LARM], mix(-1.0 * s, -2.05, glasses) * in, mix(0, 0.34, glasses) * in, mix(-0.28, -0.1, glasses) * in);
                p[BODY][RY] = (float) (0.16 * s * (1 - glasses) * in);
                p[HEAD][RX] = (float) ((0.12 * Math.abs(s) - 0.08 * glasses) * in);
                p[HEAD][RZ] = (float) (0.16 * Math.sin(beat * Math.PI / 2) * glasses);
            }
            case Emotes.SCUBA -> { // palce na nosie, druga ręka w górze, nurkowanie w dół i w górę z kręceniem biodrami
                double sink = (1 - Math.cos(t * 2.4)) / 2, wig = Math.sin(t * 11);
                double open = (0.1 + 0.6 * sink) * in;
                float drop = (float) (12 * (1 - Math.cos(open)));
                rot(p[RARM], -2.15 * in, -0.5 * in, 0);
                rot(p[LARM], 0, 0, (-2.55 + 0.28 * Math.sin(t * 7)) * in);
                for (int i = HEAD; i <= LARM; i++) p[i][Y] += drop;
                for (int i = RLEG; i <= LLEG; i++) {
                    p[i][Y] += drop;
                    rot(p[i], 0, 0, (i == RLEG ? open : -open));
                }
                p[BODY][RY] = (float) (0.22 * wig * in);
                p[HEAD][RZ] = (float) (0.16 * Math.sin(t * 5.5) * in);
                p[HEAD][RX] = (float) (-0.12 * sink * in);
            }
            case Emotes.JOINT -> { // sięga do kieszeni, wyjmuje, zaciąga się i wypuszcza dym
                if (t < 1.1) {
                    double reach = smooth(t / 0.45), dig = Math.sin(t * 16) * 0.05 * reach;
                    rot(p[RARM], 0.22 * reach + dig, 0, 0.1 * reach);
                    rot(p[HEAD], 0.32 * reach, -0.3 * reach, 0);
                } else {
                    double m = atMouth(t), from = smooth((t - 1.1) / 0.6);
                    double low = smooth((t - 1.7) / 0.1);
                    double rx = mix(mix(0.22, -2.15, from), mix(-0.85, -2.15, m), low);
                    double ry = mix(-0.5 * from, mix(-0.15, -0.5, m), low);
                    rot(p[RARM], rx, ry, 0.1 * (1 - from));
                    double c = puff(t), out = c < 0 ? 0 : smooth((c - 2.3) / 0.4) * (1 - smooth((c - 3.7) / 0.4));
                    rot(p[HEAD], mix(0.32 * (1 - from), -0.22, out), -0.3 * (1 - from), 0.05 * Math.sin(t * 1.3));
                }
                rot(p[LARM], 0.08, 0, -0.07);
                p[BODY][RY] = (float) (0.05 * Math.sin(t * 1.1));
                rot(p[RLEG], 0, 0, 0.07);
                rot(p[LLEG], 0, 0, -0.07);
            }
            case Emotes.ORANGE -> { // ręce krzyżują się przed sobą i lecą na boki, kolana do środka i na zewnątrz
                double beat = t * 3.0, s = Math.sin(beat * Math.PI), open = Math.abs(s);
                boolean cross = ((int) beat) % 4 >= 2; // dwa takty na boki, dwa takty klaśnięcia z przodu
                double rx = cross ? -0.95 - 0.35 * open : -0.15, ry = cross ? -0.6 + 0.9 * open : 0;
                double rz = cross ? 0.05 : 0.2 + 1.15 * open;
                rot(p[RARM], rx * in, ry * in, rz * in);
                rot(p[LARM], rx * in, -ry * in, -rz * in);
                double knee = (0.08 + 0.2 * Math.cos(beat * Math.PI * 2)) * in;
                rot(p[RLEG], 0, 0.3 * s * in, knee);
                rot(p[LLEG], 0, 0.3 * s * in, -knee);
                p[BODY][RY] = (float) (0.24 * s * in);
                p[BODY][RZ] = (float) (0.07 * Math.sin(beat * Math.PI / 2) * in);
                p[HEAD][RZ] = (float) (0.16 * Math.sin(beat * Math.PI / 2) * in);
                p[HEAD][RX] = (float) (0.1 * open * in);
            }
            default -> {}
        }
    }
}
