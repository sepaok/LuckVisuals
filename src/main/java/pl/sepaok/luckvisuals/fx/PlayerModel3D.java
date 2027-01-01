package pl.sepaok.luckvisuals.fx;

/** Client-side selection for the custom local-player geometry renderer. */
public final class PlayerModel3D {
    private PlayerModel3D() {}
    private static volatile int selected;
    public static int selected() { return selected; }
    public static void set(int value) { selected = Math.max(0, Math.min(4, value)); }
}
