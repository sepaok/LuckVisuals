package pl.sepaok.luckvisuals.fx;

import java.util.ArrayList;
import java.util.List;

/**
 * Własne siatki punktowe kosmetyków (czysta geometria, bez zależności od Minecrafta).
 * Układ lokalny: x w prawo, y w górę, z do przodu. Role kolorów: 0 główny, 1 jasny, 2 ciemny, 3 złoty, 4 kamień.
 */
public final class Meshes {
    private Meshes() {}

    public static final class Mesh {
        public float[] x, y, z, shade;
        public byte[] role, part;
        public int n;
    }

    private static final class B {
        final List<float[]> p = new ArrayList<>();
        void add(double x, double y, double z, double shade, int role, int part) {
            p.add(new float[]{(float) x, (float) y, (float) z, (float) shade, role, part});
        }
        void addN(double x, double y, double z, double nx, double ny, double nz, int role, int part) {
            double l = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (l < 1e-9) { add(x, y, z, 0.8, role, part); return; }
            double d = (nx * 0.35 + ny * 0.85 + nz * 0.4) / l / 1.0;
            add(x, y, z, 0.5 + 0.5 * Math.max(0, d), role, part);
        }
        Mesh build() {
            Mesh m = new Mesh();
            m.n = p.size();
            m.x = new float[m.n]; m.y = new float[m.n]; m.z = new float[m.n]; m.shade = new float[m.n];
            m.role = new byte[m.n]; m.part = new byte[m.n];
            for (int i = 0; i < m.n; i++) {
                float[] a = p.get(i);
                m.x[i] = a[0]; m.y[i] = a[1]; m.z[i] = a[2]; m.shade[i] = a[3]; m.role[i] = (byte) a[4]; m.part[i] = (byte) a[5];
            }
            return m;
        }
    }

    private static final double SP = 0.045;

    // ───────── czapki (kotwica: czubek głowy) ─────────
    public static Mesh chinaHat() {
        B b = new B();
        double R = 0.55, H = 0.30;
        int rings = (int) (R / SP);
        for (int k = 1; k <= rings; k++) {
            double t = k / (double) rings;
            double r = R * t, y = H * (1 - Math.pow(t, 1.2));
            int n = Math.max(8, (int) Math.ceil(2 * Math.PI * r / SP));
            int role = ((int) (t * 7)) % 2 == 0 ? 0 : 1;
            for (int i = 0; i < n; i++) {
                double a = i * 2 * Math.PI / n;
                b.addN(Math.cos(a) * r, y, Math.sin(a) * r, Math.cos(a) * H, R * 0.7, Math.sin(a) * H, role, 0);
            }
        }
        for (int i = 0; i < 72; i++) { // obrzeże
            double a = i * 2 * Math.PI / 72;
            b.add(Math.cos(a) * (R + 0.012), -0.012, Math.sin(a) * (R + 0.012), 0.7, 2, 0);
            b.add(Math.cos(a) * (R - 0.015), 0.0, Math.sin(a) * (R - 0.015), 0.7, 2, 0);
        }
        b.add(0, H + 0.02, 0, 1.0, 3, 0);
        b.add(0, H + 0.05, 0, 1.0, 3, 0);
        b.add(0, H + 0.08, 0, 1.0, 3, 0);
        return b.build();
    }

    public static Mesh halo() {
        B b = new B();
        double R = 0.31, r = 0.032;
        int nu = 56, nv = 7;
        for (int i = 0; i < nu; i++) {
            double u = i * 2 * Math.PI / nu;
            for (int j = 0; j < nv; j++) {
                double v = j * 2 * Math.PI / nv;
                double cx = Math.cos(u), sz = Math.sin(u);
                double x = (R + r * Math.cos(v)) * cx, z = (R + r * Math.cos(v)) * sz, y = 0.26 + r * Math.sin(v);
                b.addN(x, y, z, cx * Math.cos(v), Math.sin(v), sz * Math.cos(v), 1, 0);
            }
        }
        return b.build();
    }

