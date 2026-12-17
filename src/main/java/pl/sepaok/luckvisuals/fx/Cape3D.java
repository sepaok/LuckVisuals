package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** 3D Cape: falująca peleryna z kropek, reagująca na ruch gracza. */
public final class Cape3D {
    private Cape3D() {}

    private static double sway;

    public static void render(Minecraft mc, float partial) {
        Module m = Modules.CAPE_3D;
        Player p = mc.player;
        if (!m.on() || p == null || mc.options.getCameraType().isFirstPerson()) return;
        double px = Mth.lerp(partial, p.xo, p.getX()), py = Mth.lerp(partial, p.yo, p.getY()), pz = Mth.lerp(partial, p.zo, p.getZ());
        double yaw = Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot));
        double fwx = -Math.sin(yaw), fwz = Math.cos(yaw), rtx = -Math.cos(yaw), rtz = -Math.sin(yaw);
        double vx = p.getX() - p.xo, vz = p.getZ() - p.zo;
        double speedFwd = (vx * fwx + vz * fwz) * 20.0;   // blok/s do przodu
        double speedSide = (vx * rtx + vz * rtz) * 20.0;
        sway += (Mth.clamp(speedFwd * 0.07, -0.1, 0.6) - sway) * 0.08;
        double t = System.currentTimeMillis() / 1000.0;
        boolean sneak = p.isShiftKeyDown();
        double top = py + (sneak ? 1.28 : 1.45), width = 0.3 * m.n("width").value, len = m.n("length").value;
        int rows = Math.max(6, (int) (len * 9)), cols = 7;
        int c1 = Palette.rgb(m.m("color").index, Palette.phase()), c2 = Palette.rgb(m.m("color2").index, Palette.phase());
        double wave = m.n("wave").value;
        int st = Fx3D.stride();
        double size = 0.085;
        for (int r = 0; r < rows; r += 1) {
            double v = r / (double) (rows - 1);
            for (int c = 0; c < cols; c += (st > 2 ? 2 : 1)) {
                double u = (c / (double) (cols - 1)) - 0.5;
                double back = 0.14 + v * v * (0.25 + sway * 0.9 * len) + Math.sin(t * 2.6 + v * 4.0 + u * 2.0) * 0.03 * v * wave;
                double lat = u * width * 2 * (1 + v * 0.15) + speedSide * -0.02 * v + Math.sin(t * 2.0 + v * 3.0) * 0.02 * v * wave;
                double y = top - v * len + (v * v) * sway * 0.15;
                double x = px - fwx * back + rtx * lat, z = pz - fwz * back + rtz * lat;
                int col = Fx3D.shade(Fx3D.blend(c1, c2, v), 0.75 + 0.3 * Math.sin(u * 3 + v * 2));
                Fx3D.dot(x, y, z, size, col, 0.2);
            }
        }
    }
}
