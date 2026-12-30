package pl.sepaok.luckvisuals.fx;

/** Czarna limuzyna SUV z chromowanym grillem. Układ: +z = przód auta, y = 0 to ziemia, x = 0 środek. */
public final class CarGeo {
    private CarGeo() {}

    private static final int PAINT = 0x14161B, CHROME = 0xC9D2DB, GLASS = 0x273544, DARK = 0x08090B, S = KillGeo.SOLID, G = KillGeo.GLOW;
    public static final double HOOD = 1.22, FRONT = 2.35;

    private static void box(KillGeo k, KillGeo.Xf f, double x0, double y0, double z0, double x1, double y1, double z1, int c) {
        k.box(S, f, x0, y0, z0, x1, y1, z1, c, 1);
    }

    /** bounce = wysokość podskoku nadwozia (koła zostają na ziemi). */
    public static void car(KillGeo k, double bounce, double pitch) {
        KillGeo.Xf ground = KillGeo.Xf.id();
        KillGeo.Xf f = ground.t(0, bounce, 0).rx(pitch);
        // dolna część i maska
        box(k, f, -1.12, 0.42, -2.3, 1.12, 1.08, 2.25, PAINT);
        box(k, f, -1.04, 1.08, 0.55, 1.04, HOOD, 2.18, PAINT);
        box(k, f, -0.035, HOOD, 0.6, 0.035, HOOD + 0.025, 2.16, CHROME);
        // kabina: szyby, słupki, dach
        double[][] side = {{0.62, 1.08}, {0.2, 2.02}, {-2.1, 2.02}, {-2.3, 1.08}};
        double w0 = 1.06, w1 = 0.94;
        for (int s = -1; s <= 1; s += 2)
            k.flat(S, f, KillGeo.argb(GLASS, 1), s * w0, side[0][1], side[0][0], s * w1, side[1][1], side[1][0], s * w1, side[2][1], side[2][0], s * w0, side[3][1], side[3][0]);
        k.flat(S, f, KillGeo.argb(0x33475C, 1), -w0, 1.08, 0.62, w0, 1.08, 0.62, w1, 2.02, 0.2, -w1, 2.02, 0.2);
        k.flat(S, f, KillGeo.argb(GLASS, 1), w0, 1.08, -2.3, -w0, 1.08, -2.3, -w1, 2.02, -2.1, w1, 2.02, -2.1);
        k.line(G, f, -0.55, 1.2, 0.57, -0.15, 1.9, 0.262, 0.09, 0x40FFFFFF);
        box(k, f, -0.96, 2.02, -2.12, 0.96, 2.14, 0.22, PAINT);
        for (int s = -1; s <= 1; s += 2) {
            k.line(S, f, s * w0, 1.08, 0.62, s * w1, 2.04, 0.2, 0.09, 0xFF000000 | PAINT);
            k.line(S, f, s * 1.01, 1.08, -0.65, s * 0.945, 2.04, -0.65, 0.1, 0xFF000000 | DARK);
            k.line(S, f, s * w0, 1.08, -2.3, s * w1, 2.04, -2.1, 0.16, 0xFF000000 | PAINT);
            k.line(S, f, s * 1.13, 1.09, 0.62, s * 1.13, 1.09, -2.3, 0.035, 0xFF000000 | CHROME);      // listwa pod szybami
            k.line(S, f, s * 0.8, 2.19, 0.0, s * 0.8, 2.19, -1.9, 0.055, 0xFF000000 | CHROME);          // relingi
            k.line(S, f, s * 1.135, 0.5, 1.2, s * 1.135, 0.5, -1.2, 0.05, 0xFF000000 | CHROME);
            box(k, f, s * 1.1 - 0.06, 0.34, -1.15, s * 1.1 + 0.06, 0.45, 1.15, DARK);                   // stopnie
            box(k, f, s * 1.3 - 0.17, 1.14, 0.42, s * 1.3 + 0.17, 1.34, 0.62, PAINT);                   // lusterka
            box(k, f, s * 1.14 - 0.015, 0.93, -0.3, s * 1.14 + 0.015, 0.98, -0.05, CHROME);             // klamki
            box(k, f, s * 1.14 - 0.015, 0.93, -1.5, s * 1.14 + 0.015, 0.98, -1.25, CHROME);
        }
        // przód: duży grill z pionowymi listwami
        box(k, f, -0.62, 0.66, 2.25, 0.62, 1.14, 2.29, DARK);
        for (int i = -7; i <= 7; i++) box(k, f, i * 0.078 - 0.016, 0.68, 2.28, i * 0.078 + 0.016, 1.12, 2.32, CHROME);
        box(k, f, -0.66, 1.12, 2.24, 0.66, 1.17, 2.33, CHROME);
        box(k, f, -0.66, 0.63, 2.24, 0.66, 0.68, 2.33, CHROME);
        box(k, f, -0.04, 1.2, 2.14, 0.04, 1.3, 2.18, CHROME);
        for (int s = -1; s <= 1; s += 2) {
            box(k, f, s * 0.89 - 0.2, 0.9, 2.24, s * 0.89 + 0.2, 1.08, 2.28, 0xF4FAFF);
            box(k, f, s * 0.89 - 0.2, 1.085, 2.24, s * 0.89 + 0.2, 1.11, 2.29, 0xFFB347);
            k.annulus(G, f.t(s * 0.89, 0.98, 2.3), 0, 0.42, 0, 0x90E8F4FF, 0x00E8F4FF, 24, 0, Math.PI * 2);
            box(k, f, s * 0.82 - 0.24, 0.45, 2.25, s * 0.82 + 0.24, 0.64, 2.28, 0x20242B);
            box(k, f, s * 0.95 - 0.17, 0.82, -2.33, s * 0.95 + 0.17, 1.06, -2.3, 0xD01820);             // tylne światła
        }
        box(k, f, -1.08, 0.36, 2.1, 1.08, 0.44, 2.36, CHROME);
        box(k, f, -0.5, 0.45, 2.25, 0.5, 0.56, 2.29, DARK);
        // koła z chromowanymi felgami
        for (int s = -1; s <= 1; s += 2)
            for (double z : new double[]{1.45, -1.5}) wheel(k, ground.t(s * 1.08, 0.5, z).ry(s * Math.PI / 2));
        k.annulus(G, ground.t(0, 0.02, 0).rx(-Math.PI / 2), 0, 1.9, 0, 0x70000000, 0x00000000, 32, 0, Math.PI * 2);
    }

