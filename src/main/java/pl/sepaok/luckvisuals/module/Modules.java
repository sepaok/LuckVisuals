package pl.sepaok.luckvisuals.module;

import java.util.List;

public final class Modules {
    private Modules() {}
    private static Module m(String id, String name, Category c, String d, boolean def) { return new Module(id, name, c, d, def); }

    private static String[] withOriginal(String[] names) {
        String[] out = new String[names.length + 1];
        out[0] = "Oryginalny";
        System.arraycopy(names, 0, out, 1, names.length);
        return out;
    }

    private static final String[] PARTICLES = {"Mix", "Orb", "Star", "Heart", "Diamond", "Clover", "Flake"};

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
            .mode("shape", "Kształt", 0, PARTICLES).num("count", "Ilość", 14, 2, 60, 1)
            .num("speed", "Prędkość", 0.25, 0.05, 1.0, 0.05).num("spread", "Rozrzut", 0.4, 0.1, 1.2, 0.1)
            .num("scale", "Rozmiar", 1.0, 0.5, 3.0, 0.1).color("color", "Kolor", 0);
    public static final Module HIT_BUBBLES = m("hit_bubbles", "Hit Bubbles", Category.COMBAT, "Lekkie, unoszące się iskry po trafieniu.", true)
            .num("count", "Ilość", 6, 1, 20, 1).num("speed", "Prędkość", 0.06, 0.01, 0.2, 0.01);
    public static final Module TARGET_ESP = m("target_esp", "Target ESP", Category.COMBAT, "Aura z cząsteczek wokół bitego celu.", false)
            .mode("mode", "Tryb", 0, "Ring", "Helix", "Orbit", "Halo")
            .num("radius", "Promień", 0.7, 0.3, 2.0, 0.1).num("speed", "Prędkość", 1.0, 0.2, 4.0, 0.1)
            .num("points", "Punkty", 3, 1, 10, 1).color("color", "Kolor", 0);
    public static final Module TARGET_AURA = m("target_aura", "Target Aura", Category.COMBAT, "Świecąca aura 3D na celu, gdy na niego celujesz lub go bijesz.", true)
            .mode("look", "Styl", 0, "Swirl", "Rune Ring", "Halo Ring", "Pillar", "Crown", "Orbit", "Atom", "Helix", "Shield", "Pulse", "Stars", "Hearts")
            .bool("aim", "Gdy celujesz", true).bool("hit", "Po trafieniu", true)
            .num("radius", "Promień", 1.0, 0.6, 2.0, 0.05).num("speed", "Prędkość", 1.0, 0.2, 4.0, 0.1)
            .num("thickness", "Grubość", 1.0, 0.5, 3.0, 0.25).num("glow", "Poświata", 1.4, 0.0, 3.0, 0.2)
            .num("layers", "Warstwy", 2, 1, 3, 1).bool("sweep", "Jasny łuk", true).bool("ticks", "Znaczniki run", true)
            .color("color", "Kolor", 0).color("color2", "Kolor 2", 3);
    public static final Module KILL_EFFECT = m("kill_effect", "Kill Effect", Category.COMBAT, "Efekt po zabiciu celu.", true)
            .mode("style", "Styl", 0, "Burst", "Spiral", "Fountain", "Souls", "Shockwave")
            .num("count", "Ilość", 40, 10, 120, 5).num("speed", "Prędkość", 1.0, 0.3, 3.0, 0.1)
            .color("color", "Kolor", 0).bool("sound", "Dźwięk", true).num("volume", "Głośność", 0.8, 0.1, 1.0, 0.05);
    public static final Module TOTEM_POP = m("totem_pop", "Totem Pop", Category.COMBAT, "Efekt, gdy zużyjesz własny totem.", true)
            .mode("style", "Styl", 0, "Burst", "Fountain", "Spiral").num("count", "Ilość", 30, 10, 100, 5)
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
            .bool("shadow", "Cień", true).bool("bar", "Pasek akcentu", true).bool("sheen", "Połysk", true).bool("glow", "Poświata i gradienty", true).bool("fade", "Płynne pojawianie", true)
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
            .num("scale", "Skala", 1.0, 0.7, 1.6, 0.05).num("y", "Wysokość Y", 4, 0, 40, 1).bool("potions", "Nowe efekty", true).bool("pop", "Animacja pop", true)
            .bool("music", "Muzyka", true).bool("cover", "Okładka", true).bool("music_lyrics", "Tekst piosenki", true)
            .mode("music_palette", "Paleta muzyki", 0, pl.sepaok.luckvisuals.Skin.NAMES);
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
            .bool("time", "Czas w grze", true).bool("biome", "Biom", false)
            .bool("fps", "FPS", false).bool("ping", "Ping", false).bool("nick", "Nick", false).bool("server", "IP serwera", false);
    public static final Module HEALTH_HUD = m("health_hud", "Health HUD", Category.HUD, "Pasek zdrowia, głodu i doświadczenia nad hotbarem.", false)
            .num("width", "Szerokość", 150, 90, 260, 10).num("x", "Przesunięcie X", 0, -200, 200, 5)
            .bool("hunger", "Głód", true).bool("armor", "Pancerz", true).bool("xp", "Doświadczenie", true);
    public static final Module NOTIFICATIONS = m("notifications", "Notifications", Category.HUD, "Powiadomienia przy włączaniu modułów i zdarzeniach.", true)
            .num("duration", "Czas [s]", 2.5, 1.0, 6.0, 0.5);
    public static final Module SNOW = m("snow", "Snow Overlay", Category.AMBIENCE, "Płatki śniegu na ekranie.", false)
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
            .mode("shape", "Kształt", 0, PARTICLES).num("count", "Ilość", 10, 2, 40, 1).num("spread", "Rozrzut", 0.3, 0.1, 1.0, 0.1)
            .color("color", "Kolor", 0);
    public static final Module AMBIENT = m("ambient", "Ambient Particles", Category.WORLD, "Unoszące się cząsteczki wokół ciebie.", false)
            .mode("type", "Typ", 1, "Orb", "Flake", "Star", "Clover").num("rate", "Ilość / s", 3, 1, 12, 1)
            .num("range", "Zasięg", 6, 2, 16, 1).color("color", "Kolor", 1);
    public static final Module TRAILS = m("trails", "Trails", Category.WORLD, "Świecąca smuga z symbolami i pierścień pod nogami.", false)
            .color("color", "Kolor", 0).color("color2", "Kolor 2", 3).num("length", "Długość [s]", 1.2, 0.4, 3.0, 0.2)
            .num("width", "Grubość", 1.0, 0.5, 2.5, 0.25).num("symbols", "Symbole", 1, 0, 3, 1).bool("ring", "Pierścień pod nogami", true);
    public static final Module JUMP_SEAL = m("jump_seal", "Jump Seal", Category.WORLD, "Magiczny krąg rysowany na ziemi po skoku (nie z cząsteczek).", true)
            .mode("shape", "Kształt", 0, "Ring", "Star", "Clover", "Hexagram", "Spiral")
            .num("radius", "Promień", 1.6, 0.6, 3.5, 0.1).num("duration", "Czas [s]", 1.4, 0.5, 4.0, 0.1)
            .num("spin", "Obrót", 1.5, 0.0, 6.0, 0.25).num("layers", "Warstwy", 2, 1, 3, 1)
            .num("thickness", "Grubość", 1.0, 0.5, 3.0, 0.25).num("glow", "Poświata", 1.0, 0.0, 3.0, 0.25)
            .color("color", "Kolor", 0);
    public static final Module ATMOSPHERE = m("atmosphere", "Atmosphere", Category.AMBIENCE, "Winieta, odcień ekranu i pulsowanie przy niskim HP.", true)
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

