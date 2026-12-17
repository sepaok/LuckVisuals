package pl.sepaok.luckvisuals.module;

import java.util.List;

public final class Modules {
    private Modules() {}
    private static Module m(String id, String name, Category c, String d, boolean def) { return new Module(id, name, c, d, def); }

    private static final String[] PARTICLES = {"Dust", "Happy", "Crit", "Enchant", "Flame", "Spark"};

    // ───────── COMBAT ─────────
    public static final Module HIT_MARKER = m("hit_marker", "Hit Marker", Category.COMBAT, "Znacznik przy celowniku po trafieniu.", true)
            .mode("style", "Styl", 0, "X", "Plus", "Dot")
            .num("size", "Rozmiar", 5, 2, 14, 1).num("gap", "Odstęp", 3, 0, 10, 1)
            .num("thick", "Grubość", 1, 1, 3, 1).num("duration", "Czas [ms]", 350, 100, 1000, 50)
            .color("color", "Kolor", 0);
    public static final Module DAMAGE_NUMBERS = m("damage_numbers", "Damage Numbers", Category.COMBAT, "Unoszące się liczby zadanych obrażeń.", true)
            .num("size", "Rozmiar", 1.0, 0.6, 2.0, 0.1).num("duration", "Czas [ms]", 900, 400, 2000, 100)
            .num("rise", "Wzniesienie", 30, 10, 80, 5).num("spread", "Rozrzut", 24, 0, 60, 2)
            .bool("decimals", "Miejsca dziesiętne", true).bool("shadow", "Cień tekstu", true)
            .color("color", "Kolor", 3).color("crit_color", "Kolor krytyka", 4);
    public static final Module HIT_PARTICLES = m("hit_particles", "Hit Particles", Category.COMBAT, "Cząsteczki w miejscu trafienia.", true)
            .mode("type", "Typ", 0, PARTICLES).num("count", "Ilość", 14, 2, 60, 1)
            .num("speed", "Prędkość", 0.25, 0.05, 1.0, 0.05).num("spread", "Rozrzut", 0.4, 0.1, 1.2, 0.1)
            .num("scale", "Rozmiar", 1.0, 0.5, 3.0, 0.1).color("color", "Kolor", 0);
    public static final Module HIT_BUBBLES = m("hit_bubbles", "Hit Bubbles", Category.COMBAT, "Lekkie, unoszące się iskry po trafieniu.", true)
            .num("count", "Ilość", 6, 1, 20, 1).num("speed", "Prędkość", 0.06, 0.01, 0.2, 0.01);
    public static final Module TARGET_ESP = m("target_esp", "Target ESP", Category.COMBAT, "Aura z cząsteczek wokół bitego celu.", false)
            .mode("mode", "Tryb", 0, "Ring", "Helix", "Orbit", "Halo")
            .num("radius", "Promień", 0.7, 0.3, 2.0, 0.1).num("speed", "Prędkość", 1.0, 0.2, 4.0, 0.1)
            .num("points", "Punkty", 3, 1, 10, 1).color("color", "Kolor", 0);
    public static final Module TARGET_AURA = m("target_aura", "Target Aura", Category.COMBAT, "Świecąca aura 3D na celu, gdy na niego celujesz lub go bijesz.", true)
            .mode("style", "Styl", 0, "Rune Ring", "Halo Ring", "Pillar", "Crown", "Orbit")
            .bool("aim", "Gdy celujesz", true).bool("hit", "Po trafieniu", true)
            .num("radius", "Promień", 1.0, 0.6, 2.0, 0.05).num("speed", "Prędkość", 1.0, 0.2, 4.0, 0.1)
            .num("thickness", "Grubość", 1.0, 0.5, 3.0, 0.25).num("glow", "Poświata", 1.4, 0.0, 3.0, 0.2)
            .num("layers", "Warstwy", 2, 1, 3, 1).bool("sweep", "Jasny łuk", true).bool("ticks", "Znaczniki run", true)
            .color("color", "Kolor", 0).color("color2", "Kolor 2", 3);
    public static final Module KILL_EFFECT = m("kill_effect", "Kill Effect", Category.COMBAT, "Efekt po zabiciu celu.", true)
            .mode("style", "Styl", 0, "Burst", "Spiral", "Totem", "Souls", "Shockwave")
            .num("count", "Ilość", 40, 10, 120, 5).num("speed", "Prędkość", 1.0, 0.3, 3.0, 0.1)
            .color("color", "Kolor", 0).bool("sound", "Dźwięk", true).num("volume", "Głośność", 0.8, 0.1, 1.0, 0.05);
    public static final Module TOTEM_POP = m("totem_pop", "Totem Pop", Category.COMBAT, "Efekt, gdy zużyjesz własny totem.", true)
            .mode("style", "Styl", 0, "Burst", "Totem", "Spiral").num("count", "Ilość", 30, 10, 100, 5)
            .color("color", "Kolor", 4).bool("sound", "Dźwięk", true).bool("island", "Powiadomienie", true);

