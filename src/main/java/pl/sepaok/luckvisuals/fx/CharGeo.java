package pl.sepaok.luckvisuals.fx;

/**
 * Autorskie postacie: Bulwa i Kitsu (bez zależności od gry).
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

    // ───────── materiał i światło ─────────
    /** Kolor punktu (przed światłem) – pozwala robić przejścia barw, plamki i fałdy. */
    private interface Paint { int at(double x, double y, double z); }

    private static double hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0;
    }

    /** Gładki szum 0..1. */
    private static double noise(double x, double y, double z) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        double fx = x - ix, fy = y - iy, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy); fz = fz * fz * (3 - 2 * fz);
        double r = 0;
        for (int c = 0; c < 8; c++) {
            int a = c & 1, b = (c >> 1) & 1, d = (c >> 2) & 1;
            r += hash(ix + a, iy + b, iz + d) * (a == 1 ? fx : 1 - fx) * (b == 1 ? fy : 1 - fy) * (d == 1 ? fz : 1 - fz);
        }
        return r;
    }

    private static int mix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t),
                bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }

    private static Paint mat(int rgb, double grain, double scale) {
        return (x, y, z) -> KillGeo.shade(rgb, 1 + grain * (noise(x * scale, y * scale, z * scale) - 0.5));
    }

    private static Paint flat(int rgb) { return (x, y, z) -> rgb; }

    /** Światło: miękkie otoczenie, ciepłe główne, chłodne z tyłu i delikatny połysk. */
    private static int lit(int rgb, double nx, double ny, double nz, double gloss) {
        double l = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l > 1e-9) { nx /= l; ny /= l; nz /= l; }
        double key = Math.max(0, nx * -0.38 + ny * 0.62 + nz * 0.69);
        double sky = 0.5 + 0.5 * ny;
        double rim = Math.pow(Math.max(0, nx * 0.8 - nz * 0.55), 2);
        double spec = Math.pow(Math.max(0, nx * -0.20 + ny * 0.34 + nz * 0.92), 24) * gloss;
        double k = 0.38 + 0.22 * sky + 0.56 * key;
        double r = ((rgb >> 16) & 255) * k * 1.02 + rim * 34 + spec * 255;
        double g = ((rgb >> 8) & 255) * k + rim * 42 + spec * 250;
        double b = (rgb & 255) * k * (1.05 - 0.07 * key) + rim * 60 + spec * 240;
        return 0xFF000000 | (int) Math.min(255, r) << 16 | (int) Math.min(255, g) << 8 | (int) Math.min(255, b);
    }

    // ───────── kształty ─────────
    /** Powierzchnia z siatki punktów {x,y,z}; normalne liczone z sąsiadów, więc przejścia są gładkie. */
    private static void grid(KillGeo k, KillGeo.Xf f, double[][][] p, boolean wrap, double[] mid, Paint paint, double gloss) {
        int rows = p.length, cols = p[0].length;
        int[][] c = new int[rows][cols];
        for (int i = 0; i < rows; i++)
            for (int j = 0; j < cols; j++) {
                double[] a = p[Math.max(0, i - 1)][j], b = p[Math.min(rows - 1, i + 1)][j];
                double[] d = p[i][wrap ? (j + cols - 1) % cols : Math.max(0, j - 1)], e = p[i][wrap ? (j + 1) % cols : Math.min(cols - 1, j + 1)];
                double ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], vx = e[0] - d[0], vy = e[1] - d[1], vz = e[2] - d[2];
                double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
                double[] q = p[i][j];
                double ox = q[0] - (mid.length == 3 ? mid[0] : mid[i * 3]), oy = q[1] - (mid.length == 3 ? mid[1] : mid[i * 3 + 1]),
                        oz = q[2] - (mid.length == 3 ? mid[2] : mid[i * 3 + 2]);
                if (nx * nx + ny * ny + nz * nz < 1e-14) { nx = ox; ny = oy; nz = oz; }
                else if (nx * ox + ny * oy + nz * oz < 0) { nx = -nx; ny = -ny; nz = -nz; }
                c[i][j] = lit(paint.at(q[0], q[1], q[2]), nx, ny, nz, gloss);
            }
        for (int i = 0; i + 1 < rows; i++)
            for (int j = 0; j < (wrap ? cols : cols - 1); j++) {
                int n = (j + 1) % cols;
                double[] a = p[i][j], b = p[i][n], d = p[i + 1][n], e = p[i + 1][j];
                k.quad(S, f, new double[]{a[0], a[1], a[2], b[0], b[1], b[2], d[0], d[1], d[2], e[0], e[1], e[2]},
                        c[i][j], c[i][n], c[i + 1][n], c[i + 1][j]);
            }
    }

    private static void ball(KillGeo k, KillGeo.Xf f, double cx, double cy, double cz, double rx, double ry, double rz, Paint paint, double gloss) {
        int seg = Math.max(rx, ry) > 0.1 ? 28 : Math.max(rx, ry) > 0.03 ? 16 : 10, st = seg / 2 + 2;
        double[][][] p = new double[st + 1][seg][];
        for (int j = 0; j <= st; j++)
            for (int i = 0; i < seg; i++) {
                double a = i * Math.PI * 2 / seg, b = -Math.PI / 2 + j * Math.PI / st;
                p[j][i] = new double[]{cx + Math.cos(b) * Math.sin(a) * rx, cy + Math.sin(b) * ry, cz + Math.cos(b) * Math.cos(a) * rz};
            }
        grid(k, f, p, true, new double[]{cx, cy, cz}, paint, gloss);
    }

    private static double spline(double a, double b, double c, double d, double t) {
        return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }

    private static double[][] smooth(double[][] key, int sub) {
        double[][] out = new double[(key.length - 1) * sub + 1][key[0].length];
        for (int i = 0; i < out.length; i++) {
            int s = Math.min(key.length - 2, i / sub);
            double t = (i - s * sub) / (double) sub;
            for (int q = 0; q < key[0].length; q++)
                out[i][q] = spline(key[Math.max(0, s - 1)][q], key[s][q], key[s + 1][q], key[Math.min(key.length - 1, s + 2)][q], t);
        }
        return out;
    }

    /** Bryła z przekrojów eliptycznych: {y, promień x, promień z, przesunięcie z}. */
    private static void lathe(KillGeo k, KillGeo.Xf f, double[][] key, int seg, Paint paint, double gloss) {
        double[][] r = smooth(key, 5);
        double[][][] p = new double[r.length][seg][];
        double[] mid = new double[r.length * 3];
        for (int i = 0; i < r.length; i++) {
            mid[i * 3 + 1] = r[i][0]; mid[i * 3 + 2] = r[i][3];
            for (int j = 0; j < seg; j++) {
                double a = j * Math.PI * 2 / seg;
                p[i][j] = new double[]{Math.sin(a) * Math.max(0, r[i][1]), r[i][0], r[i][3] + Math.cos(a) * Math.max(0, r[i][2])};
            }
        }
        grid(k, f, p, true, mid, paint, gloss);
    }

    /** Gładka rura po krzywej: punkty {x, y, z, promień}. */
    private static void limb(KillGeo k, KillGeo.Xf f, double[][] key, int seg, Paint paint, double gloss) {
        double[][] c = smooth(key, 6);
        int n = c.length - 1;
        double[][][] p = new double[n + 1][seg][];
        double[] mid = new double[(n + 1) * 3];
        double ux = 1, uy = 0, uz = 0.01;
        for (int i = 0; i <= n; i++) {
            double[] a = c[Math.max(0, i - 1)], b = c[Math.min(n, i + 1)];
            double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.max(1e-9, Math.sqrt(dx * dx + dy * dy + dz * dz));
            dx /= l; dy /= l; dz /= l;
            double d = ux * dx + uy * dy + uz * dz;
            ux -= d * dx; uy -= d * dy; uz -= d * dz;
            double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
            if (ul < 1e-6) { ux = 0; uy = 0; uz = 1; ul = 1; }
            ux /= ul; uy /= ul; uz /= ul;
            double vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
            System.arraycopy(c[i], 0, mid, i * 3, 3);
            for (int j = 0; j < seg; j++) {
                double q = j * Math.PI * 2 / seg, r = Math.max(0.001, c[i][3]);
                p[i][j] = new double[]{c[i][0] + (ux * Math.cos(q) + vx * Math.sin(q)) * r,
                        c[i][1] + (uy * Math.cos(q) + vy * Math.sin(q)) * r, c[i][2] + (uz * Math.cos(q) + vz * Math.sin(q)) * r};
            }
        }
        grid(k, f, p, true, mid, paint, gloss);
    }

    /** Cienkie zwężane pasmo (włos, futro, korzonek): od nasady przez środek do czubka. */
    private static void strand(KillGeo k, KillGeo.Xf f, double x0, double y0, double z0, double x1, double y1, double z1,
                               double x2, double y2, double z2, double w, int root, int tip) {
        double dx = x2 - x0, dy = y2 - y0, dz = z2 - z0;
        // szerokość w poprzek pasma, mniej więcej po powierzchni głowy
        double sx = dy * z1 - dz * (y1 * 0.2), sy = dz * x1 - dx * z1, sz = dx * (y1 * 0.2) - dy * x1;
        double l = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (l < 1e-6) { sx = 1; sy = 0; sz = 0; l = 1; }
        sx *= w / 2 / l; sy *= w / 2 / l; sz *= w / 2 / l;
        int n = 6;
        double px = x0, py = y0, pz = z0, pw = 1;
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n, a = (1 - t) * (1 - t), b = 2 * t * (1 - t), c = t * t;
            double x = a * x0 + b * x1 + c * x2, y = a * y0 + b * y1 + c * y2, z = a * z0 + b * z1 + c * z2, nw = 1 - t * t;
            int c0 = 0xFF000000 | mix(root, tip, (i - 1.0) / n), c1 = 0xFF000000 | mix(root, tip, t);
            k.quad(S, f, new double[]{px - sx * pw, py - sy * pw, pz - sz * pw, px + sx * pw, py + sy * pw, pz + sz * pw,
                    x + sx * nw, y + sy * nw, z + sz * nw, x - sx * nw, y - sy * nw, z - sz * nw}, c0, c0, c1, c1);
            px = x; py = y; pz = z; pw = nw;
        }
    }

    // ───────── Bulwa: żywa fioletowa rzepa ─────────
    private static final double[][] TURNIP = { // y, rx, rz, z
            {0.20, 0.02, 0.02, 0}, {0.26, 0.30, 0.27, 0}, {0.42, 0.57, 0.50, 0.01}, {0.66, 0.68, 0.59, 0.02}, {0.90, 0.63, 0.55, 0.02},
            {1.10, 0.51, 0.46, 0.01}, {1.30, 0.45, 0.41, 0.01}, {1.50, 0.38, 0.35, 0}, {1.64, 0.23, 0.22, 0}, {1.71, 0.02, 0.02, 0}};

    /** Promień z i przesunięcie bulwy na wysokości y – żeby twarz leżała na skórze. */
    private static double front(double x, double y) {
        for (int i = 0; i + 1 < TURNIP.length; i++)
            if (y >= TURNIP[i][0] && y <= TURNIP[i + 1][0]) {
                double t = (y - TURNIP[i][0]) / (TURNIP[i + 1][0] - TURNIP[i][0]);
                double rx = TURNIP[i][1] + (TURNIP[i + 1][1] - TURNIP[i][1]) * t, rz = TURNIP[i][2] + (TURNIP[i + 1][2] - TURNIP[i][2]) * t;
                double zc = TURNIP[i][3] + (TURNIP[i + 1][3] - TURNIP[i][3]) * t;
                return zc + rz * Math.sqrt(Math.max(0, 1 - x * x / (rx * rx)));
            }
        return 0;
    }

    private static void bulwa(KillGeo k, Pose p) {
        double step = Math.sin(p.walk) * p.amp, hop = Math.abs(Math.cos(p.walk)) * p.amp * 0.05;
        double jig = Math.sin(p.walk * 2 - 0.9) * p.amp * 0.035 + Math.sin(p.t * 1.8) * 0.007;
        boolean eat = p.idle > 3;
        double chew = eat ? Math.max(0, Math.sin(p.t * 3.2)) : 0;
        // skórka jak u rzepy: fiolet u góry, kremowy dół, plamki i poziome pierścienie wzrostu
        Paint skin = (x, y, z) -> {
            double blot = noise(x * 5, y * 5, z * 5), fine = noise(x * 34, y * 34, z * 34);
            double edge = y + 0.20 * (blot - 0.5) + 0.05 * (noise(x * 22, y * 3, z * 22) - 0.5);
            int top = mix(0x5E2258, 0x8C3B79, noise(x * 9, y * 4, z * 9));
            top = mix(top, 0x45143F, (y - 1.35) * 2.6);
            int c = mix(0xE9DFC4, top, (edge - 0.66) / 0.30);
            double ring = Math.pow(Math.max(0, Math.sin(y * 62 + noise(x * 7, y * 2, z * 7) * 7)), 14);
            c = mix(c, 0x7A5A52, ring * 0.22);
            if (fine > 0.74) c = mix(c, 0x6B4A3E, (fine - 0.74) * 1.6);
            return KillGeo.shade(c, 0.93 + 0.14 * noise(x * 16, y * 16, z * 16));
        };
        Paint root = mat(0xD8C9A4, 0.34, 26);
        KillGeo.Xf base = KillGeo.Xf.id();
        for (int s = -1; s <= 1; s += 2) { // nogi z grubych korzeni
            double z = s * step * 0.17, lift = Math.max(0, s * step) * 0.12;
            limb(k, base, new double[][]{{s * 0.24, 0.46, 0, 0.14}, {s * 0.30, 0.24, z * 0.5 + 0.03, 0.115},
                    {s * 0.31, 0.09 + lift, z + 0.05, 0.10}, {s * 0.32, 0.055 + lift, z + 0.22, 0.055}}, 16, root, 0.05);
            for (int i = -1; i <= 1; i++)
                limb(k, base, new double[][]{{s * 0.31, 0.07 + lift, z + 0.08, 0.05}, {s * 0.31 + i * 0.09, 0.035 + lift, z + 0.22, 0.028},
                        {s * 0.31 + i * 0.15, 0.012 + lift, z + 0.31, 0.004}}, 8, root, 0.05);
        }
        KillGeo.Xf f = base.t(0, hop - p.crouch * 0.12, 0).rz(step * 0.08);
        double[][] body = new double[TURNIP.length][];
        for (int i = 0; i < TURNIP.length; i++) {
            double belly = Math.max(0, 1 - Math.abs(TURNIP[i][0] - 0.68) / 0.5) * jig;
            body[i] = new double[]{TURNIP[i][0] - belly * 0.4, TURNIP[i][1] + belly, TURNIP[i][2] + belly, TURNIP[i][3] + belly * 0.5};
        }
        lathe(k, f, body, 56, skin, 0.10);
        // korzonki włośnikowe
        for (int i = 0; i < 46; i++) {
            double a = hash(i, 1, 2) * Math.PI * 2, y = 0.28 + hash(i, 3, 4) * 0.32, len = 0.05 + hash(i, 5, 6) * 0.10;
            double r = y < 0.42 ? 0.30 + (y - 0.26) * 1.6 : 0.57 + (y - 0.42) * 0.45;
            double x = Math.sin(a) * r, z = Math.cos(a) * r * 0.87;
            if (z > 0.15 && Math.abs(x) < 0.45) continue;
            strand(k, f, x * 0.97, y, z * 0.97, x * 1.12, y - len * 0.3, z * 1.12, x * 1.1, y - len, z * 1.1, 0.014, 0xC9B48C, 0x9C8660);
        }
        // nać: ogonki i karbowane liście z nerwem
        for (int i = 0; i < 5; i++) {
            double a = -1.9 + i * 0.95 + 0.3 * hash(i, 7, 7), sway = Math.sin(p.t * 1.7 + i) * 0.03;
            double len = 0.42 + 0.14 * hash(i, 9, 1), lift = 0.30 + 0.16 * hash(i, 2, 9);
            double dx = Math.sin(a), dz = Math.cos(a) * 0.7 - 0.15;
            double[][] stem = {{dx * 0.04, 1.66, dz * 0.04, 0.030}, {dx * 0.12, 1.66 + lift * 0.65, dz * 0.12, 0.021},
                    {dx * 0.26 + sway, 1.66 + lift, dz * 0.26, 0.012}};
            limb(k, f, stem, 8, mat(0x8A9A4C, 0.3, 30), 0.1);
            leaf(k, f, dx * 0.16 + sway * 0.6, 1.66 + lift * 0.8, dz * 0.16, dx, dz, len, 0.17 + 0.04 * hash(i, 4, 4), sway);
        }
        // twarz: oczy osadzone w oczodołach, ciężkie powieki, zmarszczki
        for (int s = -1; s <= 1; s += 2) {
            double ex = s * 0.17, ey = 1.33, ez = front(ex, ey) - 0.045;
            ball(k, f, ex, ey, ez, 0.085, 0.075, 0.07, mat(0xE4DCD2, 0.08, 40), 0.55);
            ball(k, f, ex - s * 0.008, ey - 0.008, ez + 0.062, 0.040, 0.040, 0.014, mat(0x8A5A18, 0.6, 120), 0.6);
            ball(k, f, ex - s * 0.008, ey - 0.008, ez + 0.074, 0.019, 0.019, 0.007, flat(0x0C0604), 0.6);
            ball(k, f, ex - s * 0.022, ey + 0.010, ez + 0.082, 0.007, 0.007, 0.003, flat(0xFFFFFF), 0);
            Paint lid = (x, y, z) -> mix(skin.at(x, y, z), 0x4A1C3C, 0.25);
            limb(k, f, new double[][]{{ex - 0.098, ey + 0.008, ez + 0.02, 0.016}, {ex - 0.05, ey + 0.040, ez + 0.07, 0.033},
                    {ex, ey + 0.046, ez + 0.083, 0.036}, {ex + 0.05, ey + 0.040, ez + 0.07, 0.033}, {ex + 0.098, ey + 0.008, ez + 0.02, 0.016}}, 12, lid, 0.12);
            limb(k, f, new double[][]{{ex - 0.09, ey - 0.02, ez + 0.035, 0.008}, {ex, ey - 0.062, ez + 0.068, 0.018}, {ex + 0.09, ey - 0.02, ez + 0.035, 0.008}}, 10, lid, 0.1);
            limb(k, f, new double[][]{{s * 0.07, 1.455, front(0.07, 1.455), 0.012}, {s * 0.17, 1.475, front(0.17, 1.475) + 0.012, 0.026},
                    {s * 0.27, 1.43, front(0.27, 1.43), 0.010}}, 10, lid, 0.08);
        }
        ball(k, f, 0, 1.22, front(0, 1.22) - 0.005, 0.055, 0.050, 0.055, skin, 0.14); // nos
        double open = chew * 0.045;
        if (open > 0.008) ball(k, f, 0, 1.115 - open * 0.3, front(0, 1.115) - 0.022, 0.085, open, 0.03, flat(0x2A0C10), 0.1);
        for (int up = -1; up <= 1; up += 2) { // wargi
            double y = 1.115 + up * (0.014 + open * 0.75);
            limb(k, f, new double[][]{{-0.15, 1.135, front(0.15, 1.135) - 0.004, 0.004}, {-0.07, y, front(0.07, y), 0.018},
                    {0, y - 0.004, front(0, y) + 0.004, 0.021}, {0.07, y, front(0.07, y), 0.018}, {0.15, 1.135, front(0.15, 1.135) - 0.004, 0.004}}, 10,
                    mat(up > 0 ? 0x7A3452 : 0x9A4A62, 0.25, 40), 0.3);
        }
        // ręce: korzenie z palcami
        for (int s = -1; s <= 1; s += 2) {
            double[] el, hand;
            if (!eat) {
                double sw = -s * step * 0.22;
                el = new double[]{s * 0.74, 0.82, 0.05 + sw * 0.5}; hand = new double[]{s * 0.74, 0.56, 0.12 + sw};
            } else if (s < 0) {
                el = new double[]{-0.62, 0.72, 0.36}; hand = new double[]{-0.36, 0.74, 0.70};
            } else {
                double m = 0.5 + 0.5 * Math.sin(p.t * 3.2 + 1.6);
                el = new double[]{0.66 - m * 0.16, 0.74 + m * 0.10, 0.40 + m * 0.10};
                hand = new double[]{0.34 - m * 0.27, 0.80 + m * 0.27, 0.72 - m * 0.05};
            }
            limb(k, f, new double[][]{{s * 0.50, 1.02, 0.02, 0.135}, {el[0], el[1], el[2], 0.085}, {hand[0], hand[1], hand[2], 0.062}}, 18, root, 0.05);
            ball(k, f, s * 0.50, 1.02, 0.02, 0.14, 0.14, 0.13, root, 0.05);
            double fx = eat ? -s * 0.07 : s * 0.02, fz = eat ? 0.05 : 0.02;
            for (int i = 0; i < 4; i++) {
                double o = (i - 1.5) * 0.036;
                limb(k, f, new double[][]{{hand[0], hand[1], hand[2], 0.03}, {hand[0] + fx * 0.7 + (eat ? 0 : o * 0.4), hand[1] - 0.06 + (eat ? o : 0), hand[2] + fz + (eat ? 0.02 : o), 0.022},
                        {hand[0] + fx * 1.5 + (eat ? 0 : o * 0.6), hand[1] - (eat ? 0.07 : 0.125) + (eat ? o * 1.3 : 0), hand[2] + fz * 1.5 + (eat ? 0.015 : o * 1.3), 0.006}}, 8, root, 0.05);
            }
            if (eat && s > 0) chip(k, f, hand[0] - 0.06, hand[1] - 0.03, hand[2] + 0.09, p.t);
        }
        if (eat) bag(k, f.t(-0.20, 0.80, 0.80).rz(-0.14));
    }

    private static void leaf(KillGeo k, KillGeo.Xf f, double x, double y, double z, double dx, double dz, double len, double wide, double sway) {
        int n = 18, m = 9;
        double[][][] p = new double[n + 1][m][];
        double len0 = Math.max(1e-6, Math.hypot(dx, dz));
        final double sx = -dz / len0, sz = dx / len0;
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            double w = wide * Math.sin(Math.PI * Math.min(0.98, t * 0.92 + 0.04)) * (1 + 0.16 * Math.sin(t * 38));
            for (int j = 0; j < m; j++) {
                double u = j / (double) (m - 1) * 2 - 1;
                double cup = u * u * 0.05 + Math.sin(t * 20 + u * 5) * 0.008 * Math.abs(u);
                p[i][j] = new double[]{x + dx * len * t * 0.8 + sx * w * u + sway * t, y + len * 0.55 * t - len * 0.34 * t * t + cup, z + dz * len * t * 0.8 + sz * w * u};
            }
        }
        double cx = x, cz = z;
        Paint green = (px, py, pz) -> {
            double side = Math.abs((px - cx) * sx + (pz - cz) * sz), along = (px - cx) * dx + (pz - cz) * dz;
            int c = mix(0x24511F, 0x4E8A2E, noise(px * 18, py * 18, pz * 18));
            double vein = Math.pow(Math.max(0, Math.sin((along - side) * 75)), 8);
            c = mix(c, 0x8FB45A, vein * 0.45);
            return side < 0.014 ? 0xA8BC70 : c;
        };
        grid(k, f, p, false, new double[]{x, y - 5, z}, green, 0.16);
    }

    private static void chip(KillGeo k, KillGeo.Xf f, double x, double y, double z, double t) {
        ball(k, f.t(x, y, z).rz(0.5).rx(-0.3), 0, 0, 0, 0.055, 0.042, 0.009, mat(0xE8B446, 0.45, 70), 0.25);
    }

    private static void bag(KillGeo k, KillGeo.Xf f) {
        // wypchana, pognieciona folia
        double[][] sh = {{-0.23, 0.155, 0.006, 0}, {-0.19, 0.15, 0.045, 0}, {-0.08, 0.175, 0.085, 0}, {0.06, 0.17, 0.08, 0}, {0.17, 0.145, 0.04, 0}, {0.21, 0.155, 0.008, 0}};
        lathe(k, f, sh, 32, (x, y, z) -> {
            int c = Math.abs(y - 0.02) < 0.05 ? 0xEFE3BE : y > 0.17 || y < -0.19 ? 0xC9CCD2 : 0xA82A1E;
            return KillGeo.shade(c, 0.82 + 0.36 * noise(x * 24, y * 15, z * 24));
        }, 0.7);
        ball(k, f, 0, 0.095, 0.078, 0.055, 0.04, 0.012, mat(0xE8B446, 0.4, 60), 0.4);
    }

    // ───────── Kitsu: dorosła lisica, proporcje człowieka ─────────
    private static void kitsu(KillGeo k, Pose p) {
        double step = Math.sin(p.walk) * p.amp, bob = Math.abs(Math.cos(p.walk)) * p.amp * 0.03 + Math.sin(p.t * 1.6) * 0.003;
        Paint skin = mat(0xE9B896, 0.07, 45);
        Paint jacket = (x, y, z) -> KillGeo.shade(0x27314F, 0.86 + 0.18 * noise(x * 70, y * 70, z * 70) + 0.16 * (noise(x * 14, y * 26, z * 14) - 0.5));
        Paint jeans = (x, y, z) -> KillGeo.shade(0x3E5573, 0.84 + 0.24 * noise(x * 90, y * 40, z * 90) + 0.12 * (noise(x * 10, y * 22, z * 10) - 0.5));
        Paint leather = mat(0x4A2C1C, 0.3, 40);
        Paint knit = (x, y, z) -> KillGeo.shade(0xD9D2C3, 0.9 + 0.14 * Math.abs(Math.sin(x * 260)));
        KillGeo.Xf base = KillGeo.Xf.id();
        for (int s = -1; s <= 1; s += 2) { // nogi i buty
            double z = s * step * 0.24, lift = Math.max(0, s * step) * 0.09, cr = p.crouch * 0.12;
            limb(k, base, new double[][]{{s * 0.075, 0.93 - cr, 0, 0.088}, {s * 0.090, 0.72 - cr * 0.6, z * 0.3 + cr * 0.6, 0.072},
                    {s * 0.095, 0.52, z * 0.5 + cr, 0.052}, {s * 0.097, 0.36, z * 0.7 + cr * 0.4, 0.055}, {s * 0.100, 0.16 + lift, z, 0.042}}, 22, jeans, 0.04);
            limb(k, base, new double[][]{{s * 0.100, 0.22 + lift, z, 0.048}, {s * 0.101, 0.08 + lift, z - 0.005, 0.052},
                    {s * 0.102, 0.055 + lift, z + 0.075, 0.052}, {s * 0.103, 0.048 + lift, z + 0.155, 0.040}}, 18, leather, 0.22);
            limb(k, base, new double[][]{{s * 0.101, 0.018 + lift, z - 0.05, 0.020}, {s * 0.103, 0.018 + lift, z + 0.07, 0.024}, {s * 0.103, 0.018 + lift, z + 0.17, 0.018}}, 10, flat(0x1E120C), 0);
        }
        KillGeo.Xf f = base.t(0, bob - p.crouch * 0.13, 0);
        // biodra, kurtka, golf
        lathe(k, f, new double[][]{{0.86, 0.03, 0.02, 0}, {0.90, 0.135, 0.095, 0}, {0.98, 0.140, 0.098, 0}, {1.04, 0.115, 0.080, 0}}, 36, jeans, 0.04);
        lathe(k, f, new double[][]{{0.975, 0.140, 0.100, 0}, {1.00, 0.150, 0.110, 0}, {1.10, 0.127, 0.093, 0}, {1.20, 0.140, 0.108, 0.008},
                {1.29, 0.160, 0.112, 0.010}, {1.37, 0.172, 0.098, 0}, {1.43, 0.150, 0.075, -0.008}, {1.46, 0.060, 0.050, -0.006}}, 44, jacket, 0.08);
        lathe(k, f, new double[][]{{1.43, 0.062, 0.056, 0}, {1.47, 0.046, 0.044, 0.002}, {1.52, 0.043, 0.042, 0.004}, {1.53, 0.020, 0.020, 0.004}}, 24, knit, 0.03);
        limb(k, f, new double[][]{{0, 1.005, 0.108, 0.004}, {0, 1.10, 0.096, 0.004}, {0, 1.24, 0.122, 0.004}, {0, 1.34, 0.110, 0.004}, {0, 1.43, 0.072, 0.004}}, 8, flat(0xB9BCC4), 0.6); // zamek
        for (int s = -1; s <= 1; s += 2) {
            limb(k, f, new double[][]{{s * 0.008, 1.445, 0.066, 0.008}, {s * 0.058, 1.405, 0.092, 0.017}, {s * 0.090, 1.445, 0.052, 0.007}}, 10, jacket, 0.08); // klapy
            double sw = -s * step * 0.18;
            limb(k, f, new double[][]{{s * 0.125, 1.405, -0.005, 0.060}, {s * 0.200, 1.33, 0, 0.049}, {s * 0.232, 1.13, sw * 0.4 - 0.005, 0.037},
                    {s * 0.248, 0.94, sw + 0.02, 0.031}}, 18, jacket, 0.08);
            ball(k, f, s * 0.128, 1.398, -0.005, 0.064, 0.058, 0.060, jacket, 0.08);
            double hx = s * 0.250, hy = 0.925, hz = sw + 0.023;
            limb(k, f, new double[][]{{hx, hy + 0.02, hz, 0.019}, {hx + s * 0.003, hy - 0.035, hz + 0.004, 0.027}, {hx + s * 0.003, hy - 0.065, hz + 0.006, 0.018}}, 14, skin, 0.1);
            for (int i = 0; i < 4; i++) {
                double o = (i - 1.5) * 0.013, len = i == 0 || i == 3 ? 0.052 : 0.064;
                limb(k, f, new double[][]{{hx, hy - 0.052, hz + o, 0.0075}, {hx - s * 0.002, hy - 0.052 - len * 0.6, hz + o + 0.006, 0.0062},
                        {hx - s * 0.010, hy - 0.052 - len, hz + o + 0.010, 0.0038}}, 8, skin, 0.1);
            }
            limb(k, f, new double[][]{{hx - s * 0.006, hy - 0.01, hz + 0.018, 0.011}, {hx - s * 0.016, hy - 0.045, hz + 0.038, 0.008},
                    {hx - s * 0.020, hy - 0.072, hz + 0.042, 0.0045}}, 8, skin, 0.1);
        }
        // ogon: puszyste futro
        double[][] tail = new double[9][];
        for (int i = 0; i < 9; i++) {
            double u = i / 8.0, sway = Math.sin(p.t * 2.0 - u * 2.4) * 0.15 * u;
            tail[i] = new double[]{sway + u * 0.34, 0.99 - Math.sin(u * Math.PI * 0.9) * 0.30 + u * u * 0.34,
                    -0.11 - Math.sin(u * Math.PI * 0.6) * 0.50, 0.030 + Math.sin(Math.min(1, u * 0.95) * Math.PI) * 0.095};
        }
        tail[8][3] = 0.004; // ostry czubek
        double[][] line = smooth(tail, 6);
        double[] end = line[(int) (line.length * 0.76)], tip0 = tail[8];
        double reach = Math.sqrt(Math.pow(end[0] - tip0[0], 2) + Math.pow(end[1] - tip0[1], 2) + Math.pow(end[2] - tip0[2], 2));
        limb(k, f, tail, 26, (x, y, z) -> Math.sqrt(Math.pow(x - tip0[0], 2) + Math.pow(y - tip0[1], 2) + Math.pow(z - tip0[2], 2)) < reach
                ? 0xE8DED0 : mix(0x8E3A14, 0xC05E22, noise(x * 30, y * 30, z * 30)), 0.03);
        for (int i = 0; i < 620; i++) {
            double u = hash(i, 11, 3);
            int at = (int) (u * (line.length - 2));
            double[] a = line[at], b = line[at + 1];
            double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz));
            dx /= l; dy /= l; dz /= l;
            double nx = hash(i, 5, 1) - 0.5, ny = hash(i, 6, 2) - 0.5, nz = hash(i, 7, 3) - 0.5, d = nx * dx + ny * dy + nz * dz;
            nx -= d * dx; ny -= d * dy; nz -= d * dz;
            double nl = Math.max(1e-6, Math.sqrt(nx * nx + ny * ny + nz * nz));
            nx /= nl; ny /= nl; nz /= nl;
            double r = a[3], len = 0.05 + 0.06 * hash(i, 8, 8);
            boolean white = u > 0.74 + 0.05 * (hash(i, 2, 2) - 0.5);
            int root = white ? 0xD8CCBC : 0x9A4418, tip = white ? 0xFFF8EE : 0xEE8A36;
            double light = 0.72 + 0.34 * Math.max(0, ny * 0.7 + nz * 0.3 + 0.35);
            double x0 = a[0] + nx * r * 0.85, y0 = a[1] + ny * r * 0.85, z0 = a[2] + nz * r * 0.85;
            strand(k, f, x0, y0, z0, x0 + nx * len * 0.35 + dx * len * 0.6, y0 + ny * len * 0.35 + dy * len * 0.6, z0 + nz * len * 0.35 + dz * len * 0.6,
                    x0 + nx * len * 0.3 + dx * len * 1.3, y0 + ny * len * 0.3 + dy * len * 1.3, z0 + nz * len * 0.3 + dz * len * 1.3,
                    0.026, KillGeo.shade(root, light), KillGeo.shade(tip, light));
        }
        head(k, f.t(0, 1.615, 0.004).rz(Math.sin(p.t * 0.8) * 0.02), p, skin);
    }

    private static void head(KillGeo k, KillGeo.Xf h, Pose p, Paint skin) {
        Paint face = (x, y, z) -> {
            int c = skin.at(x, y, z);
            double cheek = Math.max(0, 1 - Math.hypot(Math.abs(x) - 0.058, y + 0.030) / 0.036);
            c = mix(c, 0xD9786A, z > 0.05 ? cheek * 0.45 : 0);
            double socket = Math.max(0, 1 - Math.hypot(Math.abs(x) - 0.038, y - 0.006) / 0.034);
            return mix(c, 0xB0745C, z > 0.05 ? socket * 0.32 : 0);
        };
        lathe(k, h, new double[][]{{-0.118, 0.006, 0.006, 0.062}, {-0.106, 0.030, 0.040, 0.043}, {-0.080, 0.056, 0.068, 0.025},
                {-0.045, 0.078, 0.086, 0.012}, {0.000, 0.090, 0.098, 0.002}, {0.045, 0.094, 0.104, -0.002}, {0.090, 0.082, 0.092, -0.006},
                {0.118, 0.050, 0.058, -0.008}, {0.132, 0.004, 0.004, -0.008}}, 56, face, 0.09);
        // nos
        limb(k, h, new double[][]{{0, 0.012, 0.092, 0.0055}, {0, -0.016, 0.104, 0.0075}, {0, -0.031, 0.113, 0.0095}, {0, -0.038, 0.102, 0.005}}, 14, skin, 0.14);
        for (int s = -1; s <= 1; s += 2) ball(k, h, s * 0.009, -0.035, 0.103, 0.0065, 0.0055, 0.0065, skin, 0.14);
        // usta
        limb(k, h, new double[][]{{-0.029, -0.064, 0.090, 0.0012}, {-0.013, -0.0595, 0.1005, 0.0042}, {0, -0.0618, 0.1015, 0.0034},
                {0.013, -0.0595, 0.1005, 0.0042}, {0.029, -0.064, 0.090, 0.0012}}, 10, mat(0xA8524C, 0.15, 80), 0.25);
        limb(k, h, new double[][]{{-0.028, -0.065, 0.090, 0.0012}, {-0.012, -0.072, 0.0975, 0.0052}, {0, -0.0732, 0.099, 0.0060},
                {0.012, -0.072, 0.0975, 0.0052}, {0.028, -0.065, 0.090, 0.0012}}, 10, mat(0xC0645C, 0.15, 80), 0.5);
        boolean blink = (p.t % 3.7) > 3.56;
        for (int s = -1; s <= 1; s += 2) {
            double ex = s * 0.037, ey = 0.006, ez = 0.094;
            if (!blink) { // oko w kształcie migdała
                ball(k, h, ex, ey, ez - 0.002, 0.0185, 0.0090, 0.0065, mat(0xE6DEDA, 0.05, 90), 0.5);
                ball(k, h, ex - s * 0.001, ey, ez + 0.0042, 0.0082, 0.0086, 0.0026, mat(0xB4741C, 0.7, 320), 0.7);
                ball(k, h, ex - s * 0.001, ey, ez + 0.0065, 0.0037, 0.0042, 0.0012, flat(0x0E0703), 0.7);
                ball(k, h, ex - 0.0030, ey + 0.0030, ez + 0.0082, 0.0017, 0.0017, 0.0008, flat(0xFFFFFF), 0);
            }
            double lidY = blink ? ey - 0.003 : ey + 0.0088;
            limb(k, h, new double[][]{{ex - s * 0.020, ey - 0.001, ez, 0.0018}, {ex - s * 0.006, lidY, ez + 0.0068, 0.0028},
                    {ex + s * 0.008, lidY + 0.0004, ez + 0.0060, 0.0030}, {ex + s * 0.024, ey + 0.004, ez - 0.004, 0.0012}}, 8, flat(0x2A140C), 0); // powieka i rzęsy
            limb(k, h, new double[][]{{ex - s * 0.018, ey - 0.003, ez - 0.001, 0.0012}, {ex, ey - 0.0092, ez + 0.004, 0.0022}, {ex + s * 0.019, ey - 0.001, ez - 0.003, 0.0012}}, 8, mat(0xC98B6E, 0.1, 80), 0.1);
            limb(k, h, new double[][]{{s * 0.013, 0.026, 0.099, 0.0022}, {s * 0.033, 0.0335, 0.101, 0.0036}, {s * 0.064, 0.027, 0.087, 0.0012}}, 8, mat(0x8A3E16, 0.4, 200), 0); // brwi
            ball(k, h, s * 0.090, -0.008, -0.006, 0.010, 0.022, 0.015, skin, 0.08);
            // lisie uszy
            double tw = Math.max(0, Math.sin(p.t * 1.3 + s) - 0.93) * 1.0;
            KillGeo.Xf e = h.t(s * 0.066, 0.108, -0.012).rz(-s * (0.34 + tw)).rx(-0.06);
            lathe(k, e, new double[][]{{-0.02, 0.046, 0.026, 0}, {0.02, 0.043, 0.022, 0}, {0.07, 0.028, 0.014, -0.002}, {0.112, 0.010, 0.006, -0.004}, {0.128, 0.001, 0.001, -0.005}},
                    24, (x, y, z) -> y > 0.095 ? 0x2A140C : mix(0xA8481A, 0xD8702A, noise(x * 90, y * 90, z * 90)), 0.03);
            lathe(k, e, new double[][]{{0.000, 0.026, 0.004, 0.0215}, {0.040, 0.021, 0.004, 0.0170}, {0.085, 0.007, 0.002, 0.0090}}, 18, mat(0xE8C4B4, 0.25, 90), 0.05);
            for (int i = 0; i < 14; i++) {
                double u = hash(i, s + 5, 4), x0 = (u - 0.5) * 0.040, y0 = 0.004 + 0.02 * hash(i, 3, s + 7);
                strand(k, e, x0, y0, 0.026, x0 * 0.7, y0 + 0.025, 0.033, x0 * 0.5, y0 + 0.045 + 0.02 * hash(i, 1, 1), 0.024, 0.005, 0xFFF2E2, 0xFFFFFF);
            }
        }
        // włosy: warstwa bazowa i setki pasm
        Paint under = (x, y, z) -> mix(0x7E3210, 0xB4521C, noise(x * 110, y * 18, z * 110));
        lathe(k, h, new double[][]{{-0.030, 0.050, 0.040, -0.072}, {0.010, 0.086, 0.070, -0.046}, {0.050, 0.101, 0.092, -0.036},
                {0.095, 0.092, 0.094, -0.024}, {0.126, 0.058, 0.064, -0.014}, {0.142, 0.004, 0.004, -0.012}}, 40, under, 0.06);
        double crownY = 0.140, crownZ = -0.012;
        for (int i = 0; i < 520; i++) {
            double a = hash(i, 21, 1) * Math.PI * 2, sx = Math.sin(a), cz = Math.cos(a), v = hash(i, 22, 2);
            boolean front = cz > 0.45;
            boolean side = !front && cz > -0.15;
            double ex, ey, ez, mx, my, mz;
            if (front) { // grzywka zaczesana na boki, nie zasłania oczu
                double dir = sx >= -0.15 ? 1 : -1;
                ex = dir * (0.055 + 0.052 * v); ey = 0.045 - 0.055 * v - 0.05 * Math.abs(sx); ez = 0.092 - 0.030 * v;
                mx = sx * 0.070; my = 0.135; mz = 0.135;
            } else {
                double len = side ? 0.20 + 0.10 * v : 0.24 + 0.10 * v;
                ex = sx * (0.115 + 0.03 * v); ey = -len; ez = cz * (0.095 + 0.02 * v) - 0.02;
                mx = sx * 0.165; my = 0.085; mz = cz * 0.165 - 0.01;
            }
            double t = hash(i, 23, 3);
            int root = mix(0x8A3612, 0xC4561C, t), tip = mix(0xD86A24, 0xF7A24C, t);
            double light = 0.74 + 0.34 * Math.max(0, cz * 0.5 - sx * 0.35 + 0.35);
            strand(k, h, sx * 0.012, crownY - 0.006 * v, crownZ + cz * 0.012, mx, my, mz, ex, ey, ez, 0.013,
                    KillGeo.shade(root, light), KillGeo.shade(tip, light));
        }
        // mała spinka
        ball(k, h, 0.083, 0.062, 0.066, 0.012, 0.012, 0.008, flat(0xE0B040), 0.9);
    }
}
