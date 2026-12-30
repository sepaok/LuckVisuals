package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.List;

/** Duch unoszący się po pęknięciu totemu (sylwetka ze świetlnych linii). */
public final class TotemGhost {
    private TotemGhost() {}

    private record Ghosty(double x, double y, double z, double yaw, long start) {}

    private static final List<Ghosty> list = new ArrayList<>();

    /** Odcinki sylwetki: x (w bok), y (w górę) początku i końca. */
    private static final double[][] BONES = {
            {0, 1.45, 0, 0.75}, {-0.3, 1.38, 0.3, 1.38}, {-0.3, 1.38, -0.55, 1.75}, {0.3, 1.38, 0.55, 1.75},
            {0, 0.75, -0.2, 0.05}, {0, 0.75, 0.2, 0.05}
    };

    public static void spawn(Entity e) {
        Module m = Modules.TOTEM_GHOST;
        if (!m.on() || (e == Minecraft.getInstance().player && !m.b("own").value)) return;
        if (list.size() >= 8) list.remove(0);
        list.add(new Ghosty(e.getX(), e.getY(), e.getZ(), Math.toRadians(e.getYRot()), System.currentTimeMillis()));
    }

    public static void render() {
        Module m = Modules.TOTEM_GHOST;
        if (!m.on()) { list.clear(); return; }
        long now = System.currentTimeMillis();
        double life = m.n("time").value * 1000, height = m.n("height").value;
        list.removeIf(g -> now - g.start >= life);
        int rgb = Palette.rgb(m.m("color").index, Palette.phase()), core = Fx3D.blend(rgb, 0xFFFFFF, 0.6);
        for (Ghosty g : list) {
            double t = (now - g.start) / life;
            double lift = height * (1 - (1 - t) * (1 - t));
            int alpha = (int) (255 * (1 - t));
            double rx = Math.cos(g.yaw), rz = Math.sin(g.yaw), y = g.y + lift;
            for (double[] b : BONES) {
                double x1 = g.x + rx * b[0], z1 = g.z + rz * b[0], x2 = g.x + rx * b[2], z2 = g.z + rz * b[2];
                Fx3D.ribbon(x1, y + b[1], z1, x2, y + b[3], z2, 0.22, rgb, alpha / 3);
                Fx3D.ribbon(x1, y + b[1], z1, x2, y + b[3], z2, 0.06, core, alpha);
            }
            for (int i = 0; i < 16; i++) { // głowa
                double a = i * Math.PI / 8, c = (i + 1) * Math.PI / 8;
                Fx3D.ribbon(g.x + rx * Math.cos(a) * 0.23, y + 1.72 + Math.sin(a) * 0.23, g.z + rz * Math.cos(a) * 0.23,
                        g.x + rx * Math.cos(c) * 0.23, y + 1.72 + Math.sin(c) * 0.23, g.z + rz * Math.cos(c) * 0.23, 0.06, core, alpha);
            }
            for (int i = 0; i < 24; i++) { // aureola
                double a = i * Math.PI / 12, c = (i + 1) * Math.PI / 12;
                Fx3D.ribbon(g.x + Math.cos(a) * 0.3, y + 2.15, g.z + Math.sin(a) * 0.3,
                        g.x + Math.cos(c) * 0.3, y + 2.15, g.z + Math.sin(c) * 0.3, 0.05, rgb, alpha);
            }
        }
    }
}