    // ───────── ENTITIES (dodatkowe) ─────────
    public static final Module PLAYER_ESP = m("player_esp", "Player ESP", Category.COMBAT, "Ramka 3D wokół innych graczy.", false)
            .mode("style", "Styl", 0, "Narożniki", "Pełna ramka").num("range", "Zasięg", 48, 8, 128, 4).num("max", "Max graczy", 10, 1, 30, 1)
            .num("thickness", "Grubość", 1.0, 0.5, 3.0, 0.25).num("glow", "Poświata", 1.0, 0.0, 3.0, 0.25)
            .bool("health_color", "Kolor wg zdrowia", false).color("color", "Kolor", 0);
    public static final Module HITBOXES = m("hitboxes", "Hitboxes", Category.COMBAT, "Kolorowe hitboxy istot (własne, obok waniliowych).", false)
            .mode("targets", "Cele", 0, "Gracze", "Istoty żywe", "Wszystko").num("range", "Zasięg", 24, 4, 64, 2)
            .num("thickness", "Grubość", 1.0, 0.5, 3.0, 0.25).num("glow", "Poświata", 0.5, 0.0, 3.0, 0.25)
            .bool("by_type", "Kolor wg typu", true).bool("eye_line", "Linia oczu", false).color("color", "Kolor", 0);
    public static final Module HIT_WAVE = m("hit_wave", "Hit Wave", Category.COMBAT, "Fala rozchodząca się z miejsca trafienia.", true)
            .num("radius", "Zasięg", 1.6, 0.6, 4.0, 0.1).num("duration", "Czas [ms]", 500, 200, 1500, 50)
            .bool("bubble", "Pionowa fala", true).bool("on_crit", "Większa przy krytyku", true).color("color", "Kolor", 0);
    public static final Module COMPANION = m("companion", "Companion", Category.COSMETICS, "Mały, świecący towarzysz podążający za tobą.", false)
            .num("scale", "Rozmiar", 1.0, 0.5, 2.5, 0.1).num("height", "Wysokość", 0.2, -0.5, 1.0, 0.05).num("side", "Odsunięcie", 0.8, 0.2, 2.0, 0.1)
            .num("follow", "Szybkość podążania", 1.5, 0.4, 4.0, 0.1).bool("sparkles", "Iskry", true).color("color", "Kolor", 0);
    public static final Module PLAYER_AURA = m("player_aura", "Player Aura", Category.COSMETICS, "Aura 3D wokół ciebie (widoczna w 3. osobie).", false)
            .mode("look", "Styl", 0, "Swirl", "Rune Ring", "Halo Ring", "Pillar", "Crown", "Orbit", "Atom", "Helix", "Shield", "Pulse", "Stars", "Hearts")
            .num("radius", "Promień", 1.0, 0.6, 2.0, 0.05).num("speed", "Prędkość", 1.0, 0.2, 4.0, 0.1)
            .num("thickness", "Grubość", 1.0, 0.5, 3.0, 0.25).num("glow", "Poświata", 1.4, 0.0, 3.0, 0.2)
            .num("layers", "Warstwy", 2, 1, 3, 1).bool("sweep", "Jasny łuk", true).bool("ticks", "Znaczniki run", true)
            .color("color", "Kolor", 0).color("color2", "Kolor 2", 3);
    public static final Module CAPE_3D = m("cape_3d", "3D Cape", Category.COSMETICS, "Falująca peleryna 3D reagująca na ruch.", false)
            .num("length", "Długość", 1.2, 0.6, 2.0, 0.1).num("width", "Szerokość", 1.0, 0.6, 1.6, 0.05).num("wave", "Falowanie", 1.0, 0.0, 3.0, 0.1)
            .color("color", "Kolor", 0).color("color2", "Kolor 2", 14);
    public static final Module TARGET_HEALTH = m("target_health", "Target Health", Category.HUD, "Pasek zdrowia nad głową celu.", false)
            .num("scale", "Rozmiar", 1.0, 0.6, 2.0, 0.1).bool("name", "Nick", true).bool("value", "Wartość", true);

