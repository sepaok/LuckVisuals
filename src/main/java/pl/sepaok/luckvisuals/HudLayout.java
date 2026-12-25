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
        private float presence, sw, sh;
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
        add("cps", "CPS", 60, 18);
        add("session", "Session Stats", 118, 72);
        add("graph", "Speed Graph", 140, 52);
        add("notify", "Powiadomienia", 104, 26);
    }
    private static void add(String id, String label, int w, int h) { ELEMENTS.put(id, new El(id, label, w, h)); }

    public static El get(String id) { return ELEMENTS.get(id); }

    /**
     * Zaczyna rysowanie elementu: paleta, płynne pojawianie/znikanie i przesunięcie z edytora.
     * Zwraca false, gdy element jest niewidoczny; wtedy nie wywołuj end().
     */
    public static boolean begin(GuiGraphics g, String id, boolean present) {
        El e = ELEMENTS.get(id);
        float step = Anim.frames() / 12f; // ok. 200 ms niezależnie od FPS
        if (!Style.fade()) e.presence = present ? 1f : 0f;
        else e.presence = Math.max(0f, Math.min(1f, e.presence + (present ? step : -step)));
        if (e.presence <= 0f) { e.sw = 0; e.sh = 0; return false; }
        float eased = e.presence * e.presence * (3f - 2f * e.presence);
        Theme.alpha = eased;
        Skin.use(Skin.moduleFor(id), "palette");
        g.pose().pushMatrix();
        g.pose().translate(e.dx, e.dy + (1f - eased) * 5f);
        return true;
    }

    public static void end(GuiGraphics g) {
        g.pose().popMatrix();
        Theme.alpha = 1f;
        Skin.reset();
    }

    /** Płynna zmiana szerokości (zaokrąglonej do 4 px, żeby cyfry nie trzęsły panelem). */
    public static int width(String id, int target) {
        El e = ELEMENTS.get(id);
        int t = (target + 3) / 4 * 4;
        e.sw = e.sw <= 0 ? t : e.sw + (t - e.sw) * Anim.k(0.25f);
        return Math.max(target, Math.round(e.sw));
    }

    public static int height(String id, int target) {
        El e = ELEMENTS.get(id);
        e.sh = e.sh <= 0 ? target : e.sh + (target - e.sh) * Anim.k(0.25f);
        return Math.round(e.sh);
    }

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
        set("cps", 78, H - 68); set("session", 6, 160); set("graph", W - 146, 40);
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