    public static Mesh crown() {
        B b = new B();
        double R = 0.27;
        for (double y = 0.0; y <= 0.11; y += 0.035) {
            for (int i = 0; i < 44; i++) {
                double a = i * 2 * Math.PI / 44;
                b.addN(Math.cos(a) * R, y + 0.02, Math.sin(a) * R, Math.cos(a), 0.2, Math.sin(a), 0, 0);
            }
        }
        for (int s = 0; s < 6; s++) {
            double a0 = s * Math.PI / 3, cx = Math.cos(a0) * R, cz = Math.sin(a0) * R;
            for (double h = 0; h <= 0.17; h += 0.035) {
                double w = 0.075 * (1 - h / 0.2);
                for (double k = -w; k <= w + 1e-9; k += 0.03) {
                    double tx = -Math.sin(a0), tz = Math.cos(a0);
                    b.addN(cx + tx * k, 0.13 + h, cz + tz * k, Math.cos(a0), 0.2, Math.sin(a0), 0, 0);
                }
            }
            b.add(cx, 0.31, cz, 1.0, 4, 0);
            b.add(cx, 0.325, cz, 1.0, 4, 0);
        }
        return b.build();
    }

    public static Mesh horns() {
        B b = new B();
        for (int side = -1; side <= 1; side += 2) {
            for (double s = 0; s <= 1.0001; s += 0.035) {
                double cx = side * (0.14 + 0.24 * Math.sin(s * Math.PI * 0.62));
                double cy = 0.02 + 0.46 * s, cz = 0.02 + 0.05 * s;
                double rad = 0.05 * (1 - s) + 0.008;
                int n = 7;
                for (int j = 0; j < n; j++) {
                    double a = j * 2 * Math.PI / n;
                    b.addN(cx + Math.cos(a) * rad, cy + Math.sin(a) * rad * 0.3, cz + Math.sin(a) * rad, Math.cos(a), 0.3, Math.sin(a), s > 0.78 ? 1 : 0, 0);
                }
            }
        }
        return b.build();
    }

    public static Mesh wizardHat() {
        B b = new B();
        double brim = 0.42;
        for (double r = 0.12; r <= brim; r += SP) {
            int n = Math.max(8, (int) Math.ceil(2 * Math.PI * r / SP));
            for (int i = 0; i < n; i++) {
                double a = i * 2 * Math.PI / n;
                b.addN(Math.cos(a) * r, 0.0 + (r - 0.12) * 0.05, Math.sin(a) * r, 0, 1, 0, 2, 0);
            }
        }
        for (double t = 0; t <= 1.0001; t += 0.03) {
            double r = 0.25 * (1 - t) + 0.01;
            double cy = 0.03 + 0.62 * t, cz = -0.16 * t * t;
            int n = Math.max(6, (int) Math.ceil(2 * Math.PI * r / SP));
            int role = t < 0.12 ? 3 : 0;
            for (int i = 0; i < n; i++) {
                double a = i * 2 * Math.PI / n;
                b.addN(Math.cos(a) * r, cy, cz + Math.sin(a) * r, Math.cos(a), 0.4, Math.sin(a), role, 0);
            }
        }
        for (int k = 0; k < 5; k++) b.add(0.05 * k - 0.1, 0.25 + 0.0, 0.18, 1.0, 3, 0);
        return b.build();
    }

