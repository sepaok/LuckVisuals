package pl.sepaok.luckvisuals.module;

import java.util.List;

public final class Modules {
    private Modules() {}

    public static final Module WATERMARK  = new Module("Watermark", "Nazwa moda, ping i FPS w rogu ekranu.", true);
    public static final Module COORDS     = new Module("Koordynaty", "Pozycja i kierunek patrzenia.", true);
    public static final Module HIT_MARKER = new Module("Hit Marker", "Zielony X przy celowniku po trafieniu.", true);
    public static final Module COMBO      = new Module("Combo Counter", "Licznik kolejnych trafień.", true);
    public static final Module DEATH      = new Module("Death Screen", "Własny baner na ekranie śmierci.", true);

    public static final List<Module> ALL = List.of(WATERMARK, COORDS, HIT_MARKER, COMBO, DEATH);
}
