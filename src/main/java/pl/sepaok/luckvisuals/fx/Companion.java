package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Companion: mały, świecący towarzysz krążący przy graczu. */
public final class Companion {
    private Companion() {}

    private static double cx, cy, cz;
    private static boolean init;
    private static long last;
    private static Meshes.Mesh ball;

    public static void reset() { init = false; }

    public static void render(Minecraft mc, float partial) {
        Module m = Modules.COMPANION;
        Player p = mc.player;
        if (!m.on() || p == null) return;
        if (ball == null) ball = Meshes.sphere(48);
        long now = System.currentTimeMillis();
        double t = now / 1000.0;
        double px = Mth.lerp(partial, p.xo, p.getX()), py = Mth.lerp(partial, p.yo, p.getY()), pz = Mth.lerp(partial, p.zo, p.getZ());
        double yaw = Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot));
        double rtx = -Math.cos(yaw), rtz = -Math.sin(yaw), fwx = -Math.sin(yaw), fwz = Math.cos(yaw);
        double side = m.n("side").value, bob = Math.sin(t * 2.0) * 0.12;
        double tx = px + rtx * side - fwx * 0.25, tz = pz + rtz * side - fwz * 0.25;
        double ty = py + p.getBbHeight() + m.n("height").value + bob;
        if (!init || Math.abs(cx - tx) + Math.abs(cz - tz) > 10) { cx = tx; cy = ty; cz = tz; init = true; }
        double dt = Math.min(0.05, (now - last) / 1000.0); last = now;
        double k = 1 - Math.exp(-dt * m.n("follow").value * 3.0);
        cx += (tx - cx) * k; cy += (ty - cy) * k; cz += (tz - cz) * k;

        double sc = m.n("scale").value, R = 0.17 * sc;
        int main = Palette.rgb(m.m("color").index, Palette.phase());
        int st = Fx3D.stride();
        for (int i = 0; i < ball.n; i += st) {
            int c = Fx3D.shade(Fx3D.blend(main, 0xFFFFFF, 0.2), 0.55 + 0.6 * ball.shade[i]);
            Fx3D.dot(cx + ball.x[i] * R, cy + ball.y[i] * R, cz + ball.z[i] * R, 0.06 * sc, c, 0.9);
        }
        // oczy w stronę kamery
        double ex = Fx3D.camX() - cx, ez = Fx3D.camZ() - cz, el = Math.max(0.001, Math.hypot(ex, ez));
        ex /= el; ez /= el;
        for (int s = -1; s <= 1; s += 2)
            Fx3D.dot(cx + ex * R * 0.9 - ez * s * R * 0.35, cy + R * 0.12, cz + ez * R * 0.9 + ex * s * R * 0.35, 0.07 * sc, 0x04140A, 0);
        if (m.b("sparkles").value) {
            for (int i = 0; i < 6; i++) {
                double a = t * 2.4 + i * Math.PI / 3, rr = R * (1.7 + 0.3 * Math.sin(t * 3 + i));
                Fx3D.dot(cx + Math.cos(a) * rr, cy + Math.sin(a * 1.3) * R * 0.8, cz + Math.sin(a) * rr, 0.035 * sc, Fx3D.blend(main, 0xFFFFFF, 0.6), 1.0);
            }
        }
    }
}
