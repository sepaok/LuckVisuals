package pl.sepaok.luckvisuals.fx;

/**
 * Własne kształty neonowych kosmetyków. Jednostki: bloki, układ części modelu (y w dół, plecy w stronę +z).
 * Te same kształty rysują postać w grze i ikonki w menu.
 */
public final class NeonShapes {
    private NeonShapes() {}

    public interface Pen {
        void line(double x1, double y1, double z1, double x2, double y2, double z2, double width, int argb);
        void quad(double x1, double y1, double z1, double x2, double y2, double z2,
                  double x3, double y3, double z3, double x4, double y4, double z4, int argb);
    }

    /** Ustawienia jednego kosmetyku na klatkę. */
    public static final class Look {
        public int color = 0x9FD8FF;
        public boolean filled = true;
        public double glow = 0.7, time, motion = 1, walk, scale = 1;
        public int effect; // 0 stały, 1 płynący, 2 oddech

        /** Kolor z efektem; k = położenie wzdłuż kształtu 0..1. */
        int c(double alpha, double k) {
            int rgb = color;
            if (effect == 1) rgb = Fx3D.blend(rgb, 0xFFFFFF, Math.pow(0.5 + 0.5 * Math.sin(k * 6.283 - time * 4), 6) * 0.85);
            if (effect == 2) alpha *= 0.55 + 0.45 * Math.sin(time * 2.4);
            return ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | (rgb & 0xFFFFFF);
        }
    }

    private static final double W = 0.022;

    private static void neon(Pen p, Look l, double k, double x1, double y1, double z1, double x2, double y2, double z2) {
        p.line(x1, y1, z1, x2, y2, z2, W * l.scale, (Fx3D.blend(l.c(1, k), 0xFFFFFF, 0.55) & 0xFFFFFF) | (l.c(1, k) & 0xFF000000));
        if (l.glow > 0.01) p.line(x1, y1, z1, x2, y2, z2, W * 3.6 * l.scale, l.c(0.28 * l.glow, k));
    }

    private static void path(Pen p, Look l, boolean closed, double[][] pts) {
        int n = closed ? pts.length : pts.length - 1;
        for (int i = 0; i < n; i++) {
            double[] a = pts[i], b = pts[(i + 1) % pts.length];
            neon(p, l, i / (double) Math.max(1, n), a[0], a[1], a[2], b[0], b[1], b[2]);
        }
    }

