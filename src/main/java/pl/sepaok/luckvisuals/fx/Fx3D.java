package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;
import pl.sepaok.luckvisuals.Draw;

import java.util.Arrays;

/** Własny, programowy renderer 3D: okrągłe, świecące kropki i linie rzutowane na ekran. */
public final class Fx3D {
    private Fx3D() {}

    private static double cx, cy, cz, fx, fy, fz, rx, ry, rz, ux, uy, uz, focal;
    private static int W, H;

    private static long[] keys = new long[4096];
    private static float[] sx = new float[4096], sy = new float[4096], rad = new float[4096];
    private static int[] col = new int[4096];
    private static float[] glow = new float[4096];
    private static int n;

    public static void begin(GuiGraphics g, Minecraft mc) {
        Camera cam = mc.gameRenderer.getMainCamera();
        Vec3 cp = cam.position();
        cx = cp.x; cy = cp.y; cz = cp.z;
        double yaw = Math.toRadians(cam.yRot()), pitch = Math.toRadians(cam.xRot());
        fx = -Math.sin(yaw) * Math.cos(pitch); fy = -Math.sin(pitch); fz = Math.cos(yaw) * Math.cos(pitch);
        rx = -Math.cos(yaw); ry = 0; rz = -Math.sin(yaw);
        ux = ry * fz - rz * fy; uy = rz * fx - rx * fz; uz = rx * fy - ry * fx;
        W = g.guiWidth(); H = g.guiHeight();
        double fov = Math.toRadians(mc.options.fov().get());
        focal = (H / 2.0) / Math.tan(fov / 2.0);
        n = 0;
    }

    private static final double[] P = new double[3];

    /** Rzutuje punkt świata; zwraca false, gdy jest za kamerą lub poza ekranem. P = {x, y, głębokość}. */
    public static boolean project(double x, double y, double z) {
        double dx = x - cx, dy = y - cy, dz = z - cz;
        double zc = dx * fx + dy * fy + dz * fz;
        if (zc < 0.12) return false;
        double xc = dx * rx + dy * ry + dz * rz, yc = dx * ux + dy * uy + dz * uz;
        P[0] = W / 2.0 + xc / zc * focal; P[1] = H / 2.0 - yc / zc * focal; P[2] = zc;
        return P[0] > -40 && P[0] < W + 40 && P[1] > -40 && P[1] < H + 40;
    }

    /** Dodaje okrągłą kropkę o rozmiarze (w metrach) w punkcie świata. */
    public static void dot(double x, double y, double z, double size, int rgb, double glowAmt) {
        if (!project(x, y, z)) return;
        if (n >= keys.length) grow();
        float r = (float) Math.max(0.9, size * focal / P[2] / 2.0);
        sx[n] = (float) P[0]; sy[n] = (float) P[1]; rad[n] = r; col[n] = 0xFF000000 | (rgb & 0xFFFFFF); glow[n] = (float) glowAmt;
        keys[n] = ((long) (P[2] * 1000) << 32) | n;
        n++;
    }

    /** Linia z kropek między dwoma punktami świata. */
    public static void line(double x1, double y1, double z1, double x2, double y2, double z2, double size, int rgb, double glowAmt) {
        double l = Math.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1) + (z2 - z1) * (z2 - z1));
        int steps = Math.max(1, (int) (l / (size * 0.7)));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            dot(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, z1 + (z2 - z1) * t, size, rgb, glowAmt);
        }
    }

    private static void grow() {
        int s = keys.length * 2;
        keys = Arrays.copyOf(keys, s); sx = Arrays.copyOf(sx, s); sy = Arrays.copyOf(sy, s);
        rad = Arrays.copyOf(rad, s); col = Arrays.copyOf(col, s); glow = Arrays.copyOf(glow, s);
    }

    /** Sortuje od najdalszych i rysuje okrągłe kropki z miękką poświatą. */
    public static void flush(GuiGraphics g) {
        Arrays.sort(keys, 0, n);
        for (int k = n - 1; k >= 0; k--) {
            int i = (int) (keys[k] & 0xFFFFFFFFL);
            float r = rad[i];
            if (glow[i] > 0.01f && r > 1.2f) {
                float gr = r * (1.8f + glow[i]);
                int a = (int) Math.min(70, 26 * glow[i] + 10);
                disc(g, sx[i], sy[i], gr, (a << 24) | (col[i] & 0xFFFFFF));
            }
            disc(g, sx[i], sy[i], r, col[i]);
        }
        n = 0;
    }

    private static void disc(GuiGraphics g, float x, float y, float r, int c) {
        if (r < 1.6f) {
            int x1 = Math.round(x - r), y1 = Math.round(y - r);
            int s = Math.max(1, Math.round(r * 2));
            g.fill(x1, y1, x1 + s, y1 + s, c);
            return;
        }
        int d = Math.round(r * 2);
        Draw.rrect(g, Math.round(x - r), Math.round(y - r), d, d, Math.round(r), c);
    }

    public static int shade(int rgb, double k) {
        int r = (int) Math.min(255, ((rgb >> 16) & 255) * k), gg = (int) Math.min(255, ((rgb >> 8) & 255) * k), b = (int) Math.min(255, (rgb & 255) * k);
        return (r << 16) | (gg << 8) | b;
    }

    public static int blend(int a, int b, double t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int gg = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bb = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (gg << 8) | bb;
    }
}
