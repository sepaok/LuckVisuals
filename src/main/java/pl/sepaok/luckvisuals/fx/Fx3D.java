package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;
import pl.sepaok.luckvisuals.gfx.Quads;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.Arrays;

/** Własny, programowy renderer 3D: okrągłe, świecące kropki i linie rzutowane na ekran. */
public final class Fx3D {
    private Fx3D() {}

    private static double cx, cy, cz, fx, fy, fz, rx, ry, rz, ux, uy, uz, focal;
    private static int W, H;
    private static int maxDots = 2200;
    private static boolean glowOn = true;
    private static double farDist2 = 1e9;

    private static long[] keys = new long[4096];
    private static float[] sx = new float[4096], sy = new float[4096], rad = new float[4096];
    private static int[] col = new int[4096];
    private static float[] glow = new float[4096];
    private static int n;
    private static int[] spr = new int[4096];
    private static float[] rot = new float[4096];
    private static float[] len = new float[4096];

    private static boolean shared;

    /** Tryb wspólny: wiele efektów rysuje do jednej kolejki, a jedno flush() sortuje wszystko razem. */
    public static void beginShared(GuiGraphics g, Minecraft mc) { shared = false; begin(g, mc); shared = true; }
    public static void endShared(GuiGraphics g) { shared = false; flush(g); }

    public static void begin(GuiGraphics g, Minecraft mc) {
        if (shared) return;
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
        // faktyczny FOV klatki (sprint, zoom, efekty) odczytany z gry jednym punktem próbnym
        Vec3 ndc = mc.gameRenderer.projectPointToScreen(new Vec3(cx + fx * 10 + ux, cy + fy * 10 + uy, cz + fz * 10 + uz));
        double cot = ndc.y * 10.0;
        if (cot > 0.15 && cot < 40.0) focal = H / 2.0 * cot;
        n = 0;
        maxDots = Modules.PERFORMANCE.n("max_dots").i();
        glowOn = Modules.PERFORMANCE.b("glow").value && Modules.PERFORMANCE.m("quality").index > 0;
        double fd = Modules.PERFORMANCE.n("far_dist").value;
        farDist2 = Modules.PERFORMANCE.b("cull_far").value ? fd * fd : 1e18;
    }

    /** Krok próbkowania siatek zależny od jakości (Low = co 3. punkt, Ultra = wszystkie). */
    public static int stride() { return Math.max(1, 4 - Modules.PERFORMANCE.m("quality").index); }

    /** Czy punkt świata jest dość blisko, by go rysować. */
    public static boolean near(double x, double y, double z) {
        double dx = x - cx, dy = y - cy, dz = z - cz;
        return dx * dx + dy * dy + dz * dz < farDist2;
    }

    public static boolean full() { return n >= maxDots; }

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

    /** Jak project(), ale bez odrzucania punktów poza ekranem (dla szerokich napisów). */
    public static boolean projectFree(double x, double y, double z) {
        project(x, y, z);
        double dx = x - cx, dy = y - cy, dz = z - cz;
        return dx * fx + dy * fy + dz * fz >= 0.12;
    }

    /** Dodaje okrągłą kropkę o rozmiarze (w metrach) w punkcie świata. */
    public static void dot(double x, double y, double z, double size, int rgb, double glowAmt) {
        if (n >= maxDots || !project(x, y, z)) return;
        if (n >= keys.length) grow();
        float r = (float) Math.max(0.9, size * focal / P[2] / 2.0);
        sx[n] = (float) P[0]; sy[n] = (float) P[1]; rad[n] = r; col[n] = 0xFF000000 | (rgb & 0xFFFFFF); glow[n] = (float) glowAmt; spr[n] = Sprites.DOT; rot[n] = 0f;
        keys[n] = ((long) (P[2] * 1000) << 32) | n;
        n++;
    }

    /** Kropka z przezroczystością (0–255). */
    public static void dotA(double x, double y, double z, double size, int rgb, int alpha, double glowAmt) {
        if (n >= maxDots || !project(x, y, z)) return;
        if (n >= keys.length) grow();
        float r = (float) Math.max(0.9, size * focal / P[2] / 2.0);
        sx[n] = (float) P[0]; sy[n] = (float) P[1]; rad[n] = r; col[n] = (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF); glow[n] = (float) glowAmt; spr[n] = Sprites.DOT; rot[n] = 0f;
        keys[n] = ((long) (P[2] * 1000) << 32) | n;
        n++;
    }

    /** Teksturowana cząsteczka o średnicy size (w metrach). */
    public static void sprite(double x, double y, double z, double size, float angle, int sprite, int rgb, int alpha) {
        if (n >= maxDots || alpha < 4 || !project(x, y, z)) return;
        if (n >= keys.length) grow();
        float r = (float) Math.max(1.0, Math.min(48.0, size * focal / P[2] / 2.0)); // limit, gdy tuż przy kamerze
        sx[n] = (float) P[0]; sy[n] = (float) P[1]; rad[n] = r; col[n] = (Math.min(255, alpha) << 24) | (rgb & 0xFFFFFF); glow[n] = 0f;
        spr[n] = sprite; rot[n] = angle;
        keys[n] = ((long) (P[2] * 1000) << 32) | n;
        n++;
    }

