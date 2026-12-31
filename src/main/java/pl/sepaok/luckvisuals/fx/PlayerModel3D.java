package pl.sepaok.luckvisuals.fx;

/** Client-side appearance presets for the local player. These currently adjust vanilla model proportions, not custom geometry. */
public final class PlayerModel3D {
    private PlayerModel3D() {}
    private static volatile int selected;
    public static int selected() { return selected; }
    public static void set(int value) { selected = Math.max(0, Math.min(4, value)); }
}
