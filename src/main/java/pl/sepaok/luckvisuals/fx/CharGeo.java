package pl.sepaok.luckvisuals.fx;

/**
 * Autorskie postacie Luck Visuals: Bulwa i Kitsu (bez zależności od gry).
 * Układ: y = 0 to ziemia, +z = przód, jednostka = blok.
 */
public final class CharGeo {
    private CharGeo() {}

    public static final String[] NAMES = {"Bulwa", "Kitsu"};

    /** walk = faza kroku, amp = siła chodu (0..1), idle = sekundy bezruchu, t = czas, crouch = 0..1. */
    public record Pose(double walk, double amp, double idle, double t, double crouch) {}

    private static final int S = KillGeo.SOLID, G = KillGeo.GLOW;

    public static void build(KillGeo k, int who, Pose p) {
        if (who == 0) bulwa(k, p); else kitsu(k, p);
    }

    // ───────── kształty ─────────
    private static int lit(int rgb, double nx, double ny, double nz) {
        double l = Math.sqrt(nx * nx + ny * ny + nz * nz);
        double d = l < 1e-6 ? 0 : (nx * 0.35 + ny * 0.72 + nz * 0.6) / l;
        return 0xFF000000 | KillGeo.shade(rgb, 0.74 + 0.34 * Math.max(-0.4, d));
    }

    private interface Keep { boolean test(double x, double y, double z); }

    private static void ball(KillGeo k, KillGeo.Xf f, double cx, double cy, double cz, double rx, double ry, double rz, int rgb) {
        ball(k, f, cx, cy, cz, rx, ry, rz, rgb, null);
    }

    /** Elipsoida; keep pozwala wyciąć fragment (np. twarz z czapy włosów). */
    private static void ball(KillGeo k, KillGeo.Xf f, double cx, double cy, double cz, double rx, double ry, double rz, int rgb, Keep keep) {
        int seg = Math.max(rx, ry) > 0.15 ? 26 : 12, st = seg / 2 + 2;
        double[] p = new double[12];
        int[] c = new int[4];
        for (int j = 0; j < st; j++)
            for (int i = 0; i < seg; i++) {
                double mx = 0, my = 0, mz = 0;
                for (int q = 0; q < 4; q++) {
                    double a = (i + (q == 1 || q == 2 ? 1 : 0)) * Math.PI * 2 / seg;
                    double b = -Math.PI / 2 + (j + (q >= 2 ? 1 : 0)) * Math.PI / st;
                    double ux = Math.cos(b) * Math.sin(a), uy = Math.sin(b), uz = Math.cos(b) * Math.cos(a);
                    p[q * 3] = cx + ux * rx; p[q * 3 + 1] = cy + uy * ry; p[q * 3 + 2] = cz + uz * rz;
                    c[q] = lit(rgb, ux / rx, uy / ry, uz / rz);
                    mx += ux / 4; my += uy / 4; mz += uz / 4;
                }
                if (keep == null || keep.test(mx, my, mz)) k.quad(S, f, p, c[0], c[1], c[2], c[3]);
            }
    }