    public static final Module SHARK = m("shark", "Shark Kill", Category.COMBAT, "Po zabójstwie rekin wyskakuje z ziemi i zjada cel.", true)
            .num("scale", "Rozmiar", 1.0, 0.6, 2.0, 0.1).num("speed", "Prędkość", 1.0, 0.5, 2.0, 0.1)
            .num("jaw", "Otwarcie paszczy", 1.0, 0.4, 1.4, 0.1).mode("color", "Kolor", 0, "Naturalny", "Akcent")
            .bool("dirt", "Odłamki ziemi", true).bool("sound", "Dźwięk", true).num("volume", "Głośność", 0.8, 0.1, 1.0, 0.05);
    public static final Module SPIRIT = m("spirit", "Spirit Kill", Category.COMBAT, "Duszek-koniczynka spada na miejsce zabójstwa i uderza falą.", true)
            .num("scale", "Rozmiar", 1.0, 0.6, 2.0, 0.1).num("speed", "Prędkość", 1.0, 0.5, 2.0, 0.1)
            .color("color", "Kolor", 0).bool("sound", "Dźwięk", true).num("volume", "Głośność", 0.8, 0.1, 1.0, 0.05);
    public static final Module EXPLOSION = m("explosion", "Kill Explosion", Category.COMBAT, "Cel wybucha po zabiciu (tylko efekt wizualny).", true)
            .num("size", "Wielkość", 1.0, 0.5, 3.0, 0.1).bool("after_shark", "Po ugryzieniu rekina", true)
            .bool("lightning", "Piorun", true).bool("fire", "Ogień i dym", true)
            .bool("sound", "Dźwięk", true).num("volume", "Głośność", 0.9, 0.1, 1.0, 0.05);