    private static void tri(Pen p, double[] a, double[] b, double[] c, int argb) {
        p.quad(a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2], c[0], c[1], c[2], argb);
    }

    private static void fan(Pen p, Look l, double[][] pts, double alpha) {
        if (!l.filled) return;
        for (int i = 1; i < pts.length - 1; i++) tri(p, pts[0], pts[i], pts[i + 1], l.c(alpha, i / (double) pts.length));
    }

    private static void ring(Pen p, Look l, double cx, double cy, double cz, double rx, double rz, double tilt, int seg) {
        double[][] pts = new double[seg][];
        for (int i = 0; i < seg; i++) {
            double a = i * Math.PI * 2 / seg;
            pts[i] = new double[]{cx + Math.cos(a) * rx, cy + Math.sin(a) * tilt, cz + Math.sin(a) * rz};
        }
        path(p, l, true, pts);
    }

    // ───────── plecy ─────────
    private static double[] wing(double u, double v, int side, double angle, double scale) {
        u *= scale; v *= scale;
        return new double[]{side * (0.08 + u * Math.cos(angle)), 0.22 - v, 0.15 + u * Math.sin(angle)};
    }

    private static double[][] wings(double[][] uv, int side, double angle, double scale) {
        double[][] out = new double[uv.length][];
        for (int i = 0; i < uv.length; i++) out[i] = wing(uv[i][0], uv[i][1], side, angle, scale);
        return out;
    }

    private static final double[][] SERAPH = {{0, 0}, {0.18, 0.32}, {0.45, 0.55}, {0.80, 0.62}, {1.08, 0.52}, {1.06, 0.26}, {0.94, 0.04}, {0.80, -0.16}, {0.62, -0.32}, {0.42, -0.42}, {0.22, -0.40}, {0.08, -0.24}};
    private static final double[][] FLY_TOP = {{0, 0}, {0.22, 0.38}, {0.52, 0.62}, {0.82, 0.62}, {0.92, 0.42}, {0.80, 0.18}, {0.52, 0.04}, {0.24, 0.0}};
    private static final double[][] FLY_LOW = {{0, -0.04}, {0.34, -0.08}, {0.60, -0.22}, {0.62, -0.46}, {0.44, -0.60}, {0.22, -0.48}, {0.08, -0.26}};
    private static final double[][] DRAGON = {{0, 0.02}, {0.40, 0.52}, {1.14, 0.46}, {0.90, 0.14}, {0.92, -0.20}, {0.64, -0.06}, {0.56, -0.40}, {0.36, -0.14}, {0.14, -0.36}};

    public static void back(Pen p, int item, Look l) {
        double flap = Math.sin(l.time * 2.3 * Math.max(0.3, l.motion)) * 0.16 * l.motion + l.walk * 0.25;
        double angle = 0.34 + flap, s = l.scale;
        switch (item) {
            case 1 -> {
                for (int side = -1; side <= 1; side += 2) {
                    double[][] w = wings(SERAPH, side, angle, s);
                    fan(p, l, w, 0.20);
                    path(p, l, true, w);
                    for (int i = 3; i <= 9; i++) neon(p, l, i / 10.0, w[1][0], w[1][1], w[1][2], w[i][0], w[i][1], w[i][2]);
                }
            }
            case 2 -> {
                for (int side = -1; side <= 1; side += 2) {
                    for (double[][] shape : new double[][][]{FLY_TOP, FLY_LOW}) {
                        double[][] w = wings(shape, side, angle * 1.15, s);
                        fan(p, l, w, 0.24);
                        path(p, l, true, w);
                        double[] mid = w[w.length / 2];
                        neon(p, l, 0.5, w[0][0], w[0][1], w[0][2], mid[0], mid[1], mid[2]);
                    }
                }
            }
            case 3 -> {
                for (int side = -1; side <= 1; side += 2) {
                    double[][] w = wings(DRAGON, side, angle, s);
                    fan(p, l, w, 0.18);
                    path(p, l, true, w);
                    for (int i : new int[]{4, 6, 8}) neon(p, l, i / 9.0, w[1][0], w[1][1], w[1][2], w[i][0], w[i][1], w[i][2]);
                }
            }
            case 4 -> {
                for (int side = -1; side <= 1; side += 2)
                    for (int b = 0; b < 5; b++) {
                        double a = 0.95 - b * 0.38 + flap * 0.5, len = 0.95 - b * 0.09, c = Math.cos(a), n = Math.sin(a);
                        double[][] blade = {wing(0.16 * c, 0.16 * n, side, angle, s), wing(0.45 * c - 0.055 * n, 0.45 * n + 0.055 * c, side, angle, s),
                                wing(len * c, len * n, side, angle, s), wing(0.45 * c + 0.055 * n, 0.45 * n - 0.055 * c, side, angle, s)};
                        fan(p, l, blade, 0.35);
                        path(p, l, true, blade);
                    }
            }
            case 5 -> {
                double cy = 0.12, z = 0.24, spin = l.time * 0.6 * l.motion;
                for (double r : new double[]{0.40 * s, 0.52 * s}) {
                    double[][] pts = new double[28][];
                    for (int i = 0; i < 28; i++) pts[i] = new double[]{Math.cos(i * Math.PI / 14) * r, cy + Math.sin(i * Math.PI / 14) * r, z};
                    path(p, l, true, pts);
                }
                for (int i = 0; i < 12; i++) {
                    double a = spin + i * Math.PI / 6, c = Math.cos(a), n = Math.sin(a), out = (i % 2 == 0 ? 0.80 : 0.68) * s;
                    neon(p, l, i / 12.0, c * 0.55 * s, cy + n * 0.55 * s, z, c * out, cy + n * out, z);
                }
            }
            case 6 -> {
                int cols = 4, rows = 7;
                double[][][] g = new double[rows + 1][cols + 1][];
                for (int r = 0; r <= rows; r++) {
                    double t = r / (double) rows;
                    for (int c = 0; c <= cols; c++) {
                        double half = (0.23 + 0.09 * t) * s, x = -half + 2 * half * c / cols;
                        double wave = Math.sin(l.time * 3 - t * 4 + c * 0.7) * 0.05 * t * l.motion;
                        g[r][c] = new double[]{x, 0.02 + t * 0.98 * s, 0.15 + t * (0.10 + l.walk * 0.55) + wave};
                    }
                }
                for (int r = 0; r < rows; r++)
                    for (int c = 0; c < cols; c++)
                        if (l.filled) p.quad(g[r][c][0], g[r][c][1], g[r][c][2], g[r + 1][c][0], g[r + 1][c][1], g[r + 1][c][2],
                                g[r + 1][c + 1][0], g[r + 1][c + 1][1], g[r + 1][c + 1][2], g[r][c + 1][0], g[r][c + 1][1], g[r][c + 1][2], l.c(0.32, r / (double) rows));
                for (int r = 0; r < rows; r++) {
                    neon(p, l, r / (double) rows, g[r][0][0], g[r][0][1], g[r][0][2], g[r + 1][0][0], g[r + 1][0][1], g[r + 1][0][2]);
                    neon(p, l, r / (double) rows, g[r][cols][0], g[r][cols][1], g[r][cols][2], g[r + 1][cols][0], g[r + 1][cols][1], g[r + 1][cols][2]);
                }
                for (int c = 0; c < cols; c++) neon(p, l, c / 4.0, g[rows][c][0], g[rows][c][1], g[rows][c][2], g[rows][c + 1][0], g[rows][c + 1][1], g[rows][c + 1][2]);
            }
            case 7 -> {
                for (int side = -1; side <= 1; side += 2) {
                    double z = 0.19 + side * 0.015;
                    double[] tip = {side * 0.42 * s, 0.82 * s, z}, guard = {-side * 0.22 * s, -0.02, z}, pommel = {-side * 0.36 * s, -0.22 * s, z};
                    double nx = 0.055 * s, ny = side * 0.043 * s;
                    double[][] blade = {{guard[0] - nx * 0.7, guard[1] + ny * 0.7, z}, {tip[0], tip[1], z}, {guard[0] + nx * 0.7, guard[1] - ny * 0.7, z}};
                    fan(p, l, blade, 0.45);
                    path(p, l, true, blade);
                    neon(p, l, 0.2, guard[0] - nx * 2, guard[1] + ny * 2, z, guard[0] + nx * 2, guard[1] - ny * 2, z);
                    neon(p, l, 0.0, guard[0], guard[1], z, pommel[0], pommel[1], z);
                }
            }
            default -> {}
        }
    }

    // ───────── głowa (początek układu w szyi, głowa zajmuje y od -0.5 do 0) ─────────
    public static void head(Pen p, int item, Look l) {
        double s = l.scale;
        switch (item) {
            case 1 -> {
                double h = 0.23 * s, y = -0.56;
                double[][] base = new double[16][], top = new double[16][];
                double[][] corners = {{-h, -h}, {h, -h}, {h, h}, {-h, h}};
                for (int i = 0; i < 16; i++) {
                    double[] a = corners[i / 4], b = corners[(i / 4 + 1) % 4];
                    double t = (i % 4) / 4.0;
                    base[i] = new double[]{a[0] + (b[0] - a[0]) * t, y, a[1] + (b[1] - a[1]) * t};
                    double up = i % 4 == 0 ? 0.20 : i % 4 == 2 ? 0.15 : 0.07;
                    top[i] = new double[]{base[i][0], y - up * s, base[i][2]};
                }
                for (int i = 0; i < 16; i++) {
                    int j = (i + 1) % 16;
                    if (l.filled) p.quad(base[i][0], base[i][1], base[i][2], base[j][0], base[j][1], base[j][2], top[j][0], top[j][1], top[j][2], top[i][0], top[i][1], top[i][2], l.c(0.35, i / 16.0));
                }
                path(p, l, true, base);
                path(p, l, true, top);
            }
            case 2 -> {
                double y = -0.76 + Math.sin(l.time * 2) * 0.025 * l.motion;
                ring(p, l, 0, y, 0, 0.30 * s, 0.30 * s, 0, 28);
                ring(p, l, 0, y, 0, 0.22 * s, 0.22 * s, 0, 24);
            }
            case 3 -> {
                for (int side = -1; side <= 1; side += 2) {
                    double[][] horn = {{side * 0.18, -0.48, -0.10}, {side * 0.32 * s, -0.62, -0.12}, {side * 0.38 * s, -0.78, -0.16}, {side * 0.32 * s, -0.92 * s, -0.24}};
                    path(p, l, false, horn);
                    double[] inner = {side * 0.14, -0.50, 0.02};
                    path(p, l, false, new double[][]{inner, {side * 0.27 * s, -0.66, -0.04}, horn[3]});
                    if (l.filled) {
                        tri(p, horn[0], horn[1], inner, l.c(0.45, 0.2));
                        tri(p, horn[1], horn[2], inner, l.c(0.45, 0.5));
                        tri(p, horn[2], horn[3], inner, l.c(0.45, 0.8));
                    }
                }
            }
            case 4 -> {
                double[] apex = {0, -0.86 * s, 0};
                int seg = 16;
                double[][] rim = new double[seg][];
                for (int i = 0; i < seg; i++) rim[i] = new double[]{Math.cos(i * Math.PI * 2 / seg) * 0.46 * s, -0.50, Math.sin(i * Math.PI * 2 / seg) * 0.46 * s};
                for (int i = 0; i < seg; i++) {
                    if (l.filled) tri(p, apex, rim[i], rim[(i + 1) % seg], l.c(0.22, i / (double) seg));
                    if (i % 2 == 0) neon(p, l, i / (double) seg, apex[0], apex[1], apex[2], rim[i][0], rim[i][1], rim[i][2]);
                }
                path(p, l, true, rim);
            }
            case 5 -> iceHorns(p, fixed(l, 0x8FE4FF));
            case 6 -> fireHorns(p, fixed(l, 0xFF6A1A));
            case 7 -> { // korona z lewitujących kryształów
                for (int i = 0; i < 7; i++) {
                    double a = i * Math.PI * 2 / 7 + l.time * 0.5 * l.motion;
                    double y = -0.70 + Math.sin(l.time * 2 + i * 1.3) * 0.03 * l.motion, r = 0.34 * s;
                    crystal(p, l, Math.cos(a) * r, y, Math.sin(a) * r, 0, -(i % 2 == 0 ? 0.20 : 0.13) * s, 0, 0.04 * s, i / 7.0);
                }
            }
            case 8 -> { // dwa przechylone pierścienie z runami
                double y = -0.72;
                for (int j = 0; j < 2; j++) {
                    double r = (j == 0 ? 0.36 : 0.27) * s, tilt = j == 0 ? 0.07 : -0.07, spin = l.time * (j == 0 ? 0.9 : -1.4) * l.motion;
                    ring(p, l, 0, y, 0, r, r, tilt, 32);
                    for (int i = 0; i < 6; i++) {
                        double a = spin + i * Math.PI / 3, x = Math.cos(a) * r, z = Math.sin(a) * r, yy = y + Math.sin(a) * tilt;
                        neon(p, l, i / 6.0, x, yy - 0.045, z, x, yy + 0.045, z);
                        neon(p, l, i / 6.0, x * 1.1, yy - 0.015 * (i % 3), z * 1.1, x, yy + 0.03, z);
                    }
                }
            }
            case 9 -> { // wianek z czterolistnych koniczynek
                ring(p, l, 0, -0.56, 0, 0.29 * s, 0.29 * s, 0, 32);
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3 + 0.5, cx = Math.cos(a) * 0.29 * s, cz = Math.sin(a) * 0.29 * s, cy = -0.62;
                    double tx = -Math.sin(a), tz = Math.cos(a), k = 0.065 * s * (1 + 0.08 * Math.sin(l.time * 3 + i) * l.motion);
                    for (int leaf = 0; leaf < 4; leaf++) {
                        double d = Math.PI / 4 + leaf * Math.PI / 2;
                        double[][] pts = {leafPoint(cx, cy, cz, tx, tz, d, 0, 0), leafPoint(cx, cy, cz, tx, tz, d, k, k * 0.62),
                                leafPoint(cx, cy, cz, tx, tz, d, k * 0.78, 0), leafPoint(cx, cy, cz, tx, tz, d, k, -k * 0.62)};
                        fan(p, l, pts, 0.55);
                        path(p, l, true, pts);
                    }
                }
            }
            default -> {}
        }
    }

    private static double[] leafPoint(double cx, double cy, double cz, double tx, double tz, double dir, double along, double side) {
        double u = Math.cos(dir) * along - Math.sin(dir) * side, v = Math.sin(dir) * along + Math.cos(dir) * side;
        return new double[]{cx + tx * u, cy - v, cz + tz * u};
    }

    /** Ten sam wygląd, ale ze stałym kolorem (lód ma być błękitny, ogień pomarańczowy). */
    private static Look fixed(Look a, int color) {
        Look l = new Look();
        l.color = color; l.filled = a.filled; l.glow = a.glow; l.time = a.time; l.motion = a.motion;
        l.walk = a.walk; l.scale = a.scale; l.effect = a.effect;
        return l;
    }

    /** Ostrosłupowy kryształ: podstawa (x,y,z), wektor czubka i szerokość. */
    private static void crystal(Pen p, Look l, double x, double y, double z, double dx, double dy, double dz, double w, double k) {
        double[] tip = {x + dx, y + dy, z + dz}, low = {x - dx * 0.25, y - dy * 0.25, z - dz * 0.25};
        double[][] mid = {{x + w, y, z}, {x, y, z + w}, {x - w, y, z}, {x, y, z - w}};
        for (int i = 0; i < 4; i++) {
            double[] a = mid[i], b = mid[(i + 1) % 4];
            if (l.filled) {
                tri(p, a, b, tip, l.c(i % 2 == 0 ? 0.75 : 0.5, k));
                tri(p, a, b, low, l.c(0.4, k));
            }
            p.line(a[0], a[1], a[2], tip[0], tip[1], tip[2], 0.007, 0xC0FFFFFF);
        }
        p.line(x, y, z, tip[0], tip[1], tip[2], w * 2.4, l.c(0.16 * l.glow, k));
    }

    /** Lodowe rogi: pęk kryształów rosnący od skroni w górę i do tyłu. */
    private static void iceHorns(Pen p, Look l) {
        double s = l.scale;
        for (int side = -1; side <= 1; side += 2) {
            crystal(p, l, side * 0.20, -0.48, -0.06, side * 0.20 * s, -0.34 * s, 0.10 * s, 0.065 * s, 0.1);
            crystal(p, l, side * 0.26, -0.40, 0.04, side * 0.26 * s, -0.18 * s, 0.16 * s, 0.050 * s, 0.4);
            crystal(p, l, side * 0.12, -0.50, -0.14, side * 0.07 * s, -0.22 * s, -0.02, 0.038 * s, 0.7);
            crystal(p, l, side * 0.27, -0.30, 0.12, side * 0.17 * s, -0.04 * s, 0.17 * s, 0.032 * s, 0.9);
            for (int i = 0; i < 3; i++) { // opadający śnieg
                double f = (l.time * 0.35 * l.motion + i / 3.0 + side * 0.17 + 1) % 1.0;
                double x = side * (0.34 + i * 0.06), y = -0.72 + f * 0.55, z = -0.05 + i * 0.09;
                p.line(x, y, z, x, y + 0.02, z, 0.02, l.c(1 - f, 0));
            }
        }
    }

    /** Ogniste rogi: zakręcone, ciemne u nasady, z żarzącymi się pierścieniami i płomykami. */
    private static void fireHorns(Pen p, Look l) {
        double s = l.scale;
        int n = 12;
        for (int side = -1; side <= 1; side += 2) {
            double[][] spine = new double[n + 1][];
            for (int i = 0; i <= n; i++) {
                double t = i / (double) n;
                spine[i] = new double[]{side * (0.19 + Math.sin(t * 2.6) * 0.22 * s), -0.46 - (t * t * 0.46 + t * 0.06) * s, -0.04 + Math.sin(t * 3.14) * 0.20 * s - t * 0.12 * s};
            }
            for (int i = 0; i < n; i++) {
                double t = i / (double) n, w = 0.11 * s * (1 - t) + 0.014;
                double[] a = spine[i], b = spine[i + 1];
                int col = Fx3D.blend(0x3A0C06, l.color, Math.pow(t, 1.3));
                col = Fx3D.blend(col, 0xFFE27A, Math.max(0, (t - 0.7) / 0.3));
                p.line(a[0], a[1], a[2], b[0], b[1], b[2], w, 0xFF000000 | col);
                if (i % 3 == 1) p.line(a[0], a[1], a[2], (a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2, w * 1.18, l.c(0.85, t));
                p.line(a[0], a[1], a[2], b[0], b[1], b[2], w * 2.2, l.c(0.14 * l.glow, t));
            }
            for (int i = 0; i < 5; i++) {
                double[] a = spine[4 + i * 2];
                double f = (l.time * 1.6 * Math.max(0.3, l.motion) + i * 0.37) % 1.0;
                double x = a[0] + Math.sin(l.time * 9 + i) * 0.02, y = a[1] - 0.04 - f * 0.18;
                p.line(x, y + 0.06, a[2], x, y, a[2], 0.05 * (1 - f) + 0.008, l.c(0.8 * (1 - f), f));
                p.line(x, y + 0.04, a[2], x, y + 0.01, a[2], 0.025 * (1 - f), ((int) (220 * (1 - f)) << 24) | 0xFFD060);
            }
        }
    }

    public static void face(Pen p, int item, Look l) {
        double h = 0.272;
        if (item == 1 || item == 2) {
            double y1 = item == 1 ? -0.29 : -0.42, y2 = item == 1 ? -0.19 : -0.36;
            double[][] around = item == 1 ? new double[][]{{-h, -0.05}, {-h, -h}, {h, -h}, {h, -0.05}}
                    : new double[][]{{-h, h}, {-h, -h}, {h, -h}, {h, h}, {-h, h}};
            for (int i = 0; i < around.length - 1; i++) {
                double[] a = around[i], b = around[i + 1];
                if (l.filled) p.quad(a[0], y1, a[1], b[0], y1, b[1], b[0], y2, b[1], a[0], y2, a[1], l.c(0.45, i / 4.0));
                neon(p, l, i / 4.0, a[0], y1, a[1], b[0], y1, b[1]);
                neon(p, l, i / 4.0, a[0], y2, a[1], b[0], y2, b[1]);
            }
        }
    }

    // ───────── ręce i nogi (side -1 = prawa strona postaci, +1 = lewa) ─────────
    public static void arm(Pen p, int item, int side, Look l) {
        double cx = side * 0.0625;
        if (item == 1) {
            double spin = Math.sin(l.time * 2.2 + side) * 0.03 * l.motion;
            ring(p, l, cx, 0.44 + spin, 0, 0.19 * l.scale, 0.19 * l.scale, 0, 20);
            ring(p, l, cx, 0.54 - spin, 0, 0.17 * l.scale, 0.17 * l.scale, 0, 20);
        } else if (item == 2) {
            for (int i = -1; i <= 1; i++) {
                double x = cx + i * 0.07;
                path(p, l, false, new double[][]{{x, 0.60, -0.10}, {x, 0.78 * l.scale + 0.02, -0.16}, {x, 0.90 * l.scale, -0.27}});
            }
        }
    }

    private static void box(Pen p, Look l, double x1, double y1, double z1, double x2, double y2, double z2, double alpha) {
        double[][] c = {{x1, y1, z1}, {x2, y1, z1}, {x2, y1, z2}, {x1, y1, z2}, {x1, y2, z1}, {x2, y2, z1}, {x2, y2, z2}, {x1, y2, z2}};
        int[][] faces = {{0, 1, 5, 4}, {1, 2, 6, 5}, {2, 3, 7, 6}, {3, 0, 4, 7}, {0, 1, 2, 3}};
        if (l.filled) for (int i = 0; i < faces.length; i++) {
            double[] a = c[faces[i][0]], b = c[faces[i][1]], d = c[faces[i][2]], e = c[faces[i][3]];
            p.quad(a[0], a[1], a[2], b[0], b[1], b[2], d[0], d[1], d[2], e[0], e[1], e[2], l.c(alpha, i / 5.0));
        }
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            neon(p, l, i / 4.0, c[i][0], c[i][1], c[i][2], c[j][0], c[j][1], c[j][2]);
            neon(p, l, i / 4.0, c[i + 4][0], c[i + 4][1], c[i + 4][2], c[j + 4][0], c[j + 4][1], c[j + 4][2]);
            neon(p, l, i / 4.0, c[i][0], c[i][1], c[i][2], c[i + 4][0], c[i + 4][1], c[i + 4][2]);
        }
    }

    public static void leg(Pen p, int item, int side, Look l) {
        if (item == 1 || item == 3) {
            box(p, l, -0.14, 0.60, -0.21, 0.14, 0.76, 0.14, 0.32);
            neon(p, l, 0.3, -0.14, 0.71, -0.212, 0.14, 0.71, -0.212);
            neon(p, l, 0.6, -0.07, 0.601, -0.19, 0.07, 0.601, -0.12);
            neon(p, l, 0.8, 0.07, 0.601, -0.19, -0.07, 0.601, -0.12);
            if (item == 3) {
                double x = side * 0.145, f = Math.sin(l.time * 6) * 0.04 * l.motion;
                for (int i = 0; i < 3; i++) {
                    double[] a = {x, 0.66 + i * 0.02, -0.02}, b = {x + side * (0.22 - i * 0.04), 0.50 + i * 0.09 - f, 0.20 + i * 0.02};
                    neon(p, l, i / 3.0, a[0], a[1], a[2], b[0], b[1], b[2]);
                    if (l.filled) tri(p, a, b, new double[]{x, 0.70 + i * 0.02, 0.08}, l.c(0.28, i / 3.0));
                }
            }
        } else if (item == 2) {
            double bob = Math.sin(l.time * 2.5 + side) * 0.03 * l.motion;
            ring(p, l, 0, 0.62 + bob, 0, 0.20 * l.scale, 0.20 * l.scale, 0, 20);
            ring(p, l, 0, 0.72 - bob, 0, 0.23 * l.scale, 0.23 * l.scale, 0, 20);
        }
    }

    // ───────── aury (układ całego modelu: szyja w 0, stopy w 1.5) ─────────
    public static void aura(Pen p, int item, Look l) {
        double s = l.scale, t = l.time * l.motion;
        if (item == 1) {
            for (int i = 0; i < 2; i++) {
                double tilt = (i == 0 ? 0.32 : -0.32);
                ring(p, l, 0, 0.45, 0, 0.72 * s, 0.72 * s, tilt, 40);
                double a = t * (i == 0 ? 2.2 : -1.8), x = Math.cos(a) * 0.72 * s, y = 0.45 + Math.sin(a) * tilt, z = Math.sin(a) * 0.72 * s;
                p.line(x, y - 0.05, z, x, y + 0.05, z, 0.10, l.c(1, 0));
            }
        } else if (item == 2) {
            double px = 0, py = 0, pz = 0;
            for (int i = 0; i <= 26; i++) {
                double a = t * 2.4 - i * 0.085, x = Math.cos(a) * 0.55 * s, z = Math.sin(a) * 0.55 * s, y = -0.62 + Math.sin(a * 2) * 0.12;
                if (i > 0) {
                    double fade = 1 - i / 27.0;
                    p.line(px, py, pz, x, y, z, 0.13 * fade * s, l.c(0.75 * fade, i / 26.0));
                    p.line(px, py, pz, x, y, z, 0.30 * fade * s, l.c(0.18 * fade * l.glow, i / 26.0));
                    if (i < 4) p.line(px, py, pz, x, y, z, 0.08 * s, 0xF0FFFFFF);
                }
                px = x; py = y; pz = z;
            }
        } else if (item == 3) {
            ring(p, l, 0, 1.47, 0, 0.55 * s, 0.55 * s, 0, 36);
            ring(p, l, 0, 1.47, 0, 0.72 * s, 0.72 * s, 0, 44);
            for (int i = 0; i < 8; i++) {
                double a = t * 0.8 + i * Math.PI / 4;
                neon(p, l, i / 8.0, Math.cos(a) * 0.55 * s, 1.47, Math.sin(a) * 0.55 * s, Math.cos(a + 0.25) * 0.72 * s, 1.47, Math.sin(a + 0.25) * 0.72 * s);
            }
        }
    }
}
