package pl.sepaok.luckvisuals;

import pl.sepaok.luckvisuals.module.Modules;

/** Globalne ustawienia wyglądu HUD-u (moduł HUD Style). */
public final class Style {
    private Style() {}
    public static float scale() { return Modules.HUD_STYLE.n("scale").f(); }
    public static float opacity() { return Modules.HUD_STYLE.n("opacity").f(); }
    public static int radius() { return Modules.HUD_STYLE.n("radius").i(); }
    public static boolean border() { return Modules.HUD_STYLE.b("border").value; }
    public static boolean shadow() { return Modules.HUD_STYLE.b("shadow").value; }
    public static boolean bar() { return Modules.HUD_STYLE.b("bar").value; }
    public static int panelMode() { return Modules.HUD_STYLE.m("panel").index; }
    public static boolean animBorder() { return Modules.HUD_STYLE.b("rainbow_border").value; }
    public static boolean fade() { return Modules.HUD_STYLE.b("fade").value; }
    public static boolean glow() { return Modules.HUD_STYLE.b("glow").value; }
    public static boolean sheen() { return Modules.HUD_STYLE.b("sheen").value; }
}
