package pl.sepaok.luckvisuals.fx;

/** Client-only full-body appearance preset for the local player. 0 = vanilla, 1 = Sweetie Fox-inspired proportions, 2 = SpongeBob proportions. */
public final class PlayerModel3D {
    private PlayerModel3D() {}
    private static volatile int selected;
    public static int selected() { return selected; }
    public static void set(int value) { selected = Math.max(0, Math.min(2, value)); }
}
