package pl.sepaok.luckvisuals.module;

import java.util.List;

public final class Modules {
    private Modules() {}
    private static Module m(String id, String name, Category c, String d, boolean def) { return new Module(id, name, c, d, def); }

    // COMBAT
    public static final Module HIT_MARKER = m("hit_marker", "Hit Marker", Category.COMBAT, "Zielony X przy celowniku po trafieniu.", true)
            .num("size", "Rozmiar", 4, 2, 10, 1);
    public static final Module HIT_PARTICLES = m("hit_particles", "Hit Particles", Category.COMBAT, "Cząsteczki w miejscu trafienia.", true)
            .num("count", "Ilość", 12, 2, 40, 1);
    public static final Module KILL_EFFECT = m("kill_effect", "Kill Effect", Category.COMBAT, "Efekt po zabiciu celu.", true)
            .num("count", "Ilość", 40, 10, 120, 5);
    public static final Module TARGET_ESP = m("target_esp", "Target Ring", Category.COMBAT, "Pierścień cząsteczek wokół bitego celu.", true)
            .num("radius", "Promień", 0.7, 0.3, 2.0, 0.1);

    // HUD
    public static final Module WATERMARK = m("watermark", "Watermark", Category.HUD, "Nazwa moda, ping i FPS w rogu ekranu.", true);
    public static final Module COORDS = m("coords", "Koordynaty", Category.HUD, "Pozycja i kierunek patrzenia.", true);
    public static final Module TARGET_HUD = m("target_hud", "Target HUD", Category.HUD, "Nick, zdrowie i combo bitego celu.", true);
    public static final Module POTIONS = m("potions", "Potions", Category.HUD, "Aktywne efekty mikstur z czasem.", true);
    public static final Module COOLDOWNS = m("cooldowns", "Cooldowns", Category.HUD, "Cooldowny przedmiotów (perła, wind charge...).", true);
    public static final Module COMBO = m("combo", "Combo Counter", Category.HUD, "Licznik kolejnych trafień.", true);
    public static final Module ISLAND = m("island", "Dynamic Island", Category.HUD, "Pigułka na środku góry z powiadomieniami.", true);

    // WORLD
    public static final Module JUMP_CIRCLES = m("jump_circles", "Jump Circles", Category.WORLD, "Rozchodzący się pierścień przy skoku.", true)
            .num("radius", "Zasięg", 1.5, 0.5, 3.0, 0.1);

    // SOUND
    public static final Module HIT_SOUND = m("hit_sound", "Hit Sounds", Category.SOUND, "Dźwięk po trafieniu.", true)
            .num("volume", "Głośność", 0.6, 0.1, 1.0, 0.05)
            .num("pitch", "Wysokość", 1.4, 0.5, 2.0, 0.05);

    // CLIENT
    public static final Module DEATH = m("death", "Death Screen", Category.CLIENT, "Własny baner na ekranie śmierci.", true)
            .mode("text", "Napis", 0, "GAME OVER", "WASTED", "ELIMINATED");

    public static final List<Module> ALL = List.of(
            HIT_MARKER, HIT_PARTICLES, KILL_EFFECT, TARGET_ESP,
            WATERMARK, COORDS, TARGET_HUD, POTIONS, COOLDOWNS, COMBO, ISLAND,
            JUMP_CIRCLES, HIT_SOUND, DEATH);
}