    // ───────── HUD ─────────
    public static final Module HUD_STYLE = m("hud_style", "HUD Style", Category.HUD, "Wspólny wygląd paneli HUD.", true).always()
            .num("scale", "Skala", 1.0, 0.7, 1.6, 0.05).num("opacity", "Przezroczystość", 0.85, 0.3, 1.0, 0.05)
            .num("radius", "Zaokrąglenie", 4, 0, 8, 1).bool("border", "Obramowanie", true)
            .bool("shadow", "Cień", true).bool("bar", "Pasek akcentu", true).bool("sheen", "Połysk", true)
            .mode("panel", "Panel", 0, "Glass", "Solid", "Outline", "Neon").bool("rainbow_border", "Animowana ramka", false);
    public static final Module WATERMARK = m("watermark", "Watermark", Category.HUD, "Nazwa moda i informacje o grze.", true)
            .mode("style", "Styl", 0, "Full", "Compact", "Minimal").mode("position", "Pozycja", 0, "Lewy górny", "Prawy górny")
            .bool("fps", "FPS", true).bool("ping", "Ping", true).bool("time", "Godzina", false).bool("server", "Serwer", false);
    public static final Module COORDS = m("coords", "Koordynaty", Category.HUD, "Pozycja i kierunek patrzenia.", true)
            .mode("position", "Pozycja", 0, "Lewa", "Prawa").bool("direction", "Kierunek", true).bool("decimals", "Dziesiętne", false);
    public static final Module TARGET_HUD = m("target_hud", "Target HUD", Category.HUD, "Panel bitego celu: zdrowie, pancerz, dystans.", true)
            .mode("style", "Styl", 0, "Modern", "Compact").mode("position", "Pozycja", 0, "Celownik", "Dół", "Prawa")
            .bool("armor", "Pancerz", true).bool("distance", "Dystans", true).bool("hp_text", "Tekst zdrowia", true)
            .num("hold", "Czas [s]", 6, 2, 15, 1);
    public static final Module POTIONS = m("potions", "Potions", Category.HUD, "Aktywne efekty mikstur.", true)
            .mode("position", "Pozycja", 0, "Lewa", "Prawa").bool("levels", "Poziomy", true).bool("bars", "Paski czasu", true);
    public static final Module COOLDOWNS = m("cooldowns", "Cooldowns", Category.HUD, "Cooldowny przedmiotów.", true)
            .mode("position", "Pozycja", 0, "Prawy dół", "Lewy dół").bool("percent", "Procenty", true);
    public static final Module COMBO = m("combo", "Combo Counter", Category.HUD, "Licznik kolejnych trafień.", true)
            .mode("style", "Styl", 0, "Box", "Text").num("timeout", "Czas [s]", 3, 1, 8, 1).bool("bar", "Pasek czasu", true);
    public static final Module ISLAND = m("island", "Dynamic Island", Category.HUD, "Pigułka u góry z powiadomieniami.", true)
            .bool("hits", "Trafienia", true).bool("kills", "Zabójstwa", true).bool("target", "Pokaż cel", true)
            .num("scale", "Skala", 1.0, 0.7, 1.6, 0.05).num("y", "Wysokość Y", 4, 0, 40, 1);
    public static final Module KEYSTROKES = m("keystrokes", "Keystrokes", Category.HUD, "Podświetlane klawisze WASD, myszy i spacji.", false)
            .mode("position", "Pozycja", 0, "Lewa", "Prawa").num("size", "Rozmiar klawisza", 20, 14, 30, 1)
            .bool("mouse", "Myszka", true).bool("space", "Spacja", true);
    public static final Module ARMOR_HUD = m("armor_hud", "Armor HUD", Category.HUD, "Pancerz i przedmiot w ręku z wytrzymałością.", false)
            .mode("position", "Pozycja", 0, "Prawa", "Lewa").mode("layout", "Układ", 0, "Pionowy", "Poziomy")
            .mode("durability", "Wytrzymałość", 1, "Brak", "Pasek", "Procenty", "Liczba").bool("hand", "Przedmiot w ręku", true);
    public static final Module COMPASS = m("compass", "Compass", Category.HUD, "Pasek kierunków świata u góry.", false)
            .num("width", "Szerokość", 180, 100, 320, 10).num("y", "Wysokość Y", 24, 0, 80, 1).bool("degrees", "Stopnie", true);
    public static final Module MODULE_LIST = m("module_list", "Module List", Category.HUD, "Lista włączonych modułów.", false)
            .mode("position", "Pozycja", 0, "Prawa", "Lewa").num("y", "Wysokość Y", 40, 0, 200, 2)
            .bool("bar", "Pasek akcentu", true).bool("background", "Tło", true).bool("gradient", "Kolorowy gradient", false);
    public static final Module INFO_HUD = m("info_hud", "Info HUD", Category.HUD, "Prędkość, kąty, czas i biom.", false)
            .mode("position", "Pozycja", 0, "Lewa", "Prawa").bool("speed", "Prędkość", true).bool("angles", "Kąty", true)
            .bool("time", "Czas w grze", true).bool("biome", "Biom", false);
    public static final Module HEALTH_HUD = m("health_hud", "Health HUD", Category.HUD, "Pasek zdrowia, głodu i doświadczenia nad hotbarem.", false)
            .num("width", "Szerokość", 150, 90, 260, 10).num("x", "Przesunięcie X", 0, -200, 200, 5)
            .bool("hunger", "Głód", true).bool("armor", "Pancerz", true).bool("xp", "Doświadczenie", true);
    public static final Module NOTIFICATIONS = m("notifications", "Notifications", Category.HUD, "Powiadomienia przy włączaniu modułów i zdarzeniach.", true)
            .num("duration", "Czas [s]", 2.5, 1.0, 6.0, 0.5);
    public static final Module SNOW = m("snow", "Snow Overlay", Category.WORLD, "Płatki śniegu na ekranie.", false)
            .num("density", "Ilość", 90, 20, 300, 10).num("speed", "Prędkość", 1.0, 0.3, 3.0, 0.1)
            .num("wind", "Wiatr", 0.5, -3.0, 3.0, 0.1).num("size", "Rozmiar", 1.0, 0.5, 3.0, 0.25)
            .color("color", "Kolor", 3);
    public static final Module CROSSHAIR = m("crosshair", "Crosshair", Category.HUD, "Własny celownik.", false)
            .mode("style", "Styl", 0, "Cross", "Plus", "Dot", "Circle").num("size", "Rozmiar", 5, 1, 15, 1)
            .num("gap", "Odstęp", 3, 0, 10, 1).num("thick", "Grubość", 1, 1, 3, 1)
            .bool("outline", "Obrys", true).bool("dot", "Kropka w środku", false).bool("dynamic", "Dynamiczny", true)
            .color("color", "Kolor", 3);
    public static final Module COOLDOWN_RING = m("cooldown_ring", "Cooldown Ring", Category.HUD, "Pierścień wokół celownika podczas cooldownu trzymanego przedmiotu.", true)
            .num("radius", "Promień", 14, 8, 30, 1).num("thick", "Grubość", 2, 1, 4, 1).color("color", "Kolor", 0);
    public static final Module CINEMATIC = m("cinematic", "Cinematic Bars", Category.HUD, "Czarne pasy u góry i dołu ekranu.", false)
            .num("size", "Wysokość", 36, 10, 120, 2);

