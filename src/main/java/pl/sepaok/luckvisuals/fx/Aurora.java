package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Aurora: półprzezroczyste zasłony światła na niebie (rysowane jako rozmyte kropki). */
public final class Aurora {
    private Aurora() {}

    public static void render(Minecraft mc) {
        Module m = Modules.AURORA;
        if (!m.on() || mc.level == null || mc.player == null) return;
        if (m.b("night_only").value) {
            long t = mc.level.getDayTime() % 24000L;
            if (t < 12300 || t > 23700) return;
        }
        double time = System.currentTimeMillis() / 1000.0 * m.n("speed").value;
        int cols = m.n("columns").i(), rows = Math.max(6, 16 / Fx3D.stride() * 2);
        double dir = Math.toRadians(m.n("direction").value), spread = Math.toRadians(m.n("spread").value);
        double dist = 90, base = Fx3D.camY() + m.n("height").value;
        int a0 = m.n("opacity").i();
        int c1 = Palette.rgb(m.m("color").index, Palette.phase()), c2 = Palette.rgb(m.m("color2").index, Palette.phase());
        double cx = Fx3D.camX(), cz = Fx3D.camZ();
        for (int c = 0; c < cols; c++) {
            double u = c / (double) (cols - 1);
            double az = dir + (u - 0.5) * 2 * spread + Math.sin(time * 0.35 + u * 3.0) * 0.06;
            double bx = cx + Math.sin(az) * dist, bz = cz - Math.cos(az) * dist;
            double h0 = base + Math.sin(u * 6.0 + time * 0.5) * 9.0;
            double ht = 38 + 26 * Math.sin(u * 4.0 + time * 0.7);
            double inten = 0.35 + 0.65 * (0.5 + 0.5 * Math.sin(u * 9.0 - time * 1.4));
            for (int r = 0; r < rows; r++) {
                double v = r / (double) (rows - 1);
                double y = h0 + v * ht;
                int alpha = (int) (a0 * inten * Math.pow(1 - v, 0.8) * (0.4 + 0.6 * Math.min(1, v * 6)));
                if (alpha < 3) continue;
                Fx3D.dotA(bx, y, bz, 5.0, Fx3D.blend(c1, c2, v), alpha, 0);
            }
        }
    }
}