    /** Punktowe, stylizowane nakrycia głowy inspirowane serią Dominus. */
    public static Mesh dominus(int variant) {
        B b = new B();
        // Kopuła kaptura i szeroka dolna obręcz.
        for (double t = 0.0; t <= 1.0001; t += 0.035) {
            double y = 0.015 + 0.34 * t;
            double r = 0.34 * Math.sqrt(Math.max(0.0, 1.0 - t * t));
            int n = Math.max(8, (int) Math.ceil(2 * Math.PI * r / SP));
            for (int i = 0; i < n; i++) {
                double a = i * 2 * Math.PI / n;
                int role = (i / 5 + variant) % 4 == 0 ? 1 : 0;
                b.addN(Math.cos(a) * r, y, Math.sin(a) * r, Math.cos(a), 0.45, Math.sin(a), role, 0);
            }
        }
        for (int i = 0; i < 64; i++) {
            double a = i * 2 * Math.PI / 64;
            b.addN(Math.cos(a) * 0.35, 0.015, Math.sin(a) * 0.35, Math.cos(a), 0.1, Math.sin(a), 2, 0);
        }
        // Maska z ciemnym wizjerem i dwoma świetlnymi oczami.
        for (double x = -0.205; x <= 0.2051; x += 0.025)
            for (double y = 0.105; y <= 0.2051; y += 0.025) {
                b.add(x, y, 0.292, 0.75, 2, 0);
                if (y > 0.155 && (x < -0.10 || x > 0.10)) b.add(x, y, 0.305, 1.0, 4, 0);
            }
        for (int side : new int[]{-1, 1}) {
            // charakterystyczne, zakrzywione rogi różnią się sylwetką zależnie od wariantu
            for (double t = 0; t <= 1.0001; t += 0.025) {
                double x, y, z;
                if (variant == 1) { // Frigidus — ostre, lodowe kolce
                    x = side * (0.25 + 0.30 * t); y = 0.12 + 0.34 * t; z = 0.015 + 0.04 * t;
                } else if (variant == 2) { // Infernus — rogi wygięte do góry i na zewnątrz
                    x = side * (0.24 + 0.29 * Math.sin(t * Math.PI * 0.55)); y = 0.12 + 0.42 * t; z = 0.01 + 0.04 * t;
                } else if (variant == 3) { // Astra — krótsze, szerzej rozstawione
                    x = side * (0.24 + 0.34 * t); y = 0.13 + 0.23 * Math.sin(t * Math.PI * 0.72); z = -0.01;
                } else if (variant == 4) { // Rex — wysokie, koronne zakończenia
                    x = side * (0.24 + 0.12 * Math.sin(t * Math.PI)); y = 0.12 + 0.52 * t; z = 0.015;
                } else { // Empyreus — długie, płynne rogi
                    x = side * (0.24 + 0.27 * Math.sin(t * Math.PI * 0.48)); y = 0.12 + 0.48 * t; z = 0.02 - 0.04 * t;
                }
                double rad = 0.052 * (1.0 - t) + 0.004;
                for (int j = 0; j < 8; j++) {
                    double a = j * Math.PI / 4;
                    int role = variant == 1 ? 1 : variant == 2 ? 4 : variant == 4 ? 3 : 0;
                    b.addN(x + Math.cos(a) * rad, y + Math.sin(a) * rad, z + Math.sin(a) * rad,
                            Math.cos(a), 0.35, Math.sin(a), role, 0);
                }
            }
        }
        // centralny klejnot / emblemat
        for (double y = 0.18; y <= 0.28; y += 0.02)
            for (double x = -0.04; x <= 0.0401; x += 0.02)
                b.add(x, y, 0.315, 1.0, variant == 2 ? 4 : 3, 0);
        return b.build();
    }

    // ───────── skrzydła (prawe skrzydło, +x; lewe powstaje przez odbicie) ─────────
    private static void feather(B b, double rx, double ry, double rz, double dx, double dy, double len, double width, int role, double base) {
        double l = Math.sqrt(dx * dx + dy * dy);
        dx /= l; dy /= l;
        double px = -dy, py = dx;
        for (double u = 0; u <= 1.0001; u += SP / len) {
            double w = width * (u < 0.12 ? u / 0.12 : 1 - 0.55 * u * u);
            int steps = Math.max(1, (int) Math.round(w / 0.028));
            for (int k = -steps; k <= steps; k++) {
                double off = steps == 0 ? 0 : k * (w / steps);
                double edge = Math.abs(k) / (double) Math.max(1, steps);
                b.add(rx + dx * len * u + px * off, ry + dy * len * u + py * off, rz, base + 0.25 * u - 0.12 * edge, role, 1);
            }
        }
    }