    /** Zwężany walec od punktu a (promień ra) do b (promień rb). */
    private static void tube(KillGeo k, KillGeo.Xf f, double ax, double ay, double az, double ra, double bx, double by, double bz, double rb, int rgb) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1e-5) return;
        dx /= l; dy /= l; dz /= l;
        double ux = Math.abs(dy) < 0.9 ? -dz : 1, uy = 0, uz = Math.abs(dy) < 0.9 ? dx : 0;
        if (Math.abs(dy) >= 0.9) { ux = 1 - dx * dx; uy = -dx * dy; uz = -dx * dz; }
        double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul; uy /= ul; uz /= ul;
        double vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
        int seg = 18;
        for (int i = 0; i < seg; i++) {
            double a = i * Math.PI * 2 / seg, b = (i + 1) * Math.PI * 2 / seg;
            double n1x = ux * Math.cos(a) + vx * Math.sin(a), n1y = uy * Math.cos(a) + vy * Math.sin(a), n1z = uz * Math.cos(a) + vz * Math.sin(a);
            double n2x = ux * Math.cos(b) + vx * Math.sin(b), n2y = uy * Math.cos(b) + vy * Math.sin(b), n2z = uz * Math.cos(b) + vz * Math.sin(b);
            int c1 = lit(rgb, n1x, n1y, n1z), c2 = lit(rgb, n2x, n2y, n2z);
            k.quad(S, f, new double[]{ax + n1x * ra, ay + n1y * ra, az + n1z * ra, ax + n2x * ra, ay + n2y * ra, az + n2z * ra,
                    bx + n2x * rb, by + n2y * rb, bz + n2z * rb, bx + n1x * rb, by + n1y * rb, bz + n1z * rb}, c1, c2, c2, c1);
        }
    }

    /** Płaski liść / kosmyk: nasada (szerokość w), czubek. */
    private static void blade(KillGeo k, KillGeo.Xf f, double x, double y, double z, double tx, double ty, double tz, double w, int rgb) {
        double mx = x + (tx - x) * 0.4, my = y + (ty - y) * 0.4, mz = z + (tz - z) * 0.4;
        double dx = tx - x, dy = ty - y, l = Math.max(1e-4, Math.hypot(dx, dy));
        double sx = -dy / l * w / 2, sy = dx / l * w / 2;
        if (Math.hypot(dx, dy) < 1e-3) { sx = w / 2; sy = 0; }
        k.quad(S, f, new double[]{x, y, z, mx + sx, my + sy, mz, tx, ty, tz, mx - sx, my - sy, mz},
                lit(rgb, 0, 0, 1), lit(rgb, 0.3, 0.3, 1), lit(rgb, 0, 1, 0.5), lit(rgb, -0.3, -0.2, 1));
    }

    // ───────── Bulwa ─────────
    private static void bulwa(KillGeo k, Pose p) {
        int skin = 0x8FB63C, belly = 0xE4EDA8, leaf = 0x2E9E55, dark = 0x1B2410;
        double step = Math.sin(p.walk) * p.amp, hop = Math.abs(Math.cos(p.walk)) * p.amp * 0.05;
        double jig = Math.sin(p.walk * 2 - 0.9) * p.amp * 0.035 + Math.sin(p.t * 1.8) * 0.008; // brzuch się trzęsie
        boolean eat = p.idle > 3;
        double chew = eat ? Math.max(0, Math.sin(p.t * 3.2)) : 0;
        KillGeo.Xf root = KillGeo.Xf.id();
        for (int s = -1; s <= 1; s += 2) // stopy
            ball(k, root, s * 0.3, 0.1 + Math.max(0, s * step) * 0.14, 0.08 + s * step * 0.16, 0.19, 0.11, 0.27, 0x5E7F26);
        KillGeo.Xf f = root.t(0, hop - p.crouch * 0.12, 0).rz(step * 0.09);
        ball(k, f, 0, 0.74, 0, 0.70 + jig, 0.63 - jig, 0.60 + jig, skin);
        ball(k, f, 0, 1.30, 0.0, 0.45, 0.42, 0.41, skin);
        ball(k, f, 0, 0.66 + jig, 0.33, 0.47 + jig, 0.43 - jig, 0.33 + jig * 1.6, belly);
        ball(k, f, 0.02, 0.56 + jig, 0.66 + jig * 1.6, 0.028, 0.045, 0.02, 0x9AA860); // pępek
        // łodyga i liście
        tube(k, f, 0, 1.66, 0, 0.07, 0.03, 1.86, -0.02, 0.035, 0x6E8F2C);
        double sway = Math.sin(p.t * 2.2) * 0.05;
        blade(k, f, 0.03, 1.84, -0.02, 0.46 + sway, 2.02, 0.02, 0.2, leaf);
        blade(k, f, 0.03, 1.84, -0.02, -0.40 + sway, 2.08, -0.04, 0.2, 0x37B864);
        blade(k, f, 0.03, 1.84, -0.02, 0.05 + sway, 2.20, -0.1, 0.15, 0x55CF7A);
        // twarz: senne oczy, rumieńce, szeroki uśmiech
        for (int s = -1; s <= 1; s += 2) {
            ball(k, f, s * 0.165, 1.385, 0.355, 0.105, 0.115, 0.06, 0xF8FBF0);
            ball(k, f, s * 0.155, 1.36, 0.41, 0.048, 0.056, 0.022, dark);
            ball(k, f, s * 0.14, 1.385, 0.432, 0.015, 0.015, 0.008, 0xFFFFFF);
            ball(k, f, s * 0.165, 1.44, 0.375, 0.118, 0.07, 0.065, 0x769A2E); // powieka
            ball(k, f, s * 0.29, 1.24, 0.325, 0.07, 0.045, 0.035, 0xE9A24C);
            tube(k, f, s * 0.07, 1.54, 0.385, 0.013, s * 0.25, 1.525, 0.35, 0.013, dark);
        }
        if (eat) ball(k, f, 0, 1.17, 0.47, 0.085, 0.035 + chew * 0.06, 0.03, 0x3A1E14);
        else {
            tube(k, f, -0.16, 1.20, 0.445, 0.017, -0.07, 1.16, 0.475, 0.017, dark);
            tube(k, f, -0.07, 1.16, 0.475, 0.017, 0.07, 1.16, 0.475, 0.017, dark);
            tube(k, f, 0.07, 1.16, 0.475, 0.017, 0.16, 1.20, 0.445, 0.017, dark);
        }
        // ręce
        if (eat) {
            double m = 0.5 + 0.5 * Math.sin(p.t * 3.2 + 1.6); // ręka: paczka ↔ usta
            tube(k, f, 0.55, 1.0, 0.1, 0.14, 0.66 - m * 0.3, 0.75 + m * 0.25, 0.5 + m * 0.05, 0.1, skin);
            double hx = 0.46 - m * 0.38, hy = 0.82 + m * 0.34, hz = 0.72 - m * 0.2;
            tube(k, f, 0.66 - m * 0.3, 0.75 + m * 0.25, 0.5 + m * 0.05, 0.1, hx, hy, hz, 0.085, skin);
            ball(k, f, hx, hy, hz, 0.1, 0.09, 0.09, skin);
            blade(k, f, hx - 0.03, hy + 0.04, hz + 0.08, hx - 0.14, hy + 0.14, hz + 0.09, 0.09, 0xFFC94A);
            tube(k, f, -0.55, 1.0, 0.1, 0.14, -0.42, 0.78, 0.62, 0.095, skin);
            ball(k, f, -0.40, 0.78, 0.66, 0.1, 0.095, 0.09, skin);
            KillGeo.Xf bag = f.t(-0.22, 0.82, 0.76).rz(-0.16); // paczka chipsów z koniczynką
            k.box(S, bag, -0.17, -0.2, -0.07, 0.17, 0.2, 0.07, 0x14241A, 1);
            k.box(S, bag, -0.18, 0.2, -0.04, 0.18, 0.25, 0.04, 0x2FBF5F, 1);
            k.box(S, bag, -0.18, -0.25, -0.04, 0.18, -0.2, 0.04, 0x2FBF5F, 1);
            for (double[] o : new double[][]{{0, 0.045}, {0, -0.045}, {0.045, 0}, {-0.045, 0}})
                k.annulus(G, bag.t(o[0], o[1], 0.075), 0, 0.042, 0, 0xFF5CF08A, 0xFF5CF08A, 14, 0, Math.PI * 2);
            blade(k, bag, 0.0, 0.2, 0.0, 0.07, 0.36, 0.01, 0.1, 0xFFC94A);
        } else {
            for (int s = -1; s <= 1; s += 2) {
                double sw = -s * step * 0.25;
                tube(k, f, s * 0.54, 1.02, 0.04, 0.14, s * 0.80, 0.70, 0.06 + sw, 0.095, skin);
                ball(k, f, s * 0.81, 0.67, 0.065 + sw, 0.11, 0.11, 0.1, skin);
            }
        }
    }

    // ───────── Kitsu ─────────
    private static void kitsu(KillGeo k, Pose p) {
        int skin = 0xFFDCC2, hair = 0x35C9A5, hairDark = 0x1F8F7C, cloth = 0x1D2423, green = 0x39E07A, sock = 0x151918;
        double step = Math.sin(p.walk) * p.amp, bob = Math.abs(Math.cos(p.walk)) * p.amp * 0.035 + Math.sin(p.t * 2) * 0.006;
        KillGeo.Xf root = KillGeo.Xf.id();
        for (int s = -1; s <= 1; s += 2) { // nogi i buty
            double z = s * step * 0.28, lift = Math.max(0, s * step) * 0.1;
            tube(k, root, s * 0.11, 0.78 - p.crouch * 0.12, 0, 0.085, s * 0.12, 0.54, z * 0.45 + p.crouch * 0.12, 0.072, skin);
            tube(k, root, s * 0.12, 0.54, z * 0.45 + p.crouch * 0.12, 0.076, s * 0.125, 0.13 + lift, z, 0.055, sock);
            ball(k, root, s * 0.125, 0.085 + lift, z + 0.045, 0.085, 0.085, 0.135, cloth);
            k.box(S, root, s * 0.125 - 0.075, lift, z - 0.07, s * 0.125 + 0.075, lift + 0.035, z + 0.17, green, 1);
        }
        KillGeo.Xf f = root.t(0, bob - p.crouch * 0.14, 0);
        // spódnica i bluza
        tube(k, f, 0, 0.90, 0, 0.17, 0, 0.64, 0, 0.30, 0x232B2A);
        tube(k, f, 0, 0.665, 0, 0.291, 0, 0.64, 0, 0.301, green);
        tube(k, f, 0, 0.80, 0, 0.215, 0, 1.12, 0, 0.175, cloth);
        ball(k, f, 0, 1.11, 0, 0.175, 0.085, 0.15, cloth);
        tube(k, f, 0, 0.80, 0, 0.22, 0, 0.835, 0, 0.217, green);
        ball(k, f, 0, 1.12, -0.13, 0.17, 0.11, 0.11, 0x2A3433); // kaptur
        for (double[] o : new double[][]{{0, 0.035}, {0, -0.035}, {0.035, 0}, {-0.035, 0}}) // koniczynka na bluzie
            k.annulus(G, f.t(o[0], 0.975 + o[1], 0.2), 0, 0.033, 0, 0xFF5CF08A, 0xFF39E07A, 14, 0, Math.PI * 2);
        for (int s = -1; s <= 1; s += 2) { // rękawy i dłonie
            double sw = -s * step * 0.2;
            tube(k, f, s * 0.165, 1.09, 0, 0.065, s * 0.30, 0.79, sw, 0.09, cloth);
            tube(k, f, s * 0.29, 0.815, sw * 0.9, 0.092, s * 0.30, 0.79, sw, 0.094, green);
            ball(k, f, s * 0.31, 0.755, sw * 1.05, 0.042, 0.052, 0.042, skin);
        }
        tube(k, f, 0, 1.12, 0, 0.055, 0, 1.22, 0, 0.055, skin);
        // ogon
        int n = 18, seg = 18;
        double[][] c = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double u = i / (double) n, sway = Math.sin(p.t * 2.4 - u * 2.6) * 0.20 * u;
            c[i] = new double[]{sway + u * 0.34, 0.80 - Math.sin(u * Math.PI * 0.9) * 0.20 + u * u * 0.62,
                    -0.18 - Math.sin(u * Math.PI * 0.62) * 0.55, 0.045 + Math.sin(Math.min(1, u * 0.96) * Math.PI) * 0.14};
        }
        double[][][] ring = new double[n + 1][seg][];
        double ux = 1, uy = 0, uz = 0;
        for (int i = 0; i <= n; i++) {
            double[] a0 = c[Math.max(0, i - 1)], a1 = c[Math.min(n, i + 1)];
            double dx = a1[0] - a0[0], dy = a1[1] - a0[1], dz = a1[2] - a0[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= l; dy /= l; dz /= l;
            double d = ux * dx + uy * dy + uz * dz; // przenosimy ramkę, żeby powierzchnia się nie skręcała
            ux -= d * dx; uy -= d * dy; uz -= d * dz;
            double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
            ux /= ul; uy /= ul; uz /= ul;
            double vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
            for (int j = 0; j < seg; j++) {
                double q = j * Math.PI * 2 / seg;
                double nx = ux * Math.cos(q) + vx * Math.sin(q), ny = uy * Math.cos(q) + vy * Math.sin(q), nz = uz * Math.cos(q) + vz * Math.sin(q);
                ring[i][j] = new double[]{c[i][0] + nx * c[i][3], c[i][1] + ny * c[i][3], c[i][2] + nz * c[i][3], nx, ny, nz};
            }
        }
        for (int i = 0; i < n; i++) {
            int col = i >= n * 0.74 ? 0xE9FFF2 : i >= n * 0.58 ? hair : hairDark;
            for (int j = 0; j < seg; j++) {
                double[] a = ring[i][j], b = ring[i][(j + 1) % seg], cc = ring[i + 1][(j + 1) % seg], e = ring[i + 1][j];
                k.quad(S, f, new double[]{a[0], a[1], a[2], b[0], b[1], b[2], cc[0], cc[1], cc[2], e[0], e[1], e[2]},
                        lit(col, a[3], a[4], a[5]), lit(col, b[3], b[4], b[5]), lit(col, cc[3], cc[4], cc[5]), lit(col, e[3], e[4], e[5]));
            }
        }
        ball(k, f, c[n][0], c[n][1], c[n][2], c[n][3], c[n][3], c[n][3], 0xE9FFF2);
        // głowa
        KillGeo.Xf h = f.t(0, 1.40, 0).rz(Math.sin(p.t * 0.9) * 0.035);
        ball(k, h, 0, 0, 0, 0.245, 0.235, 0.225, skin);
        ball(k, h, 0, 0.025, -0.02, 0.275, 0.265, 0.26, hair, (x, y, z) -> y > 0.5 || z < 0.42 || (Math.abs(x) > 0.75 && z < 0.66));
        // tył włosów do ramion
        for (int i = -4; i <= 4; i++) {
            double a = Math.PI + i * 0.3, x = Math.sin(a) * 0.23, z = Math.cos(a) * 0.21 - 0.02;
            tube(k, h, x, -0.02, z, 0.075, x * 1.18, -0.30 - (i % 2 == 0 ? 0.06 : 0), z * 1.22, 0.008, i % 2 == 0 ? hair : hairDark);
        }
        // grzywka
        double[][] bangs = {{-0.20, 0.17, -0.235, -0.02}, {-0.12, 0.215, -0.14, 0.045}, {-0.03, 0.23, -0.065, 0.075}, {0.05, 0.23, 0.015, 0.055}, {0.12, 0.215, 0.135, 0.06}, {0.20, 0.17, 0.235, -0.01}};
        for (double[] b : bangs) blade(k, h, b[0], b[1], 0.175, b[2], b[3], 0.235, 0.12, hair);
        for (int s = -1; s <= 1; s += 2) {
            blade(k, h, s * 0.23, 0.10, 0.11, s * 0.255, -0.34, 0.13, 0.085, hair);      // długie pasma przy twarzy
            // uszy lisa
            double tw = Math.max(0, Math.sin(p.t * 1.3 + s) - 0.93) * 1.2;
            KillGeo.Xf e = h.t(s * 0.155, 0.215, -0.01).rz(-s * (0.36 + tw));
            tube(k, e, 0, -0.02, 0, 0.095, 0, 0.23, -0.01, 0.004, hair);
            blade(k, e, 0, 0.015, 0.093, 0, 0.175, 0.03, 0.085, 0xFFE9D6);
            blade(k, e, 0, 0.155, 0.035, 0, 0.232, -0.008, 0.035, 0x10201C);
            // oczy anime
            boolean blink = (p.t % 3.7) > 3.56;
            double ex = s * 0.095;
            if (blink) tube(k, h, ex - 0.045, -0.01, 0.214, 0.008, ex + 0.045, -0.01, 0.214, 0.008, 0x14201D);
            else {
                ball(k, h, ex, -0.012, 0.205, 0.052, 0.066, 0.022, 0xFDFFFC);
                ball(k, h, ex - s * 0.006, -0.018, 0.224, 0.038, 0.054, 0.012, 0x14A866);
                ball(k, h, ex - s * 0.007, -0.022, 0.233, 0.021, 0.033, 0.007, 0x08221A);
                ball(k, h, ex - 0.018, 0.012, 0.240, 0.012, 0.015, 0.004, 0xFFFFFF);
                ball(k, h, ex + 0.012, -0.043, 0.240, 0.006, 0.007, 0.003, 0xD8FFE8);
                tube(k, h, ex - s * 0.05, 0.045, 0.215, 0.008, ex + s * 0.052, 0.04, 0.207, 0.012, 0x14201D); // rzęsy
            }
            ball(k, h, s * 0.15, -0.085, 0.176, 0.033, 0.018, 0.012, 0xFF9E96);
        }
        tube(k, h, -0.022, -0.103, 0.203, 0.006, 0, -0.112, 0.207, 0.006, 0x9A3B3B);
        tube(k, h, 0, -0.112, 0.207, 0.006, 0.022, -0.103, 0.203, 0.006, 0x9A3B3B);
        // świecąca spinka-koniczynka
        for (double[] o : new double[][]{{0, 0.022}, {0, -0.022}, {0.022, 0}, {-0.022, 0}})
            k.annulus(G, h.t(0.17 + o[0], 0.145 + o[1], 0.228), 0, 0.021, 0, 0xFFB8FFD0, 0xFF39E07A, 12, 0, Math.PI * 2);
    }
}
