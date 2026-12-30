package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Ślad za własną perłą endera + pierścień tam, gdzie zniknęła. */
public final class PearlTrail {
    private PearlTrail() {}

    private static final class Path {
        final List<double[]> pts = new ArrayList<>(); // x, y, z, czas
        long seen, ended;
    }

    private static final Map<Integer, Path> paths = new HashMap<>();
    private static Object lastLevel;

    public static void render(Minecraft mc, float partial) {
        Module m = Modules.PEARL_TRAIL;
        if (!m.on() || mc.level != lastLevel) { paths.clear(); lastLevel = mc.level; }
        if (!m.on()) return;
        long now = System.currentTimeMillis();
        double life = m.n("time").value * 1000;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof ThrownEnderpearl pearl) || pearl.getOwner() != mc.player) continue;
            Path p = paths.computeIfAbsent(e.getId(), id -> new Path());
            p.seen = now;
            double x = Mth.lerp(partial, e.xo, e.getX()), y = Mth.lerp(partial, e.yo, e.getY()) + 0.12, z = Mth.lerp(partial, e.zo, e.getZ());
            double[] last = p.pts.isEmpty() ? null : p.pts.get(p.pts.size() - 1);
            if (last == null || (x - last[0]) * (x - last[0]) + (y - last[1]) * (y - last[1]) + (z - last[2]) * (z - last[2]) > 0.09)
                p.pts.add(new double[]{x, y, z, now});
        }
        double w = m.n("width").value;
        int rgb = Palette.rgb(m.m("color").index, Palette.phase());
        paths.values().removeIf(p -> p.ended > 0 && now - p.ended > life);
        for (Path p : paths.values()) {
            if (p.ended == 0 && now - p.seen > 100) p.ended = now;
            if (p.pts.isEmpty()) continue;
            for (int i = 1; i < p.pts.size(); i++) {
                double[] a = p.pts.get(i - 1), b = p.pts.get(i);
                double fade = 1 - (now - b[3]) / life;
                if (fade <= 0) continue;
                Fx3D.ribbon(a[0], a[1], a[2], b[0], b[1], b[2], w * 2.6 * fade, rgb, (int) (90 * fade));
                Fx3D.ribbon(a[0], a[1], a[2], b[0], b[1], b[2], w * fade, Fx3D.blend(rgb, 0xFFFFFF, 0.55), (int) (255 * fade));
            }
            if (p.ended > 0) {
                double[] end = p.pts.get(p.pts.size() - 1);
                double t = (now - p.ended) / life, rad = 0.3 + 1.2 * (1 - (1 - t) * (1 - t));
                for (int i = 0; i < 36; i++) {
                    double a = i * Math.PI / 18, b = (i + 1) * Math.PI / 18;
                    Fx3D.ribbon(end[0] + Math.cos(a) * rad, end[1], end[2] + Math.sin(a) * rad,
                            end[0] + Math.cos(b) * rad, end[1], end[2] + Math.sin(b) * rad, 0.1, rgb, (int) (255 * (1 - t)));
                }
            }
        }
    }
}
