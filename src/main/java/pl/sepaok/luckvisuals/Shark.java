package pl.sepaok.luckvisuals;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Rekin wyskakujący z ziemi i zjadający cel. Model to chmura punktów (własny, generowany kodem),
 * rzutowana ręcznie na ekran – dzięki temu da się go animować bez własnych modeli i shaderów.
 */
public final class Shark {
    private Shark() {}

    private static final int BODY = 0, UPPER = 1, LOWER = 2, TAIL = 3, DORSAL = 4, PECT = 5, EYE = 6, TOOTH_U = 7, TOOTH_L = 8, GILL = 9;
    private static final double SPACING = 0.085;
    private static final double HINGE_X = 0.55, HINGE_Y = -0.12;

    // ───────── model (lokalnie: x do przodu, y w górę, z w bok) ─────────
    private static float[] mx, my, mz, nx, ny, nz;
    private static byte[] part;
    private static int[] col;
    private static int count;

    private static final List<float[]> pts = new ArrayList<>();   // x,y,z,nx,ny,nz
    private static final List<int[]> meta = new ArrayList<>();    // part,color

    private static double radius(double x) {
        double q = (x + 1.5) / 3.0;
        if (q <= 0 || q >= 1) return 0.02;
        return Math.max(0.02, 0.47 * Math.pow(Math.sin(Math.PI * Math.pow(q, 0.72)), 0.75));
    }

    private static void add(int prt, int color, double x, double y, double z, double nxx, double nyy, double nzz) {
        pts.add(new float[]{(float) x, (float) y, (float) z, (float) nxx, (float) nyy, (float) nzz});
        meta.add(new int[]{prt, color});
    }

    private static int shade(int rgb, double k) {
        int r = (int) Math.min(255, ((rgb >> 16) & 255) * k), g = (int) Math.min(255, ((rgb >> 8) & 255) * k), b = (int) Math.min(255, (rgb & 255) * k);
        return (r << 16) | (g << 8) | b;
    }