    // ───────── CAMERA ─────────
    public static final Module ZOOM = m("zoom", "Zoom", Category.CAMERA, "Przybliżenie po przytrzymaniu klawisza (domyślnie C).", true)
            .num("fov", "FOV przy zoomie", 30, 30, 70, 1).bool("smooth", "Płynne przejście", true);
    public static final Module AUTO_SPRINT = m("auto_sprint", "Auto Sprint", Category.CAMERA, "Automatyczny sprint podczas chodzenia do przodu.", false);
    public static final Module CAMERA_TWEAKS = m("camera_tweaks", "Camera Tweaks", Category.CAMERA, "Wyłączanie kołysania, trzęsienia przy obrażeniach i zmian FOV.", false)
            .bool("no_bob", "Bez kołysania", true).bool("no_hurt", "Bez przechyłu przy obrażeniach", true).bool("no_fov", "Bez zmian FOV (sprint, mikstury)", false);
    public static final Module SLASH = m("slash", "Swing Slash", Category.CAMERA, "Świetlisty łuk ciosu przy każdym zamachu.", true)
            .mode("style", "Styl", 0, "Skośny", "Poziomy", "Pionowy", "Krzyż").num("size", "Rozmiar", 1.1, 0.5, 2.0, 0.1)
            .num("thickness", "Grubość", 1.0, 0.5, 3.0, 0.25).num("length", "Długość smugi", 0.55, 0.2, 0.9, 0.05)
            .num("duration", "Czas", 0.22, 0.1, 0.6, 0.02).num("glow", "Poświata", 1.0, 0.0, 3.0, 0.2)
            .color("color", "Kolor", 3).color("color2", "Kolor 2", 0);