    private static void wheel(KillGeo k, KillGeo.Xf f) { // oś koła = z lokalne
        int seg = 24;
        for (int i = 0; i < seg; i++) {
            double a = i * Math.PI * 2 / seg, b = (i + 1) * Math.PI * 2 / seg;
            k.flat(S, f, KillGeo.argb(KillGeo.shade(0x17181B, 0.8 + 0.4 * Math.sin(a)), 1), Math.cos(a) * 0.5, Math.sin(a) * 0.5, 0.18,
                    Math.cos(b) * 0.5, Math.sin(b) * 0.5, 0.18, Math.cos(b) * 0.5, Math.sin(b) * 0.5, -0.18, Math.cos(a) * 0.5, Math.sin(a) * 0.5, -0.18);
        }
        k.annulus(S, f, 0.33, 0.5, 0.181, 0xFF101114, 0xFF1C1D21, seg, 0, Math.PI * 2);
        k.annulus(S, f, 0, 0.33, 0.182, 0xFF2A2E34, 0xFF15171A, seg, 0, Math.PI * 2);
        k.annulus(S, f, 0.29, 0.34, 0.19, 0xFFC9D2DB, 0xFFF2F6FA, seg, 0, Math.PI * 2);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            k.line(S, f, 0, 0, 0.195, Math.cos(a) * 0.3, Math.sin(a) * 0.3, 0.195, 0.028, 0xFFD8E0E8);
        }
        k.annulus(S, f, 0, 0.08, 0.215, 0xFFF4F8FC, 0xFF9AA4AE, 16, 0, Math.PI * 2);
    }
}
