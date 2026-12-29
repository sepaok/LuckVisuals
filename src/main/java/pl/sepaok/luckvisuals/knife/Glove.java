package pl.sepaok.luckvisuals.knife;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Dłoń w rękawicy zaciśnięta na rękojeści (w układzie noża, bez zależności od gry). */
public final class Glove {
    private Glove() {}

    private static final int LEATHER = 0x23272d, PAD = 0x3a414a, STRAP = 0x1f8f55, SLEEVE = 0x26332b;
    private static final Map<Integer, List<KnifeGeo.Tri>> CACHE = new HashMap<>();

    /** @param unit ile jednostek widoku ma jedna jednostka noża */
    public static List<KnifeGeo.Tri> get(int knife) {
        return CACHE.computeIfAbsent(knife, Glove::build);
    }

    private static List<KnifeGeo.Tri> build(int knife) {
        List<KnifeGeo.Tri> out = new ArrayList<>();
        float[] grip = KnifeAnim.grip(knife), base = KnifeAnim.base(knife);
        double gx = grip[0], gy = grip[1];
        double r = knife == KnifeGeo.BUTTERFLY ? 1.45 : 1.0; // promień chwytu
        // cztery palce owinięte wokół rękojeści
        for (int f = 0; f < 4; f++) {
            double x = gx + 1.45 - f * 0.95, thick = f == 3 ? 0.43 : 0.5;
            double[] prev = null;
            for (int i = 0; i <= 5; i++) {
                double a = Math.toRadians(70 + i * 46); // od góry z przodu, spodem, na drugą stronę
                double[] p = {x - 0.05 * i, gy + Math.cos(a) * r, -Math.sin(a) * r * 0.9 + 0.15};
                if (prev != null) capsule(out, prev, p, thick, thick, i == 3 ? PAD : LEATHER);
                prev = p;
            }
        }
        // grzbiet dłoni i kłąb kciuka
        for (int f = 0; f < 4; f++) {
            double x = gx + 1.45 - f * 0.95;
            capsule(out, new double[]{x, gy - r * 0.75, 0.55 * r}, new double[]{gx - 0.9 - f * 0.25, gy - r * 1.05, 0.45 * r}, 0.52, 0.66, LEATHER);
        }
        capsule(out, new double[]{gx - 1.5, gy - 0.2, r * 0.85}, new double[]{gx + 0.2, gy + r * 0.8, r * 0.7}, 0.72, 0.52, LEATHER);
        capsule(out, new double[]{gx + 0.2, gy + r * 0.8, r * 0.7}, new double[]{gx + 1.6, gy + r * 0.95, 0.15}, 0.52, 0.42, LEATHER);
        // przedramię: kierunek w przestrzeni widoku (w dół, w prawo, do kamery) przeliczony na układ noża
        double[] d = local(base, 0.5, -0.78, 0.38);
        double[] wrist = {gx - 1.2, gy - r * 0.8, 0.1};
        double[] a = along(wrist, d, 1.6), b = along(wrist, d, 2.5), c = along(wrist, d, 16);
        capsule(out, wrist, a, 1.15, 1.2, LEATHER);
        capsule(out, a, b, 1.34, 1.36, STRAP);
        capsule(out, b, c, 1.45, 2.1, SLEEVE);
        return out;
    }

    private static double[] along(double[] p, double[] d, double l) { return new double[]{p[0] + d[0] * l, p[1] + d[1] * l, p[2] + d[2] * l}; }

    /** Wektor z przestrzeni widoku w układ noża (odwrotność obrotów Y, X, Z). */
    private static double[] local(float[] base, double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        x /= l; y /= l; z /= l;
        double a = Math.toRadians(-base[1]), c = Math.cos(a), s = Math.sin(a);
        double x1 = x * c + z * s, z1 = -x * s + z * c;
        a = Math.toRadians(-base[2]); c = Math.cos(a); s = Math.sin(a);
        double y2 = y * c - z1 * s, z2 = y * s + z1 * c;
        a = Math.toRadians(-base[0]); c = Math.cos(a); s = Math.sin(a);
        return new double[]{x1 * c - y2 * s, x1 * s + y2 * c, z2};
    }

    /** Walec z zaokrąglonymi końcami. */
    private static void capsule(List<KnifeGeo.Tri> out, double[] a, double[] b, double ra, double rb, int color) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1e-6) return;
        dx /= l; dy /= l; dz /= l;
        double ux = Math.abs(dz) < 0.9 ? dy : 0, uy = Math.abs(dz) < 0.9 ? -dx : dz, uz = Math.abs(dz) < 0.9 ? 0 : -dy;
        double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul; uy /= ul; uz /= ul;
        double vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
        int sides = 10;
        double[][] rings = new double[6][]; // {przesunięcie wzdłuż osi, promień}
        rings[0] = new double[]{-ra, 0.02};
        rings[1] = new double[]{-ra * 0.7, ra * 0.72};
        rings[2] = new double[]{0, ra};
        rings[3] = new double[]{l, rb};
        rings[4] = new double[]{l + rb * 0.7, rb * 0.72};
        rings[5] = new double[]{l + rb, 0.02};
        for (int k = 0; k < 5; k++) {
            for (int i = 0; i < sides; i++) {
                double[][] q = new double[4][];
                int[][] ix = {{k, i}, {k, i + 1}, {k + 1, i + 1}, {k + 1, i}};
                for (int j = 0; j < 4; j++) {
                    double[] ring = rings[ix[j][0]];
                    double ang = 2 * Math.PI * ix[j][1] / sides, cs = Math.cos(ang) * ring[1], sn = Math.sin(ang) * ring[1];
                    q[j] = new double[]{a[0] + dx * ring[0] + ux * cs + vx * sn, a[1] + dy * ring[0] + uy * cs + vy * sn, a[2] + dz * ring[0] + uz * cs + vz * sn};
                }
                tri(out, q[0], q[1], q[2], color);
                tri(out, q[0], q[2], q[3], color);
            }
        }
    }

    private static void tri(List<KnifeGeo.Tri> out, double[] a, double[] b, double[] c, int color) {
        float[] v = {(float) a[0], (float) a[1], (float) a[2], (float) b[0], (float) b[1], (float) b[2], (float) c[0], (float) c[1], (float) c[2]};
        out.add(new KnifeGeo.Tri(v, color, color, color, 0.12f, 0));
    }
}
