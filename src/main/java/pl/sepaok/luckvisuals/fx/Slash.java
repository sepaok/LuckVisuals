package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Swing Slash: świetlisty łuk ciosu rysowany przed kamerą podczas zamachu. */
public final class Slash {
    private Slash() {}

    private static boolean was;
    private static long start;
    private static boolean flip;
    private static boolean active;

    public static void render(Minecraft mc) {
        Module m = Modules.SLASH;
        if (!m.on() || mc.player == null) return;
        boolean sw = mc.player.swinging;
        long now = System.currentTimeMillis();
        if (sw && !was) { start = now; flip = !flip; active = true; }
        was = sw;
        if (!active) return;
        double dur = m.n("duration").value;
        double t = (now - start) / dur;
        if (t >= 1.0) { active = false; return; }

        double R = m.n("size").value, size = m.n("thickness").value * 0.028, glow = m.n("glow").value;
        int style = m.m("style").index;
        int c1 = Palette.rgb(m.m("color").index, Palette.phase()), c2 = Palette.rgb(m.m("color2").index, Palette.phase());
        double head = 1 - Math.pow(1 - Math.min(1, t * 1.25), 2);
        double tail = Math.max(0, head - m.n("length").value);
        double fade = t > 0.65 ? 1 - (t - 0.65) / 0.35 : 1;

        double[] f = Fx3D.fwd(), r = Fx3D.right(), u = Fx3D.up();
        double cx = Fx3D.camX() + f[0] * 1.5, cy = Fx3D.camY() + f[1] * 1.5, cz = Fx3D.camZ() + f[2] * 1.5;
        double[] tilts;
        switch (style) {
            case 1: tilts = new double[]{0}; break;                       // poziomy
            case 2: tilts = new double[]{Math.PI / 2}; break;             // pionowy
            case 3: tilts = new double[]{Math.toRadians(-40), Math.toRadians(40)}; break; // krzyż
            default: tilts = new double[]{Math.toRadians(-38)};           // skośny
        }
        int steps = Math.max(10, (int) (36 * (head - tail)));
        for (double tilt : tilts) {
            for (int i = 0; i <= steps; i++) {
                double s = tail + (head - tail) * i / steps;
                double a = (s * 2 - 1) * 1.15 * (flip ? 1 : -1);
                double lx = Math.sin(a) * R, ly = (Math.cos(a) - 0.75) * R * 0.5;
                double ct = Math.cos(tilt), st = Math.sin(tilt);
                double rx = lx * ct - ly * st, ry = lx * st + ly * ct;
                double k = (i / (double) steps);                       // 0 = ogon, 1 = głowa
                double px = cx + r[0] * rx + u[0] * ry, py = cy + r[1] * rx + u[1] * ry, pz = cz + r[2] * rx + u[2] * ry;
                int col = Fx3D.blend(c2, c1, k);
                Fx3D.dotA(px, py, pz, size * (0.25 + 1.5 * k), col, (int) (255 * fade * (0.25 + 0.75 * k)), glow * k);
            }
        }
    }
}
