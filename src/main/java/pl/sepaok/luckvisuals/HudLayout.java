package pl.sepaok.luckvisuals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.gui.GuiGraphics;

import java.util.LinkedHashMap;
import java.util.Map;

/** Przesunięcia elementów HUD ustawiane w edytorze (przeciąganie myszką). */
public final class HudLayout {
    private HudLayout() {}

    public static final class El {
        public final String id, label;
        public int dx, dy;            // przesunięcie względem domyślnej pozycji
        public int x, y, w, h;        // ostatnio narysowane granice (bez przesunięcia)
        public boolean seen;
        El(String id, String label, int w, int h) { this.id = id; this.label = label; this.w = w; this.h = h; }
    }

    public static final Map<String, El> ELEMENTS = new LinkedHashMap<>();
    static {
        add("watermark", "Watermark", 150, 18);
        add("coords", "Koordynaty", 120, 30);
        add("potions", "Potions", 100, 50);
        add("cooldowns", "Cooldowns", 112, 50);
        add("target_hud", "Target HUD", 138, 44);
        add("combo", "Combo", 80, 20);
        add("island", "Dynamic Island", 150, 26);
        add("keystrokes", "Keystrokes", 66, 70);
        add("armor", "Armor HUD", 50, 100);
        add("compass", "Compass", 180, 20);
        add("modlist", "Module List", 90, 60);
        add("info", "Info HUD", 110, 44);
        add("health", "Health HUD", 150, 40);
        add("lyrics", "3D Lyrics (karta)", 140, 40);
        add("notify", "Powiadomienia", 104, 26);
    }
    private static void add(String id, String label, int w, int h) { ELEMENTS.put(id, new El(id, label, w, h)); }

    public static El get(String id) { return ELEMENTS.get(id); }

    /** Zaczyna rysowanie elementu z przesunięciem. Wywołaj end() po narysowaniu. */
    public static void begin(GuiGraphics g, String id) {
        El e = ELEMENTS.get(id);
        g.pose().pushMatrix();
        g.pose().translate(e.dx, e.dy);
    }

    public static void end(GuiGraphics g) { g.pose().popMatrix(); }

    public static void bounds(String id, int x, int y, int w, int h) {
        El e = ELEMENTS.get(id);
        e.x = x; e.y = y; e.w = w; e.h = h; e.seen = true;
    }

    /** Domyślne położenie, gdy element nie był jeszcze narysowany (rozmiar ekranu w jednostkach HUD). */
    public static void defaults(int W, int H) {
        set("watermark", 6, 6); set("coords", 6, 28); set("potions", 6, 64);
        set("cooldowns", W - 118, H - 90); set("target_hud", W / 2 + 30, H / 2 - 22);
        set("combo", W / 2 - 40, H / 2 + 26); set("island", W / 2 - 75, 4);
        set("keystrokes", 6, H - 120); set("armor", W - 56, H / 2 - 50); set("compass", W / 2 - 90, 24);
        set("modlist", W - 94, 40); set("info", 6, 110);
        set("health", W / 2 - 75, H - 102); set("lyrics", W / 2 - 70, H - 150); set("notify", W - 110, H - 138);
    }
    private static void set(String id, int x, int y) {
        El e = ELEMENTS.get(id);
        if (!e.seen) { e.x = x; e.y = y; }
    }

    public static void resetAll() { for (El e : ELEMENTS.values()) { e.dx = 0; e.dy = 0; } }

    public static JsonObject toJson() {
        JsonObject o = new JsonObject();
        for (El e : ELEMENTS.values()) { JsonArray a = new JsonArray(); a.add(e.dx); a.add(e.dy); o.add(e.id, a); }
        return o;
    }

    public static void fromJson(JsonObject o) {
        for (El e : ELEMENTS.values()) {
            if (!o.has(e.id)) continue;
            JsonArray a = o.getAsJsonArray(e.id);
            e.dx = a.get(0).getAsInt(); e.dy = a.get(1).getAsInt();
        }
    }
}
