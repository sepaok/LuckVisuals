package pl.sepaok.luckvisuals.world;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import pl.sepaok.luckvisuals.Island;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.fx.Fx3D;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Punkty w świecie zapisywane osobno dla każdego serwera / świata. */
public final class Waypoints {
    private Waypoints() {}

    public static final class Point {
        String name, world, dim; double x, y, z; boolean death;
    }

    private static final Gson GSON = new Gson();
    private static List<Point> points;
    private static boolean wasDead;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("luckvisuals-waypoints.json"); }

    private static List<Point> all() {
        if (points == null) {
            try {
                points = GSON.fromJson(Files.readString(file()), new TypeToken<ArrayList<Point>>() {}.getType());
            } catch (Exception ignored) {}
            if (points == null) points = new ArrayList<>();
        }
        return points;
    }

    private static void save() {
        try { Files.writeString(file(), GSON.toJson(points)); } catch (Exception ignored) {}
    }

    private static String world(Minecraft mc) {
        if (mc.getCurrentServer() != null) return mc.getCurrentServer().ip;
        var sp = mc.getSingleplayerServer();
        return sp != null ? "sp:" + sp.getWorldData().getLevelName() : "?";
    }

    private static boolean here(Minecraft mc, Point p) {
        return p.world.equals(world(mc)) && p.dim.equals(mc.level.dimension().toString());
    }

    private static Point make(Minecraft mc, String name) {
        Point p = new Point();
        p.name = name; p.world = world(mc); p.dim = mc.level.dimension().toString();
        p.x = mc.player.getX(); p.y = mc.player.getY(); p.z = mc.player.getZ();
        return p;
    }

    public static String add(Minecraft mc, String name) {
        if (mc.player == null || mc.level == null) return "";
        if (name == null || name.isBlank()) name = "Punkt " + (all().stream().filter(p -> here(mc, p)).count() + 1);
        all().add(make(mc, name));
        save();
        Island.push("Waypoint: " + name, 1500);
        return name;
    }

    public static String removeNearest(Minecraft mc) {
        if (mc.player == null || mc.level == null) return null;
        Point best = null; double bd = Double.MAX_VALUE;
        for (Point p : all()) {
            if (!here(mc, p)) continue;
            double d = mc.player.distanceToSqr(p.x, p.y, p.z);
            if (d < bd) { bd = d; best = p; }
        }
        if (best == null) return null;
        points.remove(best);
        save();
        Island.push("Usunięto: " + best.name, 1500);
        return best.name;
    }

    public static int clear(Minecraft mc) {
        if (mc.level == null) return 0;
        int before = all().size();
        points.removeIf(p -> here(mc, p));
        save();
        return before - points.size();
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) { wasDead = false; return; }
        boolean dead = mc.player.isDeadOrDying();
        if (dead && !wasDead && Modules.WAYPOINTS.on() && Modules.WAYPOINTS.b("death").value) {
            all().removeIf(p -> p.death && here(mc, p)); // tylko ostatnia śmierć
            Point p = make(mc, "Śmierć");
            p.death = true;
            points.add(p);
            save();
        }
        wasDead = dead;
    }

    /** Rysuje słupy i od razu napisy (po spłukaniu wspólnej kolejki 3D). */
    public static void render(GuiGraphics g, Minecraft mc) {
        Module m = Modules.WAYPOINTS;
        if (!m.on() || mc.player == null || mc.level == null) return;
        Fx3D.begin(g, mc);
        List<Object[]> labels = new ArrayList<>();
        for (Point p : all()) {
            if (!here(mc, p)) continue;
            double dx = p.x - Fx3D.camX(), dz = p.z - Fx3D.camZ();
            double flat = Math.sqrt(dx * dx + dz * dz);
            double k = flat > 60 ? 60 / flat : 1; // dalekie punkty przyciągane, żeby było je widać
            double x = Fx3D.camX() + dx * k, z = Fx3D.camZ() + dz * k, y = p.y;
            int rgb = p.death ? 0xFF5A5A : Palette.rgb(m.m("color").index, Palette.phase());
            if (m.b("beam").value) {
                for (int i = 0; i < 24; i++) {
                    int a = 200 - i * 8;
                    Fx3D.ribbon(x, y + i, z, x, y + i + 1, z, 0.5, rgb, a / 3);
                    Fx3D.ribbon(x, y + i, z, x, y + i + 1, z, 0.1, Fx3D.blend(rgb, 0xFFFFFF, 0.5), a);
                }
            }
            double ly = flat > 60 ? Fx3D.camY() : y + 2.2;
            if (Fx3D.project(x, ly, z)) {
                String text = p.name;
                if (m.b("distance").value) text += "  " + (int) Math.sqrt(mc.player.distanceToSqr(p.x, p.y, p.z)) + "m";
                labels.add(new Object[]{text, (int) Fx3D.lastX(), (int) Fx3D.lastY(), rgb});
            }
        }
        Fx3D.flush(g);
        for (Object[] l : labels) {
            String text = (String) l[0];
            int w = mc.font.width(text), x = (int) l[1] - w / 2, y = (int) l[2] - 5;
            g.fill(x - 4, y - 3, x + w + 4, y + 11, 0xA0070C09);
            g.fill(x - 4, y + 11, x + w + 4, y + 12, 0xFF000000 | (int) l[3]);
            g.drawString(mc.font, text, x, y, 0xFFFFFFFF, true);
        }
    }
}
