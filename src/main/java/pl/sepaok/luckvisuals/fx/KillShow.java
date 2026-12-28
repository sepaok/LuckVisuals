package pl.sepaok.luckvisuals.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import pl.sepaok.luckvisuals.Sfx;
import pl.sepaok.luckvisuals.gfx.Quads;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Animacje zabójstw: Bitcoin, UFO, czarna dziura i nagrobek. Bryły rzutowane na ekran; ofiara reaguje na animację. */
public final class KillShow {
    private KillShow() {}

    public static final String[] NAMES = {"Bitcoin", "UFO", "Czarna dziura", "Nagrobek", "Losowo"};
    private static final Random R = new Random();

    private static int kind = -1;
    private static long start;
    private static double ax, ay, az;
    private static String victim = "";
    private static boolean hit;

    private record Face(float[] xy, double depth, int argb) {}
    private static final List<Face> faces = new ArrayList<>();

    public static void clear() { kind = -1; }

    public static void start(LivingEntity e) {
        Module m = Modules.KILL_ANIM;
        kind = m.m("style").index == 4 ? R.nextInt(4) : m.m("style").index;
        start = System.currentTimeMillis();
        ax = e.getX(); ay = e.getY(); az = e.getZ();
        victim = e.getName().getString();
        hit = false;
        if (kind == 1) sound(SoundEvents.BEACON_ACTIVATE, 1.6f);
        if (kind == 2) sound(SoundEvents.ENDERMAN_TELEPORT, 0.5f);
        if (kind == 3) sound(SoundEvents.BELL_BLOCK, 0.6f);
    }

    private static void sound(Object s, float pitch) {
        Module m = Modules.KILL_ANIM;
        if (m.b("sound").value) Sfx.play(s, m.n("volume").f(), pitch);
    }

    private static double age() { return (System.currentTimeMillis() - start) / 1000.0; }

    private static double clamp(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    /** Przekształca umierającą ofiarę (spłaszczenie, porwanie, wciągnięcie, zapadnięcie). true = trzeba zrobić popPose. */
    public static boolean transform(LivingEntityRenderState s, PoseStack pose) {
        if (kind < 0 || s.deathTime <= 0) return false;
        double dx = s.x - ax, dy = s.y - ay, dz = s.z - az;
        if (dx * dx + dy * dy + dz * dz > 6) return false;
        double t = age();
        pose.pushPose();
        switch (kind) {
            case 0 -> { if (t > 0.45) pose.scale(1.8f, 0.05f, 1.8f); }
            case 1 -> {
                double k = clamp((t - 0.3) / 0.7);
                pose.translate(0.0, k * k * 3.6, 0.0);
                pose.mulPose(Axis.YP.rotationDegrees((float) (k * 540)));
            }
            case 2 -> {
                double k = clamp(t / 0.9);
                pose.translate(0.0, k * 1.2, 0.0);
                pose.mulPose(Axis.YP.rotationDegrees((float) (k * k * 900)));
                float sc = (float) Math.max(0.03, 1 - k * k);
                pose.scale(sc, sc, sc);
            }
            default -> pose.translate(0.0, -clamp(t / 0.8) * 2.1, 0.0);
        }
        return true;
    }

    // ───────── bryły ─────────
    /** Wielokąt 3- lub 4-kątny w świecie: punkty jako x,y,z po kolei. */
    private static void face(int argb, double... p) {
        int n = p.length / 3;
        float[] xy = new float[8];
        double depth = 0;
        for (int i = 0; i < n; i++) {
            if (!Fx3D.projectFree(p[i * 3], p[i * 3 + 1], p[i * 3 + 2])) return;
            xy[i * 2] = (float) Fx3D.lastX(); xy[i * 2 + 1] = (float) Fx3D.lastY();
            depth += Fx3D.lastDepth();
        }
        if (n == 3) { xy[6] = xy[4]; xy[7] = xy[5]; }
        faces.add(new Face(xy, depth / n, argb));
    }

    private static int argb(int rgb, double alpha) { return ((int) (clamp(alpha) * 255) << 24) | (rgb & 0xFFFFFF); }

    /** Gruba linia w świecie jako wstążka zwrócona do kamery. */
    private static void beam(double x1, double y1, double z1, double x2, double y2, double z2, double width, int c) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        double vx = x1 - Fx3D.camX(), vy = y1 - Fx3D.camY(), vz = z1 - Fx3D.camZ();
        double sx = dy * vz - dz * vy, sy = dz * vx - dx * vz, sz = dx * vy - dy * vx;
        double len = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (len < 1e-6) return;
        double k = width / 2 / len;
        sx *= k; sy *= k; sz *= k;
        face(c, x1 - sx, y1 - sy, z1 - sz, x1 + sx, y1 + sy, z1 + sz, x2 + sx, y2 + sy, z2 + sz, x2 - sx, y2 - sy, z2 - sz);
    }