    // ───────── WORLD (dodatkowe) ─────────
    public static final Module BLOCK_SHOCKWAVE = m("block_shockwave", "Block Shockwave", Category.WORLD, "Fala przy stawianiu i niszczeniu bloków.", true)
            .num("radius", "Zasięg", 1.3, 0.5, 3.0, 0.1).num("duration", "Czas [ms]", 450, 200, 1200, 50)
            .bool("place", "Stawianie", true).bool("break_", "Niszczenie", true).color("color", "Kolor", 0);
    public static final Module EDGE_GLOW = m("edge_glow", "Edge Glow", Category.WORLD, "Świecące krawędzie ekranu.", false)
            .num("size", "Szerokość", 40, 12, 120, 2).num("intensity", "Intensywność", 0.8, 0.2, 1.5, 0.05)
            .bool("pulse", "Pulsowanie", true).bool("low_hp", "Czerwień przy niskim HP", true).color("color", "Kolor", 0);
    public static final Module COLOR_GRADING = m("color_grading", "Color Grading", Category.WORLD, "Odcień kolorystyczny całego obrazu (gradient góra-dół).", false)
            .mode("look", "Look", 0, "Warm", "Cool", "Emerald", "Sunset", "Violet", "Rose").num("strength", "Siła", 0.6, 0.1, 1.5, 0.05);
    public static final Module BLOCK_OUTLINE = m("block_outline", "Block Outline", Category.WORLD, "Kolorowy, świecący obrys bloku, na który patrzysz.", true)
            .num("thickness", "Grubość", 1.0, 0.5, 3.0, 0.25).num("glow", "Poświata", 1.0, 0.0, 3.0, 0.25)
            .bool("pulse", "Pulsowanie", true).color("color", "Kolor", 0);
    public static final Module CLEAN_VIEW = m("clean_view", "Clean View", Category.WORLD, "Ukrywa waniliowe paski zdrowia/głodu/pancerza, gdy działa Health HUD.", false)
            .bool("hide_health", "Ukryj zdrowie", true).bool("hide_food", "Ukryj głód", true).bool("hide_armor", "Ukryj pancerz", true);

    // ───────── AMBIENCE ─────────
    public static final Module AURORA = m("aurora", "Aurora", Category.AMBIENCE, "Zorza polarna na niebie (półprzezroczyste zasłony światła).", false)
            .bool("night_only", "Tylko w nocy", true).num("columns", "Kolumny", 36, 12, 80, 2).num("height", "Wysokość", 40, 10, 90, 2)
            .num("spread", "Rozpiętość [°]", 60, 20, 120, 5).num("direction", "Kierunek [°]", 0, 0, 359, 5)
            .num("speed", "Prędkość", 1.0, 0.2, 3.0, 0.1).num("opacity", "Przezroczystość", 70, 20, 140, 5)
            .color("color", "Kolor", 15).color("color2", "Kolor 2", 9);
    public static final Module LYRICS = m("lyrics", "3D Lyrics", Category.AMBIENCE, "Tekst granego utworu (Spotify, Windows 11) zawieszony w przestrzeni.", false)
            .mode("mode", "Tryb", 0, "Floating 3D", "Ekran")
            .num("size", "Rozmiar", 1.6, 0.5, 5.0, 0.1).num("distance", "Dystans", 16, 4, 48, 1).num("spread", "Rozrzut [°]", 55, 10, 120, 5)
            .num("height", "Wysokość [°]", 10, -20, 50, 1).num("lines", "Maks. linii", 4, 1, 8, 1)
            .num("offset", "Korekta czasu [ms]", 0, -2000, 2000, 50)
            .mode("fill", "Kolor tekstu", 1, "Jeden kolor", "Gradient", "Gradient animowany")
            .color("color", "Kolor (początek)", 3).color("color2", "Kolor (koniec)", 0)
            .bool("outline", "Ciemny obrys", true)
            .bool("deep", "Prawdziwe 3D (głębia liter)", true).num("depth", "Grubość liter", 1.0, 0.3, 2.5, 0.1)
            .bool("follow", "Podąża za tobą", true)
            .mode("vanish", "Animacja znikania", 1, pl.sepaok.luckvisuals.fx.TextFx.NAMES)
            .num("vanish_time", "Czas znikania [s]", 1.0, 0.3, 2.0, 0.1)
            .mode("appear", "Animacja pojawiania", 1, pl.sepaok.luckvisuals.fx.TextFx.appearNames())
            .bool("card", "Karta utworu", true).bool("debug", "Status (diagnostyka)", false)
            .bool("online", "Pobieraj teksty z LRCLIB", true);
    public static final Module CUSTOM_SKY = m("custom_sky", "Custom Sky", Category.AMBIENCE, "Niebo z błyskawicami, mgławicą, galaktyką i szklana podłoga.", false)
            .mode("preset", "Niebo", 0, "Sunrise", "Space", "Glamour", "Day", "Plasma", "Nebula", "Galaxy")
            .bool("own_colors", "Własne kolory", false).color("color", "Kolor nieba", 9).color("color2", "Kolor horyzontu", 7)
            .num("brightness", "Jasność nieba", 0.45, 0.05, 1.0, 0.05).num("stars", "Gwiazdy gry", 1.0, 0.0, 1.0, 0.05)
            .num("fog", "Kolor mgły", 0.6, 0.0, 1.0, 0.05).bool("planets", "Planety", true)
            .num("planet_size", "Rozmiar planet", 1.0, 0.5, 2.0, 0.1).num("nebula", "Mgławice i zorza", 1.0, 0.0, 1.5, 0.1)
            .bool("meteors", "Spadające gwiazdy", true).num("reflect", "Szklana podłoga (odbicia)", 0.6, 0.0, 1.0, 0.05).color("color3", "Kolor iskier i zorzy", 0);
    public static final Module FULLBRIGHT = m("fullbright", "Fullbright", Category.AMBIENCE, "Maksymalna jasność (gamma + klientowy night vision).", false)
            .bool("night_vision", "Klientowy night vision", true);
    public static final Module WEATHER = m("weather", "Time & Weather", Category.AMBIENCE, "Czysta pogoda po stronie klienta.", false)
            .bool("clear", "Bez deszczu i burz", true);