    // ───────── WORLD ─────────
    public static final Module JUMP_CIRCLES = m("jump_circles", "Jump Circles", Category.WORLD, "Rozchodzący się pierścień przy skoku.", true)
            .num("radius", "Zasięg", 1.5, 0.5, 3.0, 0.1).num("duration", "Czas [tick]", 10, 4, 30, 1)
            .num("points", "Punkty", 28, 12, 60, 2).num("layers", "Warstwy", 1, 1, 3, 1).color("color", "Kolor", 0);
    public static final Module JUMP_PARTICLES = m("jump_particles", "Jump Particles", Category.WORLD, "Cząsteczki przy skoku.", false)
            .mode("type", "Typ", 0, PARTICLES).num("count", "Ilość", 10, 2, 40, 1).num("spread", "Rozrzut", 0.3, 0.1, 1.0, 0.1)
            .color("color", "Kolor", 0);
    public static final Module AMBIENT = m("ambient", "Ambient Particles", Category.WORLD, "Unoszące się cząsteczki wokół ciebie.", false)
            .mode("type", "Typ", 1, "Dust", "Glow", "End rod", "Spark").num("rate", "Ilość / s", 3, 1, 12, 1)
            .num("range", "Zasięg", 6, 2, 16, 1).color("color", "Kolor", 1);
    public static final Module TRAILS = m("trails", "Trails", Category.WORLD, "Ślad cząsteczek za tobą.", false)
            .mode("type", "Typ", 0, PARTICLES).num("density", "Gęstość", 2, 1, 8, 1).color("color", "Kolor", 0);
    public static final Module JUMP_SEAL = m("jump_seal", "Jump Seal", Category.WORLD, "Magiczny krąg rysowany na ziemi po skoku (nie z cząsteczek).", true)
            .mode("shape", "Kształt", 0, "Ring", "Star", "Clover", "Hexagram", "Spiral")
            .num("radius", "Promień", 1.6, 0.6, 3.5, 0.1).num("duration", "Czas [s]", 1.4, 0.5, 4.0, 0.1)
            .num("spin", "Obrót", 1.5, 0.0, 6.0, 0.25).num("layers", "Warstwy", 2, 1, 3, 1)
            .num("thickness", "Grubość", 1.0, 0.5, 3.0, 0.25).num("glow", "Poświata", 1.0, 0.0, 3.0, 0.25)
            .color("color", "Kolor", 0);
    public static final Module ATMOSPHERE = m("atmosphere", "Atmosphere", Category.WORLD, "Winieta, odcień ekranu i pulsowanie przy niskim HP.", true)
            .num("vignette", "Winieta", 0.45, 0.0, 1.0, 0.05).num("tint", "Odcień", 0.06, 0.0, 0.4, 0.02)
            .color("tint_color", "Kolor odcienia", 0).bool("pulse", "Puls przy niskim HP", true);