    private static void fillTri(int prt, int color, double ax, double ay, double bx, double by, double cx, double cy, double z, double nzz) {
        double minX = Math.min(ax, Math.min(bx, cx)), maxX = Math.max(ax, Math.max(bx, cx));
        double minY = Math.min(ay, Math.min(by, cy)), maxY = Math.max(ay, Math.max(by, cy));
        double d = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy);
        if (Math.abs(d) < 1e-9) return;
        for (double x = minX; x <= maxX; x += SPACING * 0.8) {
            for (double y = minY; y <= maxY; y += SPACING * 0.8) {
                double l1 = ((by - cy) * (x - cx) + (cx - bx) * (y - cy)) / d;
                double l2 = ((cy - ay) * (x - cx) + (ax - cx) * (y - cy)) / d;
                if (l1 >= 0 && l2 >= 0 && l1 + l2 <= 1) {
                    add(prt, color, x, y, z, 0, 0, nzz);
                }
            }
        }
    }

    private static void build() {
        if (mx != null) return;
        final int DARK = 0x56636C, MID = 0x8E9CA6, BELLY = 0xD6DFE4, FIN = 0x4B5760, FIN2 = 0x76848D;

        // korpus
        for (double x = -1.5; x <= 1.5; x += SPACING) {
            double r = radius(x);
            int n = Math.max(6, (int) Math.ceil(2 * Math.PI * r / SPACING));
            for (int i = 0; i < n; i++) {
                double a = i * 2 * Math.PI / n;
                double cy = Math.cos(a), sz = Math.sin(a);
                double y = r * cy * 0.92, z = r * sz;
                int c = cy > 0.35 ? DARK : (cy > -0.35 ? MID : BELLY);
                int prt = BODY;
                if (x > HINGE_X) prt = (y < HINGE_Y * 0.4) ? LOWER : UPPER;
                add(prt, c, x, y, z, 0, cy, sz);
            }
        }
        // oczy
        for (int s = -1; s <= 1; s += 2) {
            double ex = 1.0, ey = 0.17, ez = s * (radius(ex) * 0.93);
            for (double dx = -0.03; dx <= 0.03; dx += 0.06) for (double dy = -0.03; dy <= 0.03; dy += 0.06)
                add(EYE, 0x05070A, ex + dx, ey + dy, ez, 0, 0, s);
        }
        // skrzela
        for (int s = -1; s <= 1; s += 2) {
            for (int k = 0; k < 3; k++) {
                double gx = 0.38 - k * 0.1;
                for (double gy = -0.14; gy <= 0.14; gy += 0.05)
                    add(GILL, 0x2E383E, gx, gy, s * radius(gx) * 0.95, 0, 0, s);
            }
        }
        // płetwa grzbietowa
        fillTri(DORSAL, FIN, -0.45, 0.40, 0.40, 0.42, -0.25, 1.28, 0.0, 1);
        fillTri(DORSAL, FIN, -0.45, 0.40, 0.40, 0.42, -0.25, 1.28, 0.03, 1);
        // płetwy piersiowe
        for (int s = -1; s <= 1; s += 2) {
            double zr = s * 0.40;
            double ax = 0.62, ay = -0.30, bx = 0.30, by = -0.34, cx = -0.12, cy = -0.95;
            for (double x = -0.2; x <= 0.7; x += SPACING * 0.8) for (double y = -1.0; y <= -0.28; y += SPACING * 0.8) {
                double d = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy);
                double l1 = ((by - cy) * (x - cx) + (cx - bx) * (y - cy)) / d;
                double l2 = ((cy - ay) * (x - cx) + (ax - cx) * (y - cy)) / d;
                if (l1 >= 0 && l2 >= 0 && l1 + l2 <= 1) {
                    double t = (-0.3 - y) / 0.7;
                    add(PECT, FIN2, x, y, zr + s * t * 0.55, 0, 0.3, s);
                }
            }
        }
        // płetwa ogonowa (dwa płaty)
        fillTri(TAIL, FIN, -1.40, 0.08, -1.40, -0.04, -2.15, 0.85, 0.0, 1);
        fillTri(TAIL, FIN, -1.40, 0.08, -1.95, 0.20, -2.15, 0.85, 0.0, 1);
        fillTri(TAIL, FIN, -1.40, -0.04, -1.40, 0.04, -1.95, -0.62, 0.0, 1);
        fillTri(TAIL, FIN, -1.40, -0.04, -1.80, -0.05, -1.95, -0.62, 0.0, 1);
        // zęby (parami: górne i dolne)
        for (double s = 0.06; s < 0.85; s += 0.1) {
            for (double z = -0.28; z <= 0.28; z += 0.14) {
                double zz = z * (1 - s * 0.55);
                add(TOOTH_U, 0xFFFFFF, HINGE_X + s, 0.01, zz, 0, -1, 0);
                add(TOOTH_U, 0xFFFFFF, HINGE_X + s, -0.04, zz, 0, -1, 0);
                add(TOOTH_L, 0xFFFFFF, HINGE_X + s + 0.04, -0.03, zz, 0, 1, 0);
                add(TOOTH_L, 0xFFFFFF, HINGE_X + s + 0.04, 0.02, zz, 0, 1, 0);
            }
        }

        count = pts.size();
        mx = new float[count]; my = new float[count]; mz = new float[count];
        nx = new float[count]; ny = new float[count]; nz = new float[count];
        part = new byte[count]; col = new int[count];
        for (int i = 0; i < count; i++) {
            float[] p = pts.get(i); int[] m = meta.get(i);
            mx[i] = p[0]; my[i] = p[1]; mz[i] = p[2]; nx[i] = p[3]; ny[i] = p[4]; nz[i] = p[5];
            part[i] = (byte) m[0]; col[i] = m[1];
        }
        pts.clear(); meta.clear();
    }

    // ───────── stan animacji ─────────
    private static long[] bk; private static float[] bx, by, bs; private static int[] bc;
    private static boolean active;
    private static long start;
    private static long durationMs;
    private static double ax, ay, az;     // kotwica (miejsce zabójstwa, poziom ziemi)
    private static double hx, hz;         // kierunek skoku (poziomy, jednostkowy)
    private static boolean splashed, bitten;
    private static final Random RNG = new Random();

    public static long biteDelayMs() {
        return (long) (Modules.SHARK.n("speed").value > 0 ? 2300 / Modules.SHARK.n("speed").value * 0.5 : 1150);
    }

    public static boolean isActive() { return active; }

    public static void start(Minecraft mc, LivingEntity e) {
        build();
        Module m = Modules.SHARK;
        ax = e.getX(); ay = e.getY(); az = e.getZ();
        // skaczemy bokiem względem kamery, żeby widać było sylwetkę
        Camera cam = mc.gameRenderer.getMainCamera();
        double yaw = Math.toRadians(cam.yRot());
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double sign = RNG.nextBoolean() ? 1 : -1;
        hx = rx * sign; hz = rz * sign;
        durationMs = (long) (2300 / m.n("speed").value);
        start = System.currentTimeMillis();
        active = true; splashed = false; bitten = false;
    }

    private static double ease(double t) { return t * t * (3 - 2 * t); }

    /** Otwarcie szczęk (rad) w funkcji czasu τ. */
    private static double jaw(double t, double max) {
        if (t < 0.18) return 0;
        if (t < 0.46) return max * ease((t - 0.18) / 0.28);
        if (t < 0.52) return max * (1 - ease((t - 0.46) / 0.06));
        return 0;
    }

    private static void sound(Object s, float pitch) {
        Module m = Modules.SHARK;
        if (m.b("sound").value) Sfx.play(s, m.n("volume").f(), pitch);
    }

    public static void render(GuiGraphics g, Minecraft mc) {
        if (!active || mc.level == null || mc.player == null) return;
        Module m = Modules.SHARK;
        long now = System.currentTimeMillis();
        double t = (now - start) / (double) durationMs;
        if (t >= 1.0) { active = false; return; }

        double sc = m.n("scale").value;
        double D = 5.2 * sc;
        double apexY = ay + 1.15 * sc;
        double depth = 2.2 * sc;

        // zdarzenia jednorazowe
        if (!splashed && t > 0.04) {
            splashed = true;
            sound(SoundEvents.GENERIC_SPLASH, 0.7f);
            if (m.b("dirt").value) {
                BlockParticleOption dirt = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState());
                double px = ax - hx * 2.2 * sc, pz = az - hz * 2.2 * sc;
                for (int i = 0; i < 40; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2, r = RNG.nextDouble() * 0.9;
                    mc.level.addParticle(dirt, px + Math.cos(a) * r, ay + 0.1, pz + Math.sin(a) * r,
                            Math.cos(a) * 0.12, 0.25 + RNG.nextDouble() * 0.25, Math.sin(a) * 0.12);
                }
            }
        }
        if (!bitten && t > 0.5) {
            bitten = true;
            sound(SoundEvents.PLAYER_ATTACK_STRONG, 0.55f);
            sound(SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 0.6f);
        }

        // ścieżka środka rekina (łuk wyskoku)
        double[] c0 = centre(t, sc, D, apexY, depth);
        double[] c1 = centre(Math.min(1.0, t + 0.01), sc, D, apexY, depth);
        double[] cm = centre(Math.max(0.0, t - 0.01), sc, D, apexY, depth);
        double tx = c1[0] - cm[0], ty = c1[1] - cm[1], tz = c1[2] - cm[2];
        double tl = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (tl < 1e-6) return;
        tx /= tl; ty /= tl; tz /= tl;
        // wektory lokalne: u = tangens, w = bok, v = góra
        double wx = ty * 0 - tz * 1, wy = tz * 0 - tx * 0, wz = tx * 1 - ty * 0; // u × (0,1,0)
        double wl = Math.sqrt(wx * wx + wy * wy + wz * wz);
        if (wl < 1e-6) { wx = 1; wy = 0; wz = 0; wl = 1; }
        wx /= wl; wy /= wl; wz /= wl;
        double vx = wy * tz - wz * ty, vy = wz * tx - wx * tz, vz = wx * ty - wy * tx;

        // kamera
        Camera cam = mc.gameRenderer.getMainCamera();
        Vec3 cp = cam.position();
        double yaw = Math.toRadians(cam.yRot()), pitch = Math.toRadians(cam.xRot());
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), ry = 0, rz = -Math.sin(yaw);
        double ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx;
        int W = g.guiWidth(), H = g.guiHeight();
        double fov = Math.toRadians(mc.options.fov().get());
        double focal = (H / 2.0) / Math.tan(fov / 2.0);

        double open = jaw(t, m.n("jaw").value);
        double wag = Math.sin(now / 90.0) * 0.32;
        boolean natural = m.m("color").index == 0;
        int accent = Theme.accentRgb();

        int need = count + 600;
        if (bk == null || bk.length < need) { bk = new long[need]; bx = new float[need]; by = new float[need]; bc = new int[need]; bs = new float[need]; }
        long[] keys = bk; float[] sxs = bx, sys = by; int[] cols = bc; float[] sizes = bs;
        int n = 0;
        int stride = Math.max(1, 3 - Modules.PERFORMANCE.m("quality").index);

        double lx0 = 0.35, ly0 = 0.85, lz0 = 0.40;
        double ll = Math.sqrt(lx0 * lx0 + ly0 * ly0 + lz0 * lz0);
        lx0 /= ll; ly0 /= ll; lz0 /= ll;

        for (int i = 0; i < count; i += stride) {
            double x = mx[i], y = my[i], z = mz[i];
            double nxx = nx[i], nyy = ny[i], nzz = nz[i];
            int p = part[i];
            double jawA = 0;
            if (p == UPPER || p == TOOTH_U) jawA = open * 0.45;
            else if (p == LOWER || p == TOOTH_L) jawA = -open * 0.65;
            if (jawA != 0) {
                double dx = x - HINGE_X, dy = y - HINGE_Y, cs = Math.cos(jawA), sn = Math.sin(jawA);
                x = HINGE_X + dx * cs - dy * sn; y = HINGE_Y + dx * sn + dy * cs;
                double nx2 = nxx * cs - nyy * sn, ny2 = nxx * sn + nyy * cs; nxx = nx2; nyy = ny2;
            }
            if (p == TAIL || x < -1.0) {
                double k = p == TAIL ? 1.0 : Math.min(1.0, (-1.0 - x) / 0.5);
                double b = wag * k, cs = Math.cos(b), sn = Math.sin(b);
                double dx = x + 1.3;
                double nxl = -1.3 + dx * cs + z * sn, nzl = -dx * sn + z * cs;
                x = nxl; z = nzl;
            }
            // pozycja świata (na początku przesuwamy punkt o skalę)
            double wxp = c0[0] + sc * (x * tx + y * vx + z * wx);
            double wyp = c0[1] + sc * (x * ty + y * vy + z * wy);
            double wzp = c0[2] + sc * (x * tz + y * vz + z * wz);
            if (wyp < ay) continue; // pod ziemią – ukryte

            double ddx = wxp - cp.x, ddy = wyp - cp.y, ddz = wzp - cp.z;
            double zc = ddx * fx + ddy * fy + ddz * fz;
            if (zc < 0.15) continue;
            double xc = ddx * rx + ddy * ry + ddz * rz, yc = ddx * ux + ddy * uy + ddz * uz;
            float sx = (float) (W / 2.0 + xc / zc * focal), sy = (float) (H / 2.0 - yc / zc * focal);
            if (sx < -20 || sx > W + 20 || sy < -20 || sy > H + 20) continue;

            // oświetlenie
            double wnx = nxx * tx + nyy * vx + nzz * wx, wny = nxx * ty + nyy * vy + nzz * wy, wnz = nxx * tz + nyy * vz + nzz * wz;
            double dot = wnx * lx0 + wny * ly0 + wnz * lz0;
            double br = 0.55 + 0.45 * Math.abs(dot);
            int base = col[i];
            if (!natural && (p == BODY || p == UPPER || p == LOWER || p == DORSAL || p == TAIL || p == PECT)) {
                base = Theme.mix(0xFF000000 | base, 0xFF000000 | accent, 0.55f);
            }
            int rgb = shade(base & 0xFFFFFF, br);
            float size = (float) (SPACING * sc * focal / zc * 1.35 * (stride > 1 ? 1.0 + 0.3 * stride : 1.0));
            if (p == TOOTH_U || p == TOOTH_L) size *= 0.8f;
            keys[n] = ((long) (zc * 1000) << 32) | n;
            sxs[n] = sx; sys[n] = sy; cols[n] = 0xFF000000 | rgb; sizes[n] = size;
            n++;
        }

        // wnętrze paszczy (czerwone), rysowane tylko gdy otwarta
        if (open > 0.12) {
            double ca = Math.cos(open * 0.45), sa = Math.sin(open * 0.45), cb = Math.cos(-open * 0.65), sb = Math.sin(-open * 0.65);
            for (double s = 0.0; s <= 0.8; s += 0.1) {
                double ux1 = HINGE_X + s * ca, uy1 = HINGE_Y + s * sa;
                double lx1 = HINGE_X + s * cb, ly1 = HINGE_Y + s * sb;
                for (double q = 0; q <= 1.0; q += 0.2) {
                    for (double z = -0.26; z <= 0.26; z += 0.13) {
                        double x = ux1 + (lx1 - ux1) * q, y = uy1 + (ly1 - uy1) * q, zz = z * (1 - s * 0.5);
                        if (n >= keys.length) break;
                        double wxp = c0[0] + sc * (x * tx + y * vx + zz * wx);
                        double wyp = c0[1] + sc * (x * ty + y * vy + zz * wy);
                        double wzp = c0[2] + sc * (x * tz + y * vz + zz * wz);
                        if (wyp < ay) continue;
                        double ddx = wxp - cp.x, ddy = wyp - cp.y, ddz = wzp - cp.z;
                        double zc = ddx * fx + ddy * fy + ddz * fz;
                        if (zc < 0.15) continue;
                        double xc = ddx * rx + ddy * ry + ddz * rz, yc = ddx * ux + ddy * uy + ddz * uz;
                        keys[n] = ((long) (zc * 1000 + 3) << 32) | n;
                        sxs[n] = (float) (W / 2.0 + xc / zc * focal); sys[n] = (float) (H / 2.0 - yc / zc * focal);
                        cols[n] = 0xFF000000 | shade(0xB02A38, 0.65 + 0.35 * (1 - s)); sizes[n] = (float) (SPACING * sc * focal / zc * 1.4);
                        n++;
                    }
                }
            }
        }

        Arrays.sort(keys, 0, n);
        for (int k = n - 1; k >= 0; k--) { // od najdalszych do najbliższych
            int idx = (int) (keys[k] & 0xFFFFFFFFL);
            float r = Math.max(0.8f, sizes[idx] / 2f);
            int x1 = Math.round(sxs[idx] - r), y1 = Math.round(sys[idx] - r);
            int x2 = Math.max(x1 + 1, Math.round(sxs[idx] + r)), y2 = Math.max(y1 + 1, Math.round(sys[idx] + r));
            g.fill(x1, y1, x2, y2, cols[idx]);
        }
    }

    private static double[] centre(double t, double sc, double D, double apexY, double depth) {
        double u = 2 * t - 1;
        double s = u * D / 2 - 1.2 * sc;
        double y = apexY - (apexY - (ay - depth)) * u * u;
        return new double[]{ax + hx * s, y, az + hz * s};
    }
}
