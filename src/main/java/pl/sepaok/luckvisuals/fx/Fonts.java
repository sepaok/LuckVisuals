package pl.sepaok.luckvisuals.fx;

import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import pl.sepaok.luckvisuals.module.Modules;

/** Czcionka całego tekstu w grze (HUD, menu, czat). */
public final class Fonts {
    private Fonts() {}

    public static final String[] NAMES = {"Minecraft", "Inter", "Poppins", "Comfortaa", "JetBrains Mono", "Orbitron", "Pixel", "Odręczna"};
    private static final String[] IDS = {null, "inter", "poppins", "comfortaa", "mono", "orbitron", "pixel", "hand"};
    private static final FontDescription[] DESC = new FontDescription[IDS.length];

    static {
        for (int i = 1; i < IDS.length; i++) DESC[i] = new FontDescription.Resource(Identifier.fromNamespaceAndPath("luckvisuals", IDS[i]));
    }

    /** Zamiennik domyślnej czcionki albo null, gdy nic nie zmieniamy. */
    public static FontDescription replacement(FontDescription asked) {
        if (!FontDescription.DEFAULT.equals(asked)) return null;
        return DESC[Modules.TEXT_STYLE.m("font").index];
    }
}