    public static Mesh wingAngel(double density) {
        B b = new B();
        int feathers = (int) (11 * density);
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < feathers; i++) {
                double s = (i + 0.5) / feathers;
                double bx = 0.18 + 0.95 * s, by = 0.10 + 0.62 * Math.sin(s * Math.PI * 0.55);
                double dx = 0.05 + 1.05 * Math.pow(s, 1.25), dy = -1.0 + 0.78 * s;
                double len = (0.50 + 0.38 * Math.sin(Math.PI * (0.05 + 0.85 * s))) * (layer == 0 ? 1.0 : 0.6);
                feather(b, bx, by, -0.02 * layer, dx, dy, len, 0.062, (i + layer) % 2 == 0 ? 0 : 1, 0.62 + 0.12 * layer);
            }
        }
        // kość skrzydła
        for (double s = 0; s <= 1.0; s += 0.025) {
            double bx = 0.18 + 0.95 * s, by = 0.10 + 0.62 * Math.sin(s * Math.PI * 0.55);
            b.add(bx, by, 0.02, 0.5, 2, 1);
            b.add(bx, by + 0.02, 0.02, 0.5, 2, 1);
        }
        return b.build();
    }

    public static Mesh wingDemon() {
        B b = new B();
        double[][] tips = {{1.05, 0.55}, {1.15, 0.05}, {0.85, -0.45}, {0.35, -0.70}};
        double[] root = {0.12, 0.05};
        double[] elbow = {0.62, 0.62};
        // kości
        for (double[] t : tips) bone(b, elbow[0], elbow[1], t[0], t[1], 2);
        bone(b, root[0], root[1], elbow[0], elbow[1], 2);
        // błony między kolejnymi palcami
        for (int i = 0; i < tips.length - 1; i++) {
            fillTri(b, elbow[0], elbow[1], tips[i][0], tips[i][1], tips[i + 1][0], tips[i + 1][1], i % 2 == 0 ? 0 : 1);
        }
        fillTri(b, root[0], root[1], elbow[0], elbow[1], tips[0][0], tips[0][1], 0);
        fillTri(b, root[0], root[1], tips[3][0], tips[3][1], elbow[0], elbow[1], 1);
        return b.build();
    }

    private static void bone(B b, double x1, double y1, double x2, double y2, int role) {
        double l = Math.hypot(x2 - x1, y2 - y1);
        for (double u = 0; u <= 1.0; u += 0.03 / l) {
            double x = x1 + (x2 - x1) * u, y = y1 + (y2 - y1) * u;
            b.add(x, y, 0.02, 0.5, role, 1);
            b.add(x, y + 0.02, 0.02, 0.55, role, 1);
        }
    }

    private static void fillTri(B b, double ax, double ay, double bx, double by, double cx, double cy, int role) {
        double d = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy);
        if (Math.abs(d) < 1e-9) return;
        double minX = Math.min(ax, Math.min(bx, cx)), maxX = Math.max(ax, Math.max(bx, cx));
        double minY = Math.min(ay, Math.min(by, cy)), maxY = Math.max(ay, Math.max(by, cy));
        for (double x = minX; x <= maxX; x += SP) for (double y = minY; y <= maxY; y += SP) {
            double l1 = ((by - cy) * (x - cx) + (cx - bx) * (y - cy)) / d;
            double l2 = ((cy - ay) * (x - cx) + (ax - cx) * (y - cy)) / d;
            if (l1 >= 0 && l2 >= 0 && l1 + l2 <= 1) b.add(x, y, 0.0, 0.55 + 0.3 * l1, role, 1);
        }
    }

    // ───────── duszek (jednostkowa kula z punktami) ─────────
    public static Mesh sphere(int n) {
        B b = new B();
        double ga = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < n; i++) {
            double y = 1 - (i / (double) (n - 1)) * 2, r = Math.sqrt(1 - y * y), a = ga * i;
            b.addN(Math.cos(a) * r, y, Math.sin(a) * r, Math.cos(a) * r, y, Math.sin(a) * r, 0, 0);
        }
        return b.build();
    }
}
