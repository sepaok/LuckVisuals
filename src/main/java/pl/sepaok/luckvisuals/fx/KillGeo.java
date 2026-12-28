package pl.sepaok.luckvisuals.fx;

import java.util.Random;

/**
 * Geometria animacji zabójstw, bez zależności od gry.
 * Układ lokalny: początek w miejscu zabójstwa, x w prawo, y w górę, z w stronę kamery.
 */
public final class KillGeo {
    public static final int SOLID = 0, GLOW = 1, SKIN = 2;

    public interface Sink {
        /** xyz = 4 wierzchołki, argb = 4 kolory, uv = 4 pary (tylko dla SKIN). */
        void quad(int layer, double[] xyz, int[] argb, double[] uv);
    }

    /** Ciało ofiary do animacji łamania. */
    public record Body(double height, boolean textured, int texHeight, boolean skeleton) {}

    private final Sink out;
    public KillGeo(Sink out) { this.out = out; }

    private static double clamp(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    private static double smooth(double v) { v = clamp(v); return v * v * (3 - 2 * v); }
    private static int argb(int rgb, double a) { return ((int) (clamp(a) * 255) << 24) | (rgb & 0xFFFFFF); }

    private static int shade(int rgb, double k) {
        int r = (int) Math.min(255, ((rgb >> 16) & 255) * k), g = (int) Math.min(255, ((rgb >> 8) & 255) * k), b = (int) Math.min(255, (rgb & 255) * k);
        return r << 16 | g << 8 | b;
    }

    private static int mix(int a, int b, double t) {
        t = clamp(t);
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t),
                bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }

    // ───────── przekształcenie ─────────
    static final class Xf {
        final double[] m; // 3x4
        private Xf(double[] m) { this.m = m; }
        static Xf id() { return new Xf(new double[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0}); }
        private Xf mul(double[] b) {
            double[] r = new double[12];
            for (int i = 0; i < 3; i++)
                for (int j = 0; j < 4; j++)
                    r[i * 4 + j] = m[i * 4] * b[j] + m[i * 4 + 1] * b[4 + j] + m[i * 4 + 2] * b[8 + j] + (j == 3 ? m[i * 4 + 3] : 0);
            return new Xf(r);
        }
        Xf t(double x, double y, double z) { return mul(new double[]{1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z}); }
        Xf s(double k) { return mul(new double[]{k, 0, 0, 0, 0, k, 0, 0, 0, 0, k, 0}); }
        Xf rx(double a) { double c = Math.cos(a), s = Math.sin(a); return mul(new double[]{1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0}); }
        Xf ry(double a) { double c = Math.cos(a), s = Math.sin(a); return mul(new double[]{c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0}); }
        Xf rz(double a) { double c = Math.cos(a), s = Math.sin(a); return mul(new double[]{c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0}); }
        void put(double[] to, int at, double x, double y, double z) {
            for (int i = 0; i < 3; i++) to[at + i] = m[i * 4] * x + m[i * 4 + 1] * y + m[i * 4 + 2] * z + m[i * 4 + 3];
        }
    }