    // ───────── SOUND ─────────
    public static final Module HIT_SOUND = m("hit_sound", "Hit Sounds", Category.SOUND, "Dźwięk po trafieniu.", true)
            .mode("sound", "Dźwięk", 0, "Orb", "Pling", "Bell", "Click", "Chime", "Arrow",
                    "Skeet", "Bubble", "Coin", "Kryształ", "Punch", "Laser", "Drewno", "Pop", "Metal", "Kropla")
            .num("volume", "Głośność", 0.6, 0.1, 1.0, 0.05).num("pitch", "Wysokość", 1.4, 0.5, 2.0, 0.05)
            .bool("crit", "Inny dźwięk przy krytyku", true);

    // ───────── CLIENT ─────────
    public static final Module CLICK_GUI = m("click_gui", "Click GUI", Category.CLIENT, "Wygląd menu i kolor akcentu całego moda.", true).always()
            .mode("accent", "Akcent", 0, "Emerald", "Lime", "Mint", "Forest", "Teal", "Sky", "Violet", "Amber", "Rose", "Indigo")
            .bool("blur", "Rozmyte tło", true).num("dim", "Przyciemnienie", 0.45, 0.0, 0.9, 0.05)
            .bool("tooltips", "Podpowiedzi", true).bool("click_sound", "Dźwięk kliknięcia", true).bool("credit", "Podpis autora", true);
    public static final Module PERFORMANCE = m("performance", "Performance", Category.CLIENT, "Optymalizacja efektów 3D i cząsteczek (mniej FPS-ów traconych na ozdoby).", true).always()
            .mode("quality", "Jakość efektów 3D", 1, "Low", "Medium", "High", "Ultra")
            .num("max_dots", "Limit kropek / klatkę", 3500, 300, 9000, 100)
            .bool("glow", "Poświata kropek", true).num("particles", "Mnożnik cząsteczek", 1.0, 0.1, 1.0, 0.1)
            .bool("cull_far", "Ukrywaj dalekie efekty", true).num("far_dist", "Dystans [m]", 24, 8, 64, 2);
    public static final Module DEATH = m("death", "Death Screen", Category.CLIENT, "Własny baner na ekranie śmierci.", true)
            .mode("text", "Napis", 0, "GAME OVER", "WASTED", "ELIMINATED").num("scale", "Rozmiar", 3, 1.5, 5, 0.25)
            .num("intensity", "Przyciemnienie", 0.6, 0.0, 1.0, 0.05).num("band", "Wysokość pasa", 46, 30, 90, 2)
            .bool("coords", "Pokaż koordynaty", true);

    public static final Module HUD_COLORS = m("hud_colors", "HUD Colors", Category.CLIENT, "Jeden zestaw kolorów dla całego HUD i menu. Wyłącz, aby wrócić do palet.", false)
            .rgb("accent", "Akcent", 0x39E07A).rgb("background", "Tło", 0x070C09).rgb("border", "Ramki", 0x2FBF5F)
            .rgb("icons", "Ikony", 0x5CF0C0).rgb("text", "Tekst", 0xE6F8EC);
    public static final Module CPS = m("cps", "CPS Counter", Category.HUD, "Kliknięcia na sekundę, lewy i prawy przycisk.", false)
            .bool("right", "Prawy przycisk", true);
    public static final Module SESSION = m("session", "Session Stats", Category.HUD, "Czas gry, trafienia, zabójstwa, śmierci i K/D od uruchomienia.", false);
    public static final Module SPEED_GRAPH = m("speed_graph", "Speed Graph", Category.HUD, "Wykres prędkości z ostatnich 6 sekund.", false);
    public static final Module KILL_STREAK = m("kill_streak", "Kill Streak", Category.COMBAT, "Baner z serią zabójstw bez śmierci.", true)
            .num("from", "Od ilu", 2, 1, 5, 1).num("size", "Rozmiar", 1.8, 1.0, 3.0, 0.1).color("color", "Kolor", 4);

    public static final Module VIBRANCE = m("vibrance", "Vibrance & Saturation", Category.AMBIENCE, "Żywsze kolory świata (shader w stylu ReShade). HUD i napisy zostają bez zmian.", false)
            .num("vibrance", "Vibrance", 1.0, 0.0, 2.0, 0.05).num("saturation", "Saturation", 1.0, 0.0, 2.0, 0.05)
            .bool("protect", "Chroń skórę i światła", true);

