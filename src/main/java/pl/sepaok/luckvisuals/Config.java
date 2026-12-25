package pl.sepaok.luckvisuals;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;
import pl.sepaok.luckvisuals.setting.*;

import java.nio.file.*;

public final class Config {
    private Config() {}
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("luckvisuals.json"); }

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            for (Module m : Modules.ALL) {
                JsonObject o = new JsonObject();
                o.addProperty("enabled", m.on());
                for (Setting s : m.settings) {
                    if (s instanceof BoolSetting b) o.addProperty(s.id, b.value);
                    else if (s instanceof NumSetting n) o.addProperty(s.id, n.value);
                    else if (s instanceof ModeSetting md) o.addProperty(s.id, md.index);
                    else if (s instanceof ColorSetting cs) { JsonArray c = new JsonArray(); for (float v : cs.hsv) c.add(v); o.add(s.id, c); }
                }
                root.add(m.id, o);
            }
            root.add("_hud", HudLayout.toJson());
            com.google.gson.JsonArray fav = new com.google.gson.JsonArray();
            for (Module m : Modules.ALL) if (m.favorite) fav.add(m.id);
            root.add("_fav", fav);
            Files.writeString(path(), GSON.toJson(root));
        } catch (Exception ignored) {}
    }

    public static void load() {
        try {
            Path p = path();
            if (!Files.exists(p)) return;
            JsonObject root = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            if (root.has("_hud")) HudLayout.fromJson(root.getAsJsonObject("_hud"));
            if (root.has("_fav")) {
                java.util.Set<String> fav = new java.util.HashSet<>();
                root.getAsJsonArray("_fav").forEach(e -> fav.add(e.getAsString()));
                for (Module m : Modules.ALL) m.favorite = fav.contains(m.id);
            }
            for (Module m : Modules.ALL) {
                if (!root.has(m.id)) continue;
                JsonObject o = root.getAsJsonObject(m.id);
                if (o.has("enabled")) m.setEnabled(o.get("enabled").getAsBoolean());
                for (Setting s : m.settings) {
                    if (!o.has(s.id)) continue;
                    if (s instanceof BoolSetting b) b.value = o.get(s.id).getAsBoolean();
                    else if (s instanceof NumSetting n) n.set(o.get(s.id).getAsDouble());
                    else if (s instanceof ModeSetting md) md.index = Math.floorMod(o.get(s.id).getAsInt(), md.options.length);
                    else if (s instanceof ColorSetting cs) { JsonArray c = o.getAsJsonArray(s.id); for (int i = 0; i < 3; i++) cs.hsv[i] = c.get(i).getAsFloat(); }
                }
            }
        } catch (Exception ignored) {}
    }
}