    private void quad(int layer, Xf f, double[] p, int c0, int c1, int c2, int c3) {
        double[] w = new double[12];
        for (int i = 0; i < 4; i++) f.put(w, i * 3, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]);
        out.quad(layer, w, new int[]{c0, c1, c2, c3}, null);
    }

    private void flat(int layer, Xf f, int c, double... p) {
        if (p.length == 9) p = new double[]{p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7], p[8], p[6], p[7], p[8]};
        quad(layer, f, p, c, c, c, c);
    }

    /** Prostopadłościan z zapieczonym cieniowaniem. */
    private void box(int layer, Xf f, double x0, double y0, double z0, double x1, double y1, double z1, int rgb, double a) {
        flat(layer, f, argb(rgb, a), x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        flat(layer, f, argb(shade(rgb, 0.62), a), x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        flat(layer, f, argb(shade(rgb, 0.78), a), x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        flat(layer, f, argb(shade(rgb, 0.78), a), x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        flat(layer, f, argb(shade(rgb, 1.15), a), x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        flat(layer, f, argb(shade(rgb, 0.5), a), x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
    }

    /** Pierścień w płaszczyźnie XY (tarcza zwrócona w +z), kolor od środka do brzegu. */
    private void annulus(int layer, Xf f, double r0, double r1, double z, int c0, int c1, int seg, double from, double to) {
        for (int i = 0; i < seg; i++) {
            double a = from + (to - from) * i / seg, b = from + (to - from) * (i + 1) / seg;
            quad(layer, f, new double[]{Math.cos(a) * r0, Math.sin(a) * r0, z, Math.cos(a) * r1, Math.sin(a) * r1, z,
                    Math.cos(b) * r1, Math.sin(b) * r1, z, Math.cos(b) * r0, Math.sin(b) * r0, z}, c0, c1, c1, c0);
        }
    }

    /** Ta sama rzecz położona na ziemi. */
    private void ground(int layer, double r0, double r1, double y, int c0, int c1) {
        annulus(layer, Xf.id().t(0, y, 0).rx(-Math.PI / 2), r0, r1, 0, c0, c1, 40, 0, Math.PI * 2);
    }

    /** Linia jako dwie skrzyżowane wstążki. */
    private void line(int layer, Xf f, double x1, double y1, double z1, double x2, double y2, double z2, double w, int c) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-5) return;
        dx /= len; dy /= len; dz /= len;
        double ax, ay, az;
        if (Math.abs(dz) < 0.9) { ax = dy; ay = -dx; az = 0; } else { ax = 0; ay = dz; az = -dy; }
        double al = Math.sqrt(ax * ax + ay * ay + az * az);
        ax /= al; ay /= al; az /= al;
        double bx = dy * az - dz * ay, by = dz * ax - dx * az, bz = dx * ay - dy * ax, h = w / 2;
        for (double[] o : new double[][]{{ax * h, ay * h, az * h}, {bx * h, by * h, bz * h}})
            flat(layer, f, c, x1 - o[0], y1 - o[1], z1 - o[2], x1 + o[0], y1 + o[1], z1 + o[2], x2 + o[0], y2 + o[1], z2 + o[2], x2 - o[0], y2 - o[1], z2 - o[2]);
    }

    // ───────── bitcoin ─────────
    private static final double[][] BARS = {{-0.30, -0.46, -0.12, 0.46}, {-0.40, 0.30, 0.22, 0.46}, {-0.40, -0.46, 0.26, -0.30}, {-0.20, -0.07, 0.16, 0.08},
            {0.14, 0.06, 0.32, 0.34}, {0.20, -0.34, 0.38, -0.05}, {-0.20, 0.46, -0.08, 0.64}, {0.04, 0.46, 0.16, 0.64},
            {-0.20, -0.64, -0.08, -0.46}, {0.04, -0.64, 0.16, -0.46}};

    public void bitcoin(double t, double sc, long seed) {
        double r = 1.45 * sc, th = 0.18 * sc, fall = clamp(t / 0.45), sink = smooth((t - 2.6) / 0.5) * r * 1.9;
        // stoi na sztorc przodem do kamery, lekko odchylona i wbita w ziemię
        Xf f = Xf.id().t(0, 0.82 * r + (1 - fall * fall) * 16 - sink, 0).ry((1 - fall) * (1 - fall) * 9).rx(-0.16);
        int seg = 36;
        for (int i = 0; i < seg; i++) {
            double a = i * Math.PI * 2 / seg, b = (i + 1) * Math.PI * 2 / seg;
            flat(SOLID, f, argb(shade(0xC9800F, 0.75 + 0.3 * Math.sin(a + 0.7) + (i % 2) * 0.12), 1),
                    Math.cos(a) * r, Math.sin(a) * r, th, Math.cos(b) * r, Math.sin(b) * r, th, Math.cos(b) * r, Math.sin(b) * r, -th, Math.cos(a) * r, Math.sin(a) * r, -th);
        }
        for (int side = 0; side < 2; side++) {
            Xf s = side == 0 ? f : f.ry(Math.PI);
            annulus(SOLID, s, 0, r * 0.82, th, argb(0xF7931A, 1), argb(0xE57F0C, 1), seg, 0, Math.PI * 2);
            annulus(SOLID, s, r * 0.82, r * 0.89, th, argb(0xA85F08, 1), argb(0xA85F08, 1), seg, 0, Math.PI * 2);
            annulus(SOLID, s, r * 0.89, r, th, argb(0xFFD46A, 1), argb(0xF2A52A, 1), seg, 0, Math.PI * 2);
            Xf sign = s.rz(-0.22); // znak pochylony jak w logo
            for (double[] k : BARS) // ciemny obrys, potem biały znak (większy odstęp, żeby nic nie migało)
                box(SOLID, sign, (k[0] - 0.05) * r, (k[1] - 0.05) * r, th, (k[2] + 0.05) * r, (k[3] + 0.05) * r, th + 0.03 * sc, 0x6E3A00, 1);
            for (double[] k : BARS)
                box(SOLID, sign, k[0] * r, k[1] * r, th, k[2] * r, k[3] * r, th + 0.10 * sc, 0xFFFDF4, 1);
        }
        if (fall < 1) return;
        double k = t - 0.45;
        if (k < 0.8) ground(GLOW, r + k * 6 * sc, r + k * 7.5 * sc, 0.06, argb(0xFFE7A8, 0), argb(0xFFE7A8, 0.8 * (1 - k / 0.8)));
        double fade = clamp((3.1 - t) / 0.4);
        Random rr = new Random(seed);
        for (int i = 0; i < 14; i++) { // pęknięcia
            double a = i * Math.PI / 7 + rr.nextDouble() * 0.3, len = r + 0.8 + rr.nextDouble() * 2.0 * sc;
            double mid = a + (rr.nextDouble() - 0.5) * 0.35, m = r * 0.8 + (len - r * 0.8) * 0.55;
            line(GLOW, Xf.id(), Math.cos(a) * r * 0.5, 0.03, Math.sin(a) * r * 0.5, Math.cos(mid) * m, 0.03, Math.sin(mid) * m, 0.11, argb(0x17100A, 0.85 * fade));
            line(GLOW, Xf.id(), Math.cos(mid) * m, 0.03, Math.sin(mid) * m, Math.cos(a) * len, 0.03, Math.sin(a) * len, 0.06, argb(0x17100A, 0.85 * fade));
        }
        for (int i = 0; i < 26; i++) { // odłamki
            double a = rr.nextDouble() * Math.PI * 2, speed = 2 + rr.nextDouble() * 4, up = 3 + rr.nextDouble() * 4, s = 0.05 + rr.nextDouble() * 0.09;
            double y = up * k - 6 * k * k;
            if (y < 0) continue;
            double d = r * 0.7 + speed * k;
            box(SOLID, Xf.id().t(Math.cos(a) * d, y, Math.sin(a) * d).rx(k * 9 + i).ry(i), -s, -s, -s, s, s, s, i % 3 == 0 ? 0xF7A81B : 0x6B5338, 1);
        }
    }

    // ───────── UFO ─────────
    public void ufo(double t, double sc) {
        double in = clamp(t / 0.3), leave = clamp((t - 1.25) / 0.6);
        double y = 4.6 + (1 - in) * (1 - in) * 10 + leave * leave * leave * 30, x = leave * leave * 10;
        double[][] prof = {{0.02, -0.28, 0x35404C}, {0.9, -0.22, 0x5B6B7A}, {1.7, 0.02, 0xB9CBD9}, {0.8, 0.26, 0x8FA3B5}, {0.62, 0.34, 0x66F2E0}, {0.42, 0.66, 0x9CFFF2}, {0.02, 0.80, 0xE8FFFC}};
        int seg = 26;
        Xf f = Xf.id().t(x, y, 0);
        for (int j = 0; j + 1 < prof.length; j++)
            for (int i = 0; i < seg; i++) {
                double a = i * Math.PI * 2 / seg, b = (i + 1) * Math.PI * 2 / seg;
                double r0 = prof[j][0] * sc, r1 = prof[j + 1][0] * sc, y0 = prof[j][1] * sc, y1 = prof[j + 1][1] * sc;
                flat(SOLID, f, argb(shade((int) prof[j + 1][2], 0.8 + 0.22 * Math.sin(a + 0.6)), 1),
                        Math.cos(a) * r0, y0, Math.sin(a) * r0, Math.cos(b) * r0, y0, Math.sin(b) * r0,
                        Math.cos(b) * r1, y1, Math.sin(b) * r1, Math.cos(a) * r1, y1, Math.sin(a) * r1);
            }
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5 + t * 3, r = 1.62 * sc, s = 0.08 * sc;
            double px = Math.cos(a) * r, pz = Math.sin(a) * r;
            box(SOLID, f, px - s, -0.07, pz - s, px + s, 0.09, pz + s, (i + (int) (t * 8)) % 2 == 0 ? 0x5CFF9A : 0xFF5CD0, 1);
        }
        double on = clamp((t - 0.25) / 0.15) * (1 - clamp((t - 1.1) / 0.15));
        if (on <= 0.01) return;
        for (int i = 0; i < seg; i++) {
            double a = i * Math.PI * 2 / seg, b = (i + 1) * Math.PI * 2 / seg, top = 0.55 * sc, bot = 1.4 * sc;
            int hi = argb(0x7DFFE9, 0.34 * on), lo = argb(0x7DFFE9, 0.04 * on);
            quad(GLOW, Xf.id(), new double[]{Math.cos(a) * top, y - 0.25, Math.sin(a) * top, Math.cos(b) * top, y - 0.25, Math.sin(b) * top,
                    Math.cos(b) * bot, 0.02, Math.sin(b) * bot, Math.cos(a) * bot, 0.02, Math.sin(a) * bot}, hi, hi, lo, lo);
        }
        for (int i = 0; i < 3; i++) {
            double k = (t * 1.4 + i / 3.0) % 1.0, r = (1.4 - 0.85 * k) * sc;
            ground(GLOW, r - 0.04, r + 0.04, k * y, argb(0xC8FFF6, 0.7 * on), argb(0xC8FFF6, 0.7 * on));
        }
    }

    // ───────── czarna dziura ─────────
    public static final double HOLE_Y = 1.6;

    /** elev = kąt, pod jakim kamera patrzy z góry na dziurę. */
    public void blackHole(double t, double sc, double elev, long seed) {
        double grow = smooth(t / 0.35), collapse = clamp((t - 1.5) / 0.22);
        double k = grow * (1 - collapse), r = 0.62 * sc * k;
        Xf f = Xf.id().t(0, HOLE_Y, 0).rx(-elev);
        Xf tilt = f.rz(0.16);
        if (r > 0.02) {
            double pulse = 1 + 0.05 * Math.sin(t * 9);
            annulus(GLOW, f, r, r * 2.1 * pulse, -0.05, argb(0x9A55FF, 0.55), argb(0x5A1FD0, 0), 48, 0, Math.PI * 2);
            annulus(GLOW, f, r * 2.1 * pulse, r * 3.6, -0.06, argb(0x5A1FD0, 0), argb(0x2A0A66, 0), 48, 0, Math.PI * 2);
            // światło zagięte nad i pod horyzontem
            annulus(GLOW, f, r * 1.12, r * 1.34, 0.012, argb(0xFFD9A0, 0.95), argb(0xFF8A30, 0.8), 32, 0, Math.PI);
            annulus(GLOW, f, r * 1.34, r * 1.75, 0.012, argb(0xFF8A30, 0.8), argb(0x8A2CFF, 0), 32, 0, Math.PI);
            annulus(GLOW, f, r * 1.12, r * 1.34, 0.012, argb(0xFFB060, 0.55), argb(0x8A2CFF, 0), 32, Math.PI, Math.PI * 2);
            // czarne jądro zapisuje głębię, więc tył dysku chowa się za nim, a przód go przecina
            annulus(SOLID, f, 0, r, 0, 0xFF000000, 0xFF000000, 48, 0, Math.PI * 2);
            annulus(GLOW, f, r, r * 1.07, 0.015, argb(0xFFFFFF, 1), argb(0xFFC978, 0.9), 48, 0, Math.PI * 2);
            double[] radii = {1.25, 1.6, 2.15, 2.8, 3.5};
            int[] cols = {0xFFF6E0, 0xFFC465, 0xFF6A2A, 0xB438D8, 0x4A18C0};
            double[] alpha = {0.0, 0.95, 0.75, 0.45, 0.0};
            int seg = 64;
            for (int j = 0; j + 1 < radii.length; j++)
                for (int i = 0; i < seg; i++) {
                    double a = i * Math.PI * 2 / seg, b = (i + 1) * Math.PI * 2 / seg;
                    double sa = 0.72 + 0.28 * Math.sin(a * 3 - t * 8 + j * 1.7), sb = 0.72 + 0.28 * Math.sin(b * 3 - t * 8 + j * 1.7);
                    double sa1 = 0.72 + 0.28 * Math.sin(a * 3 - t * 8 + (j + 1) * 1.7), sb1 = 0.72 + 0.28 * Math.sin(b * 3 - t * 8 + (j + 1) * 1.7);
                    double r0 = radii[j] * r, r1 = radii[j + 1] * r;
                    quad(GLOW, tilt, new double[]{Math.cos(a) * r0, Math.sin(a) * r0 * 0.24, -Math.sin(a) * r0 * 0.9,
                                    Math.cos(a) * r1, Math.sin(a) * r1 * 0.24, -Math.sin(a) * r1 * 0.9,
                                    Math.cos(b) * r1, Math.sin(b) * r1 * 0.24, -Math.sin(b) * r1 * 0.9,
                                    Math.cos(b) * r0, Math.sin(b) * r0 * 0.24, -Math.sin(b) * r0 * 0.9},
                            argb(cols[j], alpha[j] * sa), argb(cols[j + 1], alpha[j + 1] * sa1), argb(cols[j + 1], alpha[j + 1] * sb1), argb(cols[j], alpha[j] * sb));
                }
        }
        Random rr = new Random(seed);
        for (int i = 0; i < 46; i++) { // drobiny wciągane po spirali
            double orbit = (1.4 + rr.nextDouble() * 2.2) * sc, ph = rr.nextDouble() * Math.PI * 2;
            double life = (t * (0.7 + rr.nextDouble() * 0.5) + rr.nextDouble()) % 1.0;
            double rad = orbit * (1 - life * 0.75) * k, a = ph + life * life * 7 + t * 2;
            if (rad < 0.05) continue;
            double a0 = a - 0.45, rad0 = rad * 1.12;
            line(GLOW, tilt, Math.cos(a0) * rad0, Math.sin(a0) * rad0 * 0.24, -Math.sin(a0) * rad0 * 0.9,
                    Math.cos(a) * rad, Math.sin(a) * rad * 0.24, -Math.sin(a) * rad * 0.9, 0.035, argb(mix(0xC9A2FF, 0xFFE0B0, rr.nextDouble()), 0.9 * life * k));
        }
        if (collapse > 0) {
            double c = clamp((t - 1.5) / 0.6);
            annulus(GLOW, f, c * 3.4 * sc, c * 4.0 * sc, 0.05, argb(0xD9C0FF, 0), argb(0xFFFFFF, 0.9 * (1 - c)), 48, 0, Math.PI * 2);
            annulus(GLOW, f, 0, (1 - c) * 0.9 * sc, 0.06, argb(0xFFFFFF, 1 - c), argb(0xA66CFF, 0), 32, 0, Math.PI * 2);
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8 + 0.2, from = c * 2.6 * sc, to = from + (1 - c) * 1.8 * sc;
                line(GLOW, f, Math.cos(a) * from, Math.sin(a) * from, 0, Math.cos(a) * to, Math.sin(a) * to, 0, 0.07, argb(0xE5D4FF, 1 - c));
            }
        }
    }

    // ───────── nagrobek ─────────
    public void grave(double t, double sc) {
        double rise = smooth((t - 0.25) / 0.6), sink = smooth((t - 3.5) / 0.5);
        Xf f = Xf.id().t(0, -sink * 2.2 * sc, 0).s(sc);
        box(SOLID, f, -0.85, 0, -0.45, 0.85, 0.14, 0.95, 0x4A3826, 1);
        if (rise <= 0) return;
        Xf st = f.t(0, -(1 - rise) * 1.75, 0);
        box(SOLID, st, -0.6, 0, -0.14, 0.6, 1.4, 0.12, 0x9AA2A8, 1);
        box(SOLID, st, -0.5, 1.4, -0.14, 0.5, 1.56, 0.12, 0x9AA2A8, 1);
        box(SOLID, st, -0.34, 1.56, -0.14, 0.34, 1.68, 0.12, 0x9AA2A8, 1);
        box(SOLID, st, -0.72, 0, -0.2, 0.72, 0.24, 0.18, 0x6D757B, 1);
        for (int side = -1; side <= 1; side += 2) {
            double x = side * 0.62, z = 0.6, flick = Math.sin(t * 17 + side) * 0.04;
            box(SOLID, f, x - 0.1, 0.14, z - 0.1, x + 0.1, 0.44, z + 0.1, side < 0 ? 0xC03535 : 0x2F9F5C, 1);
            line(SOLID, f, x, 0.44, z, x, 0.64 + flick, z, 0.09, 0xFFFFB040);
            line(GLOW, f, x, 0.44, z, x, 0.74 + flick, z, 0.20, 0x60FFB040);
        }
    }

    /** Gdzie (w blokach) stoi przednia ściana nagrobka, do napisu. */
    public static double graveTextY(double t, double sc) {
        double rise = smooth((t - 0.25) / 0.6), sink = smooth((t - 3.5) / 0.5);
        return (1.25 - (1 - rise) * 1.75) * sc - sink * 2.2 * sc;
    }

    // ───────── łamanie ciała ─────────
    private record Part(int w, int h, int d, int u, int v, int ou, int ov, boolean mirror) {}

    private Part[] parts(Body b) {
        boolean old = b.texHeight() < 64;
        int lw = b.skeleton() ? 2 : 4;
        Part head = new Part(8, 8, 8, 0, 0, 32, 0, false);
        Part torso = new Part(8, 12, 4, 16, 16, old ? -1 : 16, 32, false);
        Part rarm = new Part(lw, 12, lw, 40, 16, old ? -1 : 40, 32, false);
        Part larm = old || b.skeleton() ? new Part(lw, 12, lw, 40, 16, -1, 0, true) : new Part(4, 12, 4, 32, 48, 48, 48, false);
        Part rleg = new Part(lw, 12, lw, 0, 16, old || b.skeleton() ? -1 : 0, 32, false);
        Part lleg = old || b.skeleton() ? new Part(lw, 12, lw, 0, 16, -1, 0, true) : new Part(4, 12, 4, 16, 48, 0, 48, false);
        return new Part[]{head, torso, rarm, larm, rleg, lleg};
    }

    /** Ściana z teksturą: p = lewy górny, prawy górny, prawy dolny, lewy dolny (patrząc na ścianę). */
    private void skinFace(Body b, Xf f, double[] p, double u0, double v0, double u1, double v1, boolean mirror, double light) {
        double[] w = new double[12];
        for (int i = 0; i < 4; i++) f.put(w, i * 3, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]);
        int c = 0xFF000000 | shade(b.textured() ? 0xFFFFFF : 0x8C817A, light);
        int[] cs = {c, c, c, c};
        if (!b.textured()) { out.quad(SOLID, w, cs, null); return; }
        double a = (mirror ? u1 : u0) / 64.0, z = (mirror ? u0 : u1) / 64.0, t = v0 / b.texHeight(), d = v1 / b.texHeight();
        out.quad(SKIN, w, cs, new double[]{a, t, z, t, z, d, a, d});
    }

    /** Kawałek części ciała: wiersze tekstury od from do to (od góry), środek kawałka w początku układu. */
    private void limb(Body b, Xf f, Part q, double from, double to, double grow, boolean outer) {
        int u = outer ? q.ou : q.u, v = outer ? q.ov : q.v;
        if (outer && (q.ou < 0 || !b.textured())) return;
        double x = q.w / 2.0 + grow, y = (to - from) / 2 + grow, z = q.d / 2.0 + grow;
        int w = q.w, h = q.h, d = q.d;
        double top = v + d + from, bot = v + d + to;
        skinFace(b, f, new double[]{-x, y, z, x, y, z, x, -y, z, -x, -y, z}, u + d, top, u + d + w, bot, q.mirror, 1.0);
        skinFace(b, f, new double[]{x, y, -z, -x, y, -z, -x, -y, -z, x, -y, -z}, u + d + w + d, top, u + d + w + d + w, bot, q.mirror, 0.72);
        skinFace(b, f, new double[]{-x, y, -z, -x, y, z, -x, -y, z, -x, -y, -z}, u, top, u + d, bot, q.mirror, 0.82);
        skinFace(b, f, new double[]{x, y, z, x, y, -z, x, -y, -z, x, -y, z}, u + d + w, top, u + d + w + d, bot, q.mirror, 0.82);
        skinFace(b, f, new double[]{-x, y, -z, x, y, -z, x, y, z, -x, y, z}, u + d, v, u + d + w, v + d, q.mirror, 1.0);
        skinFace(b, f, new double[]{-x, -y, z, x, -y, z, x, -y, -z, -x, -y, -z}, u + d + w, v, u + d + w + w, v + d, q.mirror, 0.6);
    }

    private void piece(Body b, Xf f, Part q, double from, double to) {
        limb(b, f, q, from, to, 0, false);
        limb(b, f, q, from, to, 0.3, true);
    }

    /** Złamana kość wystająca z punktu f w stronę +y. */
    private void bone(Xf f, double len) {
        int ivory = 0xEFE6CE;
        box(SOLID, f, -0.75, -0.5, -0.75, 0.75, len, 0.75, ivory, 1);
        box(SOLID, f.t(-0.8, len, 0).rz(0.35), -0.8, -0.3, -0.85, 0.7, 1.3, 0.85, ivory, 1);
        box(SOLID, f.t(0.8, len, 0).rz(-0.45), -0.6, -0.3, -0.75, 0.7, 0.9, 0.75, 0xE2D6BA, 1);
        flat(SOLID, f, 0xFFD9CCA8, -0.75, len * 0.4, 0.78, 0.2, len * 0.95, 0.78, 0.75, len * 0.5, 0.78);
    }

    /** Czerwona „zaślepka” w miejscu złamania. */
    private void stump(Xf f, double w, double d) {
        flat(SOLID, f, 0xFF7A2222, -w * 0.42, 0.06, -d * 0.42, -w * 0.42, 0.06, d * 0.42, w * 0.42, 0.06, d * 0.42, w * 0.42, 0.06, -d * 0.42);
    }

    /**
     * Lot kawałka: start (px), prędkość (px/s), wysokość spoczynku, końcowe obroty. Po wylądowaniu leży.
     */
    private static Xf fly(Xf root, double k, double x, double y, double z, double vx, double vy, double vz, double rest, double ax, double ay, double az) {
        double g = 75, land = (vy + Math.sqrt(Math.max(0, vy * vy + 4 * g * (y - rest)))) / (2 * g);
        double s = Math.min(k, land), p = land < 1e-3 ? 1 : s / land;
        double py = k >= land ? rest : y + vy * s - g * s * s;
        return root.t(x + vx * s, py, z + vz * s).ry(ay * p).rx(ax * p).rz(az * p);
    }

    private static final double PI = Math.PI;

    private Xf root(Body b, double t, double sc) {
        double sink = smooth((t - 3.0) / 0.5);
        return Xf.id().t(0, -sink * 0.6, 0).s(b.height() / 32.0 * sc);
    }

    /** Rozpad: głowa odskakuje, ręce i nogi odlatują, tułów pada na plecy, wszędzie sterczą kości. */
    public void shatter(double t, double sc, Body b, long seed) {
        Part[] q = parts(b);
        Xf root = root(b, t, sc);
        double k = t - 0.2;
        if (k < 0) {
            root = root.t(Math.sin(t * 90) * 0.5, 0, 0);
            k = 0;
        }
        double lx = q[2].w / 2.0;
        // głowa: po wylądowaniu jeszcze się toczy
        double headLand = (48 + Math.sqrt(48 * 48 + 300 * 24)) / 150, roll = smooth((k - headLand) / 0.7);
        Xf head = fly(root, k, 0, 28, 0, 11, 48, 5, 4, 0, 0, -2 * PI);
        if (k >= headLand) head = root.t(11 * headLand + roll * 4 * PI, 4 + Math.sin(roll * PI) * 1.2, 5 * headLand).rz(-roll * PI);
        piece(b, head, q[0], 0, 8);
        Xf neck = head.t(0, -4, 0).rz(PI);
        stump(neck, 4, 4);
        if (t > 0.2) bone(neck, 3.2);

        Xf torso = fly(root, k, 0, 18, 0, 0, 14, -9, 2, -PI / 2, 0, 0);
        piece(b, torso, q[1], 0, 12);
        if (t > 0.2) {
            stump(torso.t(0, 6, 0), 8, 4);
            bone(torso.t(0, 6, 0), 3.5);
            for (int side = -1; side <= 1; side += 2) bone(torso.t(side * 4, 3.5, 0).rz(-side * PI / 2), 2.4);
        }
        double[][] fl = { // x, y, vx, vy, vz, rx, rz
                {-4 - lx, 18, -26, 30, 8, 0, 2.5 * PI}, {4 + lx, 18, 29, 24, -5, 0, -2.5 * PI},
                {-2, 6, -17, 26, 17, -2.5 * PI, 0.35}, {2, 6, 20, 20, 12, 1.5 * PI, -0.5}};
        for (int i = 0; i < 4; i++) {
            double[] l = fl[i];
            Xf at = fly(root, k, l[0], l[1], 0, l[2], l[3], l[4], q[2 + i].w / 2.0, l[5], 0, l[6]);
            piece(b, at, q[2 + i], 0, 12);
            if (t > 0.2) {
                stump(at.t(0, 6, 0), q[2 + i].w, q[2 + i].d);
                bone(at.t(0, 6, 0), 4);
            }
        }
    }

    /** Kiedy po kolei pękają kości w animacji „Połamanie” [s]. */
    public static final double[] CRACKS = {0.35, 0.65, 0.95, 1.25, 1.55};

    /** Połamanie: ręce i nogi łamią się po kolei, głowa odpada, na końcu reszta się przewraca. */
    public void snap(double t, double sc, Body b, long seed) {
        Part[] q = parts(b);
        double[] br = new double[5];
        for (int i = 0; i < 5; i++) br[i] = clamp((t - CRACKS[i]) / 0.14);
        double fall = clamp((t - 1.95) / 0.45);
        fall *= fall;
        double drop = br[2] * 1.4 + br[3] * 2.4, lean = (br[2] - br[3]) * 0.16;
        double shake = 0;
        for (double at : CRACKS) if (t > at && t < at + 0.18) shake = Math.sin(t * 95) * 0.6 * (1 - (t - at) / 0.18);
        Xf root = root(b, t, sc).t(shake, 0, 0);
        // przewrót do tyłu wokół stóp
        Xf up = root.t(0, fall * 2, 0).rx(-fall * PI / 2);
        Xf hips = up.t(0, 12 - drop, 0).rz(lean);
        piece(b, hips.t(0, 6, 0), q[1], 0, 12);
        double lx = q[2].w / 2.0;
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            Part arm = q[2 + i];
            double bend = br[i];
            Xf shoulder = hips.t(side * (4 + lx), 12, 0).rz(side * bend * 0.22);
            piece(b, shoulder.t(0, -3, 0), arm, 0, 6);
            Xf elbow = shoulder.t(0, -6, 0).rz(side * bend * 1.9);
            piece(b, elbow.t(0, -3, 0), arm, 6, 12);
            if (bend > 0) {
                Xf out1 = shoulder.t(0, -6, 0).rz(PI - side * 0.25);
                stump(out1, arm.w, arm.d);
                bone(out1, 3.4 * bend);
            }
        }
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            Part leg = q[4 + i];
            double bend = br[2 + i];
            Xf hip = hips.t(side * 2, 0, 0);
            piece(b, hip.t(0, -3, 0), leg, 0, 6);
            Xf knee = hip.t(0, -6, 0).rz(side * bend * 1.25);
            piece(b, knee.t(0, -3, 0), leg, 6, 12);
            if (bend > 0) { // kość wychodzi kolanem do przodu i w bok
                Xf out1 = hip.t(0, -5.5, 1.2).rx(PI / 2 + 0.35).rz(-side * 0.5);
                bone(out1, 4 * bend);
            }
        }
        Xf neck = hips.t(0, 12, 0);
        double k = t - CRACKS[4];
        if (k < 0) {
            piece(b, neck.t(0, 4, 0), q[0], 0, 8);
        } else {
            double droop = clamp(k / 0.14);
            Xf head = k < 0.14 ? neck.rz(droop * 0.7).t(0, 4, 0)
                    : fly(root, k - 0.14, -3, 28 - drop - 1, 0, -12, 16, 15, 4, 0.0, 0.3, 2 * PI);
            piece(b, head, q[0], 0, 8);
            if (k >= 0.14) {
                stump(head.t(0, -4, 0).rz(PI), 4, 4);
                bone(head.t(0, -4, 0).rz(PI), 2.8);
                stump(neck, 8, 4);
                bone(neck, 4.2);
            }
        }
    }
}