    public static final Module NEON = m("neon", "Neon Cosmetics", Category.COSMETICS, "Neonowe skrzydła, korony, buty i aury na twojej postaci. Przeciągaj je w zakładce Skin.", false)
            .mode("back", "Plecy", 0, "—", "Seraph", "Butterfly", "Dragon", "Blade", "Sun Wheel", "Cape", "Swords")
            .mode("head", "Głowa", 0, "—", "Crown", "Halo", "Horns", "Neon Hat", "Ice Horns", "Fire Horns")
            .mode("face", "Twarz", 0, "—", "Visor", "Headband")
            .mode("arms", "Ręce", 0, "—", "Rings", "Claws")
            .mode("feet", "Stopy", 0, "—", "Sneakers", "Ankle Rings", "Wing Shoes")
            .mode("aura", "Aura", 0, "—", "Orbit", "Comet", "Floor Ring")
            .color("color", "Kolor", 11).bool("one_color", "Jeden kolor", true).color("color2", "Drugi kolor", 7)
            .mode("horn_color", "Kolor rogów", 0, withOriginal(pl.sepaok.luckvisuals.Palette.NAMES))
            .bool("filled", "Wypełnienie", true).num("glow", "Poświata", 0.7, 0.0, 1.0, 0.05)
            .num("motion", "Ruch", 1.0, 0.0, 2.0, 0.1).num("scale", "Rozmiar", 1.0, 0.6, 1.5, 0.05)
            .mode("effect", "Efekt", 0, "Stały", "Płynący", "Oddech");
    public static final Module SKIN_FX = m("skin_fx", "Skin FX", Category.COSMETICS, "Kolor i efekt nałożony na twój skin (widzisz tylko ty).", false)
            .mode("style", "Styl", 0, "Aura", "Plasma", "Hologram", "Kryształ", "Gwiazdy", "Neon")
            .color("color", "Kolor", 6).color("color2", "Kolor 2", 9)
            .num("strength", "Siła efektu (0 = sam skin)", 0.65, 0.1, 1.0, 0.05)
            .num("speed", "Prędkość", 1.0, 0.0, 3.0, 0.1).num("alpha", "Krycie", 0.9, 0.3, 1.0, 0.05)
            .bool("outline", "Świecący obrys", true).bool("tint_cosmetics", "Efekt też na kosmetykach", true);
    public static final Module HEADLESS = m("headless", "Bez głowy", Category.COSMETICS, "Ukrywa głowę twojej postaci (tylko u ciebie).", false);

    public static final Module TEXT_STYLE = m("text_style", "Czcionka i animacje", Category.CLIENT, "Czcionka całej gry i sposób znikania napisów.", true).always()
            .mode("font", "Czcionka", 0, pl.sepaok.luckvisuals.fx.Fonts.NAMES)
            .mode("anim", "Znikanie (powiadomienia itp.)", 1, pl.sepaok.luckvisuals.fx.TextFx.NAMES)
            .num("time", "Czas znikania [s]", 0.8, 0.2, 2.0, 0.1);