    // ───────── COSMETICS ─────────
    public static final Module HAT = m("hat", "Hat", Category.COSMETICS, "Czapka 3D nad głową (widoczna w 3. osobie).", true)
            .mode("style", "Model", 0, "China Hat", "Halo", "Crown", "Horns", "Wizard Hat")
            .num("scale", "Rozmiar", 1.0, 0.5, 2.0, 0.05).num("height", "Wysokość", 0.0, -0.3, 0.6, 0.05)
            .num("glow", "Poświata", 0.8, 0.0, 3.0, 0.2).bool("follow_head", "Podąża za głową", true)
            .bool("spin", "Obrót", false).num("spin_speed", "Prędkość obrotu", 1.5, 0.2, 6.0, 0.1)
            .num("bob", "Unoszenie", 0.03, 0.0, 0.15, 0.01).color("color", "Kolor", 0);
    public static final Module WINGS = m("wings", "Wings", Category.COSMETICS, "Skrzydła 3D za plecami.", false)
            .mode("style", "Model", 0, "Angel", "Demon", "Energy")
            .num("scale", "Rozmiar", 1.0, 0.5, 2.0, 0.05).num("span", "Rozpiętość", 1.0, 0.6, 1.6, 0.05)
            .num("flap", "Machanie", 1.0, 0.2, 3.0, 0.1).num("glow", "Poświata", 0.6, 0.0, 3.0, 0.2)
            .bool("fold_sneak", "Składaj przy skradaniu", true).color("color", "Kolor", 3);
    public static final Module ORBITALS = m("orbitals", "Orbitals", Category.COSMETICS, "Świecące kule krążące wokół ciebie.", false)
            .num("count", "Ilość", 3, 1, 8, 1).num("radius", "Promień", 0.9, 0.4, 2.0, 0.05).num("speed", "Prędkość", 1.0, 0.2, 4.0, 0.1)
            .num("size", "Rozmiar", 1.0, 0.4, 3.0, 0.1).num("height", "Wysokość", 0.6, 0.1, 1.2, 0.05)
            .num("glow", "Poświata", 1.0, 0.0, 3.0, 0.2).bool("trail", "Smuga", true).color("color", "Kolor", 0);

    // ───────── SOUND ─────────
    public static final Module HIT_SOUND = m("hit_sound", "Hit Sounds", Category.SOUND, "Dźwięk po trafieniu.", true)
            .mode("sound", "Dźwięk", 0, "Orb", "Pling", "Bell", "Click", "Chime", "Arrow")
            .num("volume", "Głośność", 0.6, 0.1, 1.0, 0.05).num("pitch", "Wysokość", 1.4, 0.5, 2.0, 0.05)
            .bool("crit", "Inny dźwięk przy krytyku", true);

    // ───────── CLIENT ─────────
    public static final Module CLICK_GUI = m("click_gui", "Click GUI", Category.CLIENT, "Wygląd menu i kolor akcentu całego moda.", true).always()
            .mode("accent", "Akcent", 0, "Emerald", "Lime", "Mint", "Forest", "Teal", "Sky", "Violet", "Amber", "Rose")
            .bool("blur", "Rozmyte tło", true).num("dim", "Przyciemnienie", 0.45, 0.0, 0.9, 0.05)
            .bool("tooltips", "Podpowiedzi", true).bool("click_sound", "Dźwięk kliknięcia", true).bool("credit", "Podpis autora", true);
    public static final Module PERFORMANCE = m("performance", "Performance", Category.CLIENT, "Optymalizacja efektów 3D i cząsteczek (mniej FPS-ów traconych na ozdoby).", true).always()
            .mode("quality", "Jakość efektów 3D", 1, "Low", "Medium", "High", "Ultra")
            .num("max_dots", "Limit kropek / klatkę", 2200, 300, 8000, 100)
            .bool("glow", "Poświata kropek", true).num("particles", "Mnożnik cząsteczek", 1.0, 0.1, 1.0, 0.1)
            .bool("cull_far", "Ukrywaj dalekie efekty", true).num("far_dist", "Dystans [m]", 24, 8, 64, 2);
    public static final Module DEATH = m("death", "Death Screen", Category.CLIENT, "Własny baner na ekranie śmierci.", true)
            .mode("text", "Napis", 0, "GAME OVER", "WASTED", "ELIMINATED").num("scale", "Rozmiar", 3, 1.5, 5, 0.25)
            .num("intensity", "Przyciemnienie", 0.6, 0.0, 1.0, 0.05).num("band", "Wysokość pasa", 46, 30, 90, 2)
            .bool("coords", "Pokaż koordynaty", true);

    public static final List<Module> ALL = List.of(
            HIT_MARKER, DAMAGE_NUMBERS, HIT_PARTICLES, HIT_BUBBLES, TARGET_ESP, TARGET_AURA, KILL_EFFECT, SHARK, SPIRIT, EXPLOSION, TOTEM_POP,
            HUD_STYLE, WATERMARK, COORDS, TARGET_HUD, POTIONS, COOLDOWNS, COMBO, ISLAND, KEYSTROKES, ARMOR_HUD, COMPASS, MODULE_LIST, INFO_HUD, HEALTH_HUD, NOTIFICATIONS, CROSSHAIR, COOLDOWN_RING, CINEMATIC,
            JUMP_CIRCLES, JUMP_PARTICLES, AMBIENT, TRAILS, JUMP_SEAL, SNOW, ATMOSPHERE,
            HAT, WINGS, ORBITALS,
            HIT_SOUND, CLICK_GUI, PERFORMANCE, DEATH);
}
