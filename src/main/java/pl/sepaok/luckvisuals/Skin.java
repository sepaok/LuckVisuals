package pl.sepaok.luckvisuals;

import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Palety per element HUD. Każda ma ciemne tło i jasny tekst, więc napisy zostają czytelne. */
public final class Skin {
    private Skin() {}

    public static final String[] NAMES = {"Theme", "Emerald", "Ocean", "Violet", "Rose", "Sunset", "Gold", "Ice", "Mono"};
    // akcent, tło, tekst przygaszony  (indeks 0 = akcent z Click GUI)
    private static final int[][] COLORS = {
            null,
            {0x39E07A, 0x07110B, 0x93B5A1}, {0x46B8FF, 0x07101A, 0x93A9C4}, {0xB28CFF, 0x100B1C, 0xAC9FC6},
            {0xFF7BA6, 0x190A11, 0xC79BAA}, {0xFF9A55, 0x180D07, 0xC8A893}, {0xFFCE4A, 0x161104, 0xC2B58E},
            {0xA8E6FF, 0x081217, 0x9DB8C4}, {0xE6E6E6, 0x0C0C0D, 0xA4A4A8}};

    public static void use(Module m, String setting) {
        reset();
        if (m == null || Theme.custom()) return;
        int i = m.m(setting).index;
        if (i <= 0 || i >= COLORS.length) return;
        Theme.accentOverride = COLORS[i][0];
        Theme.panelRgb = COLORS[i][1];
        Theme.TEXT_DIM = 0xFF000000 | COLORS[i][2];
    }

    public static void reset() {
        Theme.accentOverride = -1;
        Theme.panelRgb = 0x070C09;
        Theme.refresh();
    }

    public static Module moduleFor(String id) {
        switch (id) {
            case "watermark": return Modules.WATERMARK;
            case "coords": return Modules.COORDS;
            case "potions": return Modules.POTIONS;
            case "cooldowns": return Modules.COOLDOWNS;
            case "target_hud": return Modules.TARGET_HUD;
            case "combo": return Modules.COMBO;
            case "island": return Modules.ISLAND;
            case "keystrokes": return Modules.KEYSTROKES;
            case "armor": return Modules.ARMOR_HUD;
            case "compass": return Modules.COMPASS;
            case "modlist": return Modules.MODULE_LIST;
            case "info": return Modules.INFO_HUD;
            case "health": return Modules.HEALTH_HUD;
            case "notify": return Modules.NOTIFICATIONS;
            case "lyrics": return Modules.LYRICS;
            case "cps": return Modules.CPS;
            case "session": return Modules.SESSION;
            case "graph": return Modules.SPEED_GRAPH;
            default: return null;
        }
    }
}