    public static final Module KILL_ANIM = m("kill_anim", "Kill Animation", Category.COMBAT, "Moneta, UFO, czarna dziura, nagrobek, łamanie ciała albo wielka pięść.", true)
            .mode("style", "Animacja", 0, pl.sepaok.luckvisuals.fx.KillShow.NAMES)
            .mode("coin", "Jaka moneta", 0, pl.sepaok.luckvisuals.fx.KillGeo.COINS)
            .num("scale", "Rozmiar", 1.0, 0.5, 2.0, 0.1).bool("only", "Wyłącz rekina, duszka i wybuch", true)
            .bool("sound", "Dźwięk", true).num("volume", "Głośność", 0.8, 0.1, 1.0, 0.05);
    public static final Module EMOTES = m("emotes", "Emotki", Category.COSMETICS, "Koło emotek pod klawiszem B (zmienisz w Sterowaniu). Widzisz je tylko ty.", true)
            .bool("camera", "Kamera z przodu podczas emotki", true);
    public static final Module COIN_AURA = m("coin_aura", "Coin Aura", Category.COSMETICS, "Monety BTC, SOL, LTC, ETH i TRX latają wokół ciebie.", false)
            .num("radius", "Promień", 1.0, 0.6, 2.0, 0.05).num("size", "Rozmiar monet", 1.0, 0.5, 2.0, 0.1)
            .num("speed", "Prędkość", 1.0, 0.2, 3.0, 0.1).num("height", "Wysokość", 1.0, 0.2, 2.0, 0.1)
            .bool("first_person", "Widoczna w pierwszej osobie", false);
    public static final Module VIEW_MODEL = m("view_model", "View Model", Category.CAMERA, "Pozycja, obrót i rozmiar rąk w pierwszej osobie.", false)
            .num("x", "Na boki", 0.0, -0.6, 0.6, 0.02).num("y", "Góra / dół", 0.0, -0.6, 0.6, 0.02).num("z", "Przód / tył", 0.0, -0.8, 0.6, 0.02)
            .num("rot_x", "Obrót X", 0, -90, 90, 5).num("rot_y", "Obrót Y", 0, -90, 90, 5).num("rot_z", "Obrót Z", 0, -90, 90, 5)
            .num("scale", "Rozmiar", 1.0, 0.3, 1.8, 0.05);
    public static final Module SWING = m("swing", "Swing Animations", Category.CAMERA, "Własne animacje uderzenia w pierwszej osobie.", false)
            .mode("style", "Animacja", 0, pl.sepaok.luckvisuals.camera.SwingAnim.NAMES)
            .num("strength", "Siła", 1.0, 0.2, 2.0, 0.1).num("speed", "Prędkość", 1.0, 0.4, 2.0, 0.1)
            .bool("no_dip", "Miecz nie opada", true);
    public static final Module TIME_CHANGER = m("time_changer", "Time Changer", Category.AMBIENCE, "Własna pora dnia, tylko u ciebie.", false)
            .mode("preset", "Pora", 0, pl.sepaok.luckvisuals.world.TimeChanger.PRESETS)
            .num("hour", "Godzina (Własna)", 17, 0, 24, 0.5);
    public static final Module ITEM_PHYSICS = m("item_physics", "Item Physics", Category.WORLD, "Wyrzucone przedmioty leżą na ziemi.", false)
            .num("spin", "Obrót w locie", 1.0, 0.0, 3.0, 0.25);
    public static final Module HOTBAR = m("hotbar", "Własny Hotbar", Category.HUD, "Zaokrąglony hotbar w kolorach moda.", false)
            .num("opacity", "Krycie tła", 0.7, 0.2, 1.0, 0.05).num("radius", "Zaokrąglenie", 5, 0, 8, 1)
            .bool("border", "Obramowanie", true).bool("smooth", "Płynne zaznaczenie", true);
    public static final Module KNIFE = m("knife", "Nóż", Category.KNIVES, "Nóż zamiast miecza w ręce (widzisz go tylko ty).", false)
            .mode("knife", "Nóż", 1, pl.sepaok.luckvisuals.knife.KnifeGeo.KNIVES)
            .mode("finish", "Kolor", 2, pl.sepaok.luckvisuals.knife.KnifeGeo.FINISHES)
            .num("scale", "Rozmiar", 1.0, 0.6, 1.5, 0.05).num("speed", "Prędkość animacji", 1.0, 0.5, 2.0, 0.1)
            .bool("draw", "Animacja wyciągania", true)
            .mode("hand", "Ręka", 0, "Rękawica", "Mój skin");
    public static final Module BADGE = m("badge", "Koniczynka", Category.COSMETICS, "Koniczynka przy nickach graczy z modem. Wysyła UUID i skrót adresu serwera.", true);
    public static final Module SYNC = m("sync", "Widoczne u innych", Category.COSMETICS, "Emotki i kosmetyki widzą inni z modem. Wysyła UUID, miejsce emotki i skrót adresu serwera.", false);
    public static final Module JUMP_BLOCKS = m("jump_blocks", "Jump Blocks", Category.WORLD, "Bloki dookoła rozświetlają się po skoku.", true)
            .mode("style", "Styl", 2, "Wypełnienie", "Siatka", "Oba").color("color", "Kolor", 0)
            .num("radius", "Zasięg", 4.5, 2.0, 9.0, 0.5).num("time", "Czas [s]", 1.1, 0.4, 2.5, 0.1);