    /** Gładki odcinek wstęgi o szerokości width (w metrach) między dwoma punktami świata. */
    public static void ribbon(double x1, double y1, double z1, double x2, double y2, double z2, double width, int rgb, int alpha) {
        if (n >= maxDots || alpha < 4 || !project(x1, y1, z1)) return;
        double ax = P[0], ay = P[1], az = P[2];
        if (!project(x2, y2, z2)) return;
        if (n >= keys.length) grow();
        double dx = P[0] - ax, dy = P[1] - ay, depth = (az + P[2]) / 2;
        double l = Math.sqrt(dx * dx + dy * dy);
        if (l > W) return; // odcinek tuż przy kamerze
        sx[n] = (float) (ax + dx / 2); sy[n] = (float) (ay + dy / 2);
        len[n] = (float) (l * 1.25); // końce tekstury nachodzą na sąsiednie odcinki
        rad[n] = (float) Math.max(0.8, Math.min(40.0, width * focal / depth / 2.0));
        rot[n] = (float) Math.atan2(dy, dx);
        col[n] = (Math.min(255, alpha) << 24) | (rgb & 0xFFFFFF); glow[n] = 0f; spr[n] = Sprites.STREAK;
        keys[n] = ((long) (depth * 1000) << 32) | n;
        n++;
    }

    /** Odcinek [t0,t1] linii z zadanym krokiem między kropkami (rzadsze kropki = mniej rysowania). */
    public static void segment(double x1, double y1, double z1, double x2, double y2, double z2, double t0, double t1,
                               double size, double step, int rgb, double glowAmt) {
        double l = Math.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1) + (z2 - z1) * (z2 - z1)) * (t1 - t0);
        int steps = Math.max(1, (int) (l / step));
        for (int i = 0; i <= steps; i++) {
            double t = t0 + (t1 - t0) * i / steps;
            dot(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, z1 + (z2 - z1) * t, size, rgb, glowAmt);
        }
    }

    /** Ramka prostopadłościanu (12 krawędzi); corners=true rysuje tylko narożniki. */
    public static void box(double x0, double y0, double z0, double x1, double y1, double z1,
                           double size, double step, int rgb, double glowAmt, boolean corners) {
        double[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
        int[][] e = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] ed : e) {
            double[] a = c[ed[0]], b = c[ed[1]];
            if (corners) {
                segment(a[0], a[1], a[2], b[0], b[1], b[2], 0.0, 0.26, size, step, rgb, glowAmt);
                segment(a[0], a[1], a[2], b[0], b[1], b[2], 0.74, 1.0, size, step, rgb, glowAmt);
            } else segment(a[0], a[1], a[2], b[0], b[1], b[2], 0.0, 1.0, size, step, rgb, glowAmt);
        }
    }

    public static double camX() { return cx; } public static double camY() { return cy; } public static double camZ() { return cz; }
    public static double[] fwd() { return new double[]{fx, fy, fz}; }
    public static double[] right() { return new double[]{rx, ry, rz}; }
    public static double[] up() { return new double[]{ux, uy, uz}; }
    public static double screenFocal() { return focal; }
    public static int screenW() { return W; } public static int screenH() { return H; }
    /** Ostatni wynik project(): współrzędne ekranu. */
    public static double lastX() { return P[0]; } public static double lastY() { return P[1]; } public static double lastDepth() { return P[2]; }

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
        rad = Arrays.copyOf(rad, s); spr = Arrays.copyOf(spr, s); rot = Arrays.copyOf(rot, s); len = Arrays.copyOf(len, s); col = Arrays.copyOf(col, s); glow = Arrays.copyOf(glow, s);
    }

    /** Sortuje od najdalszych i wysyła wszystko jako jedną partię (jeden element GUI na klatkę). */
    public static void flush(GuiGraphics g) {
        if (shared) return;
        if (n == 0) return;
        if (n > 1) Arrays.sort(keys, 0, n);
        Quads q = new Quads();
        for (int k = n - 1; k >= 0; k--) {
            int i = (int) (keys[k] & 0xFFFFFFFFL);
            float r = rad[i];
            float x = sx[i], y = sy[i];
            if (spr[i] == Sprites.STREAK) {
                q.sprite(Sprites.STREAK, x, y, len[i], r * 2f, rot[i], col[i]);
                continue;
            }
            if (spr[i] != Sprites.DOT) {
                q.sprite(spr[i], x, y, r * 2f, r * 2f, rot[i], col[i]);
                continue;
            }
            if (glowOn && glow[i] > 0.05f && r > 1.4f) {
                int a = (int) Math.min(120, (40 * glow[i] + 24) * ((col[i] >>> 24) / 255f));
                float s = r * (4.2f + glow[i]);
                q.sprite(Sprites.ORB, x, y, s, s, 0f, (a << 24) | (col[i] & 0xFFFFFF));
            }
            if (r < 1.2f) q.fill(x - r, y - r, x + r, y + r, col[i], col[i]); // za małe, by tekstura coś wniosła
            else q.sprite(Sprites.DOT, x, y, r * 2.2f, r * 2.2f, 0f, col[i]);
        }
        q.submit(g);
        n = 0;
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