    private static void groundRing(double r, double width, int c) {
        for (int i = 0; i < 36; i++) {
            double a = i * Math.PI / 18, b = (i + 1) * Math.PI / 18;
            face(c, ax + Math.cos(a) * r, ay + 0.05, az + Math.sin(a) * r, ax + Math.cos(b) * r, ay + 0.05, az + Math.sin(b) * r,
                    ax + Math.cos(b) * (r + width), ay + 0.05, az + Math.sin(b) * (r + width), ax + Math.cos(a) * (r + width), ay + 0.05, az + Math.sin(a) * (r + width));
        }
    }

    public static void render(GuiGraphics g, Minecraft mc) {
        if (kind < 0 || mc.level == null) return;
        double t = age();
        double life = kind == 0 ? 3.0 : kind == 3 ? 4.0 : 2.0;
        if (t > life || !Modules.KILL_ANIM.on()) { kind = -1; return; }
        Fx3D.begin(g, mc);
        faces.clear();
        double sc = Modules.KILL_ANIM.n("scale").value;
        double fade = clamp((life - t) / 0.4);
        switch (kind) {
            case 0 -> bitcoin(t, sc, fade);
            case 1 -> ufo(t, sc, fade);
            case 2 -> blackHole(t, sc, fade);
            default -> grave(t, sc, fade);
        }
        faces.sort(Comparator.comparingDouble((Face f) -> f.depth).reversed());
        Quads q = new Quads();
        for (Face f : faces) {
            float[] v = f.xy;
            q.poly(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], f.argb, f.argb, f.argb, f.argb);
        }
        q.submit(g);
        if (kind == 3 && t > 0.7 && Fx3D.projectFree(ax, ay + 1.15 * sc, az) && Fx3D.lastDepth() > 1) {
            float s = (float) Math.min(3.0, Fx3D.screenFocal() * 0.022 * sc / Fx3D.lastDepth());
            g.pose().pushMatrix();
            g.pose().translate((float) Fx3D.lastX(), (float) Fx3D.lastY());
            g.pose().scale(s, s);
            int a = argb(0x15181A, fade);
            g.drawString(mc.font, "R.I.P.", -mc.font.width("R.I.P.") / 2, -9, a, false);
            g.drawString(mc.font, victim, -mc.font.width(victim) / 2, 2, a, false);
            g.pose().popMatrix();
        }
    }

    private static void impact(int color, double radius) {
        hit = true;
        BlockPulse.spawn(ax, ay, az, color, radius, 1.6);
    }

    private static void bitcoin(double t, double sc, double fade) {
        double r = 1.7 * sc, thick = 0.22 * sc;
        double fall = clamp(t / 0.45);
        // spada, wbija się płasko w cel i zostaje jako gigantyczna moneta lekko w ziemi
        double cy = ay + 0.25 * sc + (1 - fall * fall) * 16;
        double sink = clamp((t - 2.2) / 0.8) * 0.6;
        cy -= sink;
        double spin = (1 - fall) * 7;
        // płaszczyzna monety: podczas lotu pionowa i wiruje, przed uderzeniem kładzie się płasko
        double lay = clamp((fall - 0.55) / 0.45);
        double camYaw = Math.atan2(Fx3D.camZ() - az, Fx3D.camX() - ax);
        double ux = -Math.sin(camYaw + spin), uz = Math.cos(camYaw + spin);
        double fx = Math.cos(camYaw + spin), fz = Math.sin(camYaw + spin);
        double tilt = lay * Math.PI / 2 * 0.93;
        double[] u = {ux, 0, uz};
        double[] v = {-fx * Math.sin(tilt), Math.cos(tilt), -fz * Math.sin(tilt)};
        double[] n = {fx * Math.cos(tilt), Math.sin(tilt), fz * Math.cos(tilt)};
        int seg = 28;
        for (int i = 0; i < seg; i++) {
            double a = i * Math.PI * 2 / seg, b = (i + 1) * Math.PI * 2 / seg;
            double[] pa = coin(u, v, n, cy, Math.cos(a) * r, Math.sin(a) * r, thick), pb = coin(u, v, n, cy, Math.cos(b) * r, Math.sin(b) * r, thick);
            double[] qa = coin(u, v, n, cy, Math.cos(a) * r, Math.sin(a) * r, -thick), qb = coin(u, v, n, cy, Math.cos(b) * r, Math.sin(b) * r, -thick);
            double light = 0.72 + 0.28 * Math.sin(a + 0.8);
            face(argb(Fx3D.shade(0xC9851A, light), fade), pa[0], pa[1], pa[2], pb[0], pb[1], pb[2], qb[0], qb[1], qb[2], qa[0], qa[1], qa[2]);
            double[] c = coin(u, v, n, cy, 0, 0, thick);
            face(argb(Fx3D.shade(0xF7A81B, 0.92 + 0.12 * Math.sin(a * 1 + 2)), fade), c[0], c[1], c[2], pa[0], pa[1], pa[2], pb[0], pb[1], pb[2]);
            double[] ia = coin(u, v, n, cy, Math.cos(a) * r * 0.82, Math.sin(a) * r * 0.82, thick + 0.01), ib = coin(u, v, n, cy, Math.cos(b) * r * 0.82, Math.sin(b) * r * 0.82, thick + 0.01);
            double[] oa = coin(u, v, n, cy, Math.cos(a) * r * 0.90, Math.sin(a) * r * 0.90, thick + 0.01), ob = coin(u, v, n, cy, Math.cos(b) * r * 0.90, Math.sin(b) * r * 0.90, thick + 0.01);
            face(argb(0xFFD873, fade), ia[0], ia[1], ia[2], ib[0], ib[1], ib[2], ob[0], ob[1], ob[2], oa[0], oa[1], oa[2]);
        }
        // znak ₿: prostokąty w układzie monety (jednostki = promień)
        double[][] bars = {{-0.28, -0.46, -0.14, 0.46}, {-0.38, 0.34, 0.14, 0.46}, {-0.38, -0.46, 0.14, -0.34}, {-0.20, -0.06, 0.14, 0.06},
                {0.14, 0.06, 0.28, 0.34}, {0.20, -0.34, 0.34, -0.06}, {-0.12, 0.46, -0.03, 0.62}, {0.06, 0.46, 0.15, 0.62},
                {-0.12, -0.62, -0.03, -0.46}, {0.06, -0.62, 0.15, -0.46}};
        for (double[] k : bars) {
            double[] a = coin(u, v, n, cy, k[0] * r, k[1] * r, thick + 0.03), b = coin(u, v, n, cy, k[2] * r, k[1] * r, thick + 0.03),
                    c = coin(u, v, n, cy, k[2] * r, k[3] * r, thick + 0.03), d = coin(u, v, n, cy, k[0] * r, k[3] * r, thick + 0.03);
            face(argb(0xFFF6DA, fade), a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2], d[0], d[1], d[2]);
        }
        if (fall >= 1) {
            if (!hit) {
                impact(0xF7A81B, 7 * sc);
                sound(SoundEvents.ANVIL_LAND, 0.55f);
                sound(SoundEvents.GENERIC_EXPLODE, 0.7f);
            }
            double k = t - 0.45;
            if (k < 0.8) groundRing(r + k * 7 * sc, 0.35 * (1 - k / 0.8), argb(0xFFE7A8, 0.8 * (1 - k / 0.8)));
            Random rr = new Random(start);
            for (int i = 0; i < 14; i++) { // pęknięcia
                double a = i * Math.PI / 7 + rr.nextDouble() * 0.3, len = r + 0.8 + rr.nextDouble() * 2.2 * sc;
                double mid = a + (rr.nextDouble() - 0.5) * 0.35, m = r * 0.8 + (len - r * 0.8) * 0.55;
                double x0 = ax + Math.cos(a) * r * 0.8, z0 = az + Math.sin(a) * r * 0.8, x1 = ax + Math.cos(mid) * m, z1 = az + Math.sin(mid) * m;
                beam(x0, ay + 0.03, z0, x1, ay + 0.03, z1, 0.13, argb(0x17100A, 0.85 * fade));
                beam(x1, ay + 0.03, z1, ax + Math.cos(a) * len, ay + 0.03, az + Math.sin(a) * len, 0.07, argb(0x17100A, 0.85 * fade));
            }
            for (int i = 0; i < 26; i++) { // odłamki
                double a = rr.nextDouble() * Math.PI * 2, speed = 2 + rr.nextDouble() * 4, up = 3 + rr.nextDouble() * 4;
                double y = ay + up * k - 6 * k * k;
                if (y < ay) continue;
                double x = ax + Math.cos(a) * (r * 0.7 + speed * k), z = az + Math.sin(a) * (r * 0.7 + speed * k), s = 0.06 + rr.nextDouble() * 0.12;
                beam(x, y - s, z, x, y + s, z, s * 2, argb(i % 3 == 0 ? 0xF7A81B : 0x6B5338, fade));
            }
        }
    }

    private static double[] coin(double[] u, double[] v, double[] n, double cy, double a, double b, double c) {
        return new double[]{ax + u[0] * a + v[0] * b + n[0] * c, cy + u[1] * a + v[1] * b + n[1] * c, az + u[2] * a + v[2] * b + n[2] * c};
    }

    private static void ufo(double t, double sc, double fade) {
        double in = clamp(t / 0.3), leave = clamp((t - 1.25) / 0.6);
        double y = ay + 4.6 + (1 - in) * (1 - in) * 10 + leave * leave * leave * 30;
        double x = ax + leave * leave * 10, z = az;
        // profil spodka: (promień, wysokość, kolor)
        double[][] prof = {{0.02, -0.28, 0x35404C}, {0.9, -0.22, 0x5B6B7A}, {1.7, 0.02, 0xB9CBD9}, {0.8, 0.26, 0x8FA3B5}, {0.62, 0.34, 0x66F2E0}, {0.42, 0.66, 0x9CFFF2}, {0.02, 0.80, 0xE8FFFC}};
        int seg = 22;
        for (int j = 0; j + 1 < prof.length; j++)
            for (int i = 0; i < seg; i++) {
                double a = i * Math.PI * 2 / seg, b = (i + 1) * Math.PI * 2 / seg;
                double r0 = prof[j][0] * sc, r1 = prof[j + 1][0] * sc, y0 = y + prof[j][1] * sc, y1 = y + prof[j + 1][1] * sc;
                face(argb(Fx3D.shade((int) prof[j + 1][2], 0.8 + 0.22 * Math.sin(a + 0.6)), j >= 4 ? 0.8 : 1),
                        x + Math.cos(a) * r0, y0, z + Math.sin(a) * r0, x + Math.cos(b) * r0, y0, z + Math.sin(b) * r0,
                        x + Math.cos(b) * r1, y1, z + Math.sin(b) * r1, x + Math.cos(a) * r1, y1, z + Math.sin(a) * r1);
            }
        for (int i = 0; i < 10; i++) { // lampki
            double a = i * Math.PI / 5 + t * 3, r = 1.62 * sc;
            double px = x + Math.cos(a) * r, pz = z + Math.sin(a) * r;
            beam(px, y - 0.06, pz, px, y + 0.10, pz, 0.16, argb((i + (int) (t * 8)) % 2 == 0 ? 0x5CFF9A : 0xFF5CD0, 1));
        }
        double on = clamp((t - 0.25) / 0.15) * (1 - clamp((t - 1.1) / 0.15));
        if (on > 0.01) {
            for (int i = 0; i < seg; i++) {
                double a = i * Math.PI * 2 / seg, b = (i + 1) * Math.PI * 2 / seg, top = 0.55 * sc, bot = 1.4 * sc;
                face(argb(0x7DFFE9, 0.14 * on), x + Math.cos(a) * top, y - 0.25, z + Math.sin(a) * top, x + Math.cos(b) * top, y - 0.25, z + Math.sin(b) * top,
                        ax + Math.cos(b) * bot, ay + 0.02, az + Math.sin(b) * bot, ax + Math.cos(a) * bot, ay + 0.02, az + Math.sin(a) * bot);
            }
            for (int i = 0; i < 3; i++) {
                double k = (t * 1.4 + i / 3.0) % 1.0;
                double ry = ay + k * (y - ay), r = (1.4 - 0.85 * k) * sc;
                for (int s = 0; s < 24; s++) {
                    double a = s * Math.PI / 12, b = (s + 1) * Math.PI / 12;
                    beam(ax + Math.cos(a) * r, ry, az + Math.sin(a) * r, ax + Math.cos(b) * r, ry, az + Math.sin(b) * r, 0.05, argb(0xC8FFF6, 0.6 * on));
                }
            }
            if (!hit) impact(0x5CF0D8, 3.5 * sc);
        }
    }

    private static void blackHole(double t, double sc, double fade) {
        double grow = clamp(t / 0.3), collapse = clamp((t - 1.3) / 0.25);
        double r = 0.75 * sc * grow * (1 - collapse);
        double cy = ay + 1.3;
        double[] rt = Fx3D.right(), up = Fx3D.up();
        if (r > 0.02) {
            for (int layer = 0; layer < 2; layer++) {
                double rr = layer == 0 ? r * 1.22 : r;
                int c = layer == 0 ? argb(0xC9A2FF, 0.9) : argb(0x020103, 1);
                for (int i = 0; i < 30; i++) {
                    double a = i * Math.PI / 15, b = (i + 1) * Math.PI / 15;
                    face(c, ax, cy, az,
                            ax + (rt[0] * Math.cos(a) + up[0] * Math.sin(a)) * rr, cy + (rt[1] * Math.cos(a) + up[1] * Math.sin(a)) * rr, az + (rt[2] * Math.cos(a) + up[2] * Math.sin(a)) * rr,
                            ax + (rt[0] * Math.cos(b) + up[0] * Math.sin(b)) * rr, cy + (rt[1] * Math.cos(b) + up[1] * Math.sin(b)) * rr, az + (rt[2] * Math.cos(b) + up[2] * Math.sin(b)) * rr);
                }
            }
        }
        Random rr = new Random(start);
        for (int i = 0; i < 70; i++) { // dysk akrecyjny i wciągane drobiny
            double orbit = (1.0 + rr.nextDouble() * 2.0) * sc, ph = rr.nextDouble() * Math.PI * 2;
            double pull = 1 - clamp(t / 1.5 - rr.nextDouble() * 0.3) * 0.75;
            double rad = orbit * pull * grow * (1 - collapse);
            double a = ph + t * (7 / (0.5 + rad));
            double x0 = ax + Math.cos(a) * rad, z0 = az + Math.sin(a) * rad, y0 = cy + Math.sin(a) * rad * 0.28;
            double b = a - 0.35;
            beam(x0, y0, z0, ax + Math.cos(b) * rad, cy + Math.sin(b) * rad * 0.28, az + Math.sin(b) * rad, 0.07,
                    argb(Fx3D.blend(0x7A3CFF, 0xFFC27A, rr.nextDouble()), 0.85 * grow * (1 - collapse)));
        }
        if (collapse > 0) {
            if (!hit) { impact(0xA66CFF, 5 * sc); sound(SoundEvents.GENERIC_EXPLODE, 1.5f); }
            double k = clamp((t - 1.3) / 0.6);
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12, in = k * 3 * sc, out = in + (1 - k) * 1.6 * sc;
                double cx1 = rt[0] * Math.cos(a) + up[0] * Math.sin(a), cy1 = rt[1] * Math.cos(a) + up[1] * Math.sin(a), cz1 = rt[2] * Math.cos(a) + up[2] * Math.sin(a);
                beam(ax + cx1 * in, cy + cy1 * in, az + cz1 * in, ax + cx1 * out, cy + cy1 * out, az + cz1 * out, 0.09, argb(0xE5D4FF, 1 - k));
            }
        }
    }

    private static void box(double x0, double y0, double z0, double x1, double y1, double z1, double[] rt, double[] fw, int rgb, double alpha) {
        // x = w bok (rt), z = w głąb (fw), y = wysokość nad ziemią
        double[][] c = new double[8][];
        for (int i = 0; i < 8; i++) {
            double x = (i & 1) == 0 ? x0 : x1, y = (i & 2) == 0 ? y0 : y1, z = (i & 4) == 0 ? z0 : z1;
            c[i] = new double[]{ax + rt[0] * x + fw[0] * z, ay + y, az + rt[2] * x + fw[2] * z};
        }
        int[][] f = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 4, 6, 2}, {1, 5, 7, 3}, {2, 3, 7, 6}};
        double[] light = {1.0, 0.55, 0.7, 0.7, 1.2};
        for (int i = 0; i < f.length; i++) {
            double[] a = c[f[i][0]], b = c[f[i][1]], d = c[f[i][2]], e = c[f[i][3]];
            face(argb(Fx3D.shade(rgb, light[i]), alpha), a[0], a[1], a[2], b[0], b[1], b[2], d[0], d[1], d[2], e[0], e[1], e[2]);
        }
    }

    private static double graveYaw;
    private static long graveFor;

    private static void grave(double t, double sc, double fade) {
        if (graveFor != start) { graveFor = start; graveYaw = Math.atan2(Fx3D.camZ() - az, Fx3D.camX() - ax); }
        double[] fw = {Math.cos(graveYaw), 0, Math.sin(graveYaw)}; // w stronę kamery
        double[] rt = {-Math.sin(graveYaw), 0, Math.cos(graveYaw)};
        double rise = clamp((t - 0.25) / 0.6);
        double h = rise * rise * (3 - 2 * rise);
        double lift = -(1 - h) * 1.8 * sc;
        box(-0.85 * sc, 0, -0.45 * sc, 0.85 * sc, 0.14 * sc, 0.75 * sc, rt, fw, 0x3E2E1F, fade);
        if (rise <= 0) return;
        box(-0.6 * sc, Math.max(0, lift), -0.14 * sc, 0.6 * sc, Math.max(0.02, 1.4 * sc + lift), 0.12 * sc, rt, fw, 0x8D9499, fade);
        box(-0.42 * sc, Math.max(0, 1.4 * sc + lift), -0.14 * sc, 0.42 * sc, Math.max(0.02, 1.68 * sc + lift), 0.12 * sc, rt, fw, 0x8D9499, fade);
        if (!hit && rise >= 1) impact(0x8FD8A8, 2.5 * sc);
        for (int side = -1; side <= 1; side += 2) { // znicze
            double x = side * 0.62 * sc, z = 0.5 * sc;
            box(x - 0.09 * sc, 0.14 * sc, z - 0.09 * sc, x + 0.09 * sc, 0.42 * sc, z + 0.09 * sc, rt, fw, side < 0 ? 0xB03030 : 0x2F8F55, fade);
            double fx = ax + rt[0] * x + fw[0] * z, fz = az + rt[2] * x + fw[2] * z, flick = Math.sin(t * 17 + side) * 0.04;
            beam(fx, ay + 0.43 * sc, fz, fx, ay + (0.62 + flick) * sc, fz, 0.09 * sc, argb(0xFFB040, fade));
            beam(fx, ay + 0.45 * sc, fz, fx, ay + (0.55 + flick) * sc, fz, 0.04 * sc, argb(0xFFF2B0, fade));
        }
    }
}