    public static final Module HIT_COLOR = m("hit_color", "Hit Color", Category.COMBAT, "Własny kolor bitych mobów i graczy (zamiast czerwonego).", false)
            .color("color", "Kolor", 0).num("strength", "Siła", 0.45, 0.1, 0.9, 0.05);
    public static final Module TOTEM_GHOST = m("totem_ghost", "Totem Ghost", Category.COMBAT, "Gdy komuś pęknie totem, w górę unosi się duch.", false)
            .color("color", "Kolor", 0).num("time", "Czas [s]", 1.6, 0.6, 3.0, 0.1).num("height", "Wysokość", 2.0, 0.5, 4.0, 0.25).bool("own", "Też mój", true);
    public static final Module SWORD_TRAIL = m("sword_trail", "Sword Trail", Category.COMBAT, "Smuga za ostrzem miecza podczas zamachu.", false)
            .color("color", "Kolor", 0).color("color2", "Kolor 2", 3).num("length", "Długość [ms]", 180, 80, 400, 20)
            .num("alpha", "Jasność", 0.7, 0.2, 1.0, 0.05);
    public static final Module PEARL_TRAIL = m("pearl_trail", "Pearl Trail", Category.WORLD, "Świecący ślad za twoją perłą endera i znacznik lądowania.", false)
            .color("color", "Kolor", 0).num("width", "Szerokość", 0.12, 0.04, 0.4, 0.02).num("time", "Czas [s]", 1.5, 0.4, 4.0, 0.1);
    public static final Module WAYPOINTS = m("waypoints", "Waypointy", Category.WORLD, "N dodaje punkt, DELETE usuwa najbliższy. Też /luck wp.", false)
            .color("color", "Kolor", 0).bool("beam", "Słup światła", true).bool("distance", "Dystans", true).bool("death", "Punkt śmierci", true);
    public static final Module TOGGLE_SNEAK = m("toggle_sneak", "Toggle Sneak", Category.CAMERA, "Skradanie przełącza się jednym wciśnięciem.", false);
    public static final Module LOW_FIRE = m("low_fire", "Low Fire", Category.CAMERA, "Niższy ogień na ekranie, gdy się palisz.", false)
            .num("lower", "Obniżenie", 0.3, 0.05, 0.6, 0.05);
    public static final Module FOG_CLOUDS = m("fog_clouds", "Mgła i chmury", Category.AMBIENCE, "Własny kolor mgły i chmur.", false)
            .bool("fog", "Kolor mgły", true).color("fog_color", "Mgła", 0).num("fog_strength", "Siła mgły", 0.8, 0.1, 1.0, 0.05)
            .bool("clouds", "Kolor chmur", true).color("cloud_color", "Chmury", 3);
    public static final Module MOTION_BLUR = m("motion_blur", "Motion Blur", Category.AMBIENCE, "Rozmycie ruchu (HUD zostaje ostry).", false)
            .num("strength", "Siła", 0.45, 0.1, 0.85, 0.05);

    public static final Module CHARACTERS = m("characters", "Postacie", Category.COSMETICS, "Bulwa albo Kitsu zamiast twojej postaci (F5) lub jako towarzysz. Widzisz je tylko ty.", false)
            .mode("who", "Postać", 0, pl.sepaok.luckvisuals.fx.CharGeo.NAMES).mode("mode", "Tryb", 0, "Zamiast mnie", "Towarzysz")
            .num("scale", "Rozmiar", 1.0, 0.4, 1.6, 0.05);

    public static final List<Module> ALL = List.of(
            HIT_MARKER, DAMAGE_NUMBERS, HIT_PARTICLES, HIT_BUBBLES, TARGET_ESP, TARGET_AURA, KILL_EFFECT, SHARK, SPIRIT, EXPLOSION, TOTEM_POP, PLAYER_ESP, HITBOXES, HIT_WAVE,
            HUD_STYLE, WATERMARK, COORDS, TARGET_HUD, POTIONS, COOLDOWNS, COMBO, ISLAND, KEYSTROKES, ARMOR_HUD, COMPASS, MODULE_LIST, INFO_HUD, HEALTH_HUD, NOTIFICATIONS, TARGET_HEALTH, CROSSHAIR, COOLDOWN_RING, CINEMATIC,
            JUMP_CIRCLES, JUMP_PARTICLES, AMBIENT, TRAILS, JUMP_SEAL, SNOW, ATMOSPHERE,
            HAT, WINGS, ORBITALS, COMPANION, PLAYER_AURA, CAPE_3D,
            ZOOM, AUTO_SPRINT, CAMERA_TWEAKS, SLASH,
            BLOCK_SHOCKWAVE, EDGE_GLOW, COLOR_GRADING, BLOCK_OUTLINE, CLEAN_VIEW,
            AURORA, LYRICS, CUSTOM_SKY, FULLBRIGHT, WEATHER,
            HIT_SOUND, CLICK_GUI, HUD_COLORS, PERFORMANCE, DEATH, CPS, SESSION, SPEED_GRAPH, KILL_STREAK, VIBRANCE,
            NEON, SKIN_FX, HEADLESS, TEXT_STYLE, KILL_ANIM, JUMP_BLOCKS, EMOTES, COIN_AURA, BADGE, SYNC, VIEW_MODEL, SWING, TIME_CHANGER, ITEM_PHYSICS, HOTBAR, KNIFE,
            HIT_COLOR, TOTEM_GHOST, SWORD_TRAIL, PEARL_TRAIL, WAYPOINTS, TOGGLE_SNEAK, LOW_FIRE, FOG_CLOUDS, MOTION_BLUR, CHARACTERS);

    static {
        for (Module m : new Module[]{WATERMARK, COORDS, TARGET_HUD, POTIONS, COOLDOWNS, COMBO, ISLAND, KEYSTROKES, ARMOR_HUD,
                COMPASS, MODULE_LIST, INFO_HUD, HEALTH_HUD, NOTIFICATIONS, LYRICS,
                CPS, SESSION, SPEED_GRAPH})
            m.mode("palette", "Paleta", 0, pl.sepaok.luckvisuals.Skin.NAMES);
    }
}
