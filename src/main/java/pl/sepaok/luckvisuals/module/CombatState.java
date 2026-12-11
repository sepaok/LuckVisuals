package pl.sepaok.luckvisuals.module;

/** Stan trafień: ostatnie trafienie (hit marker) i combo. */
public final class CombatState {
    private CombatState() {}

    private static long lastHitMs = 0;
    private static int combo = 0;
    private static final long COMBO_TIMEOUT_MS = 3000;
    private static final long MARKER_MS = 350;

    public static void registerHit() {
        long now = System.currentTimeMillis();
        if (now - lastHitMs > COMBO_TIMEOUT_MS) combo = 0;
        combo++;
        lastHitMs = now;
    }

    public static int combo() {
        if (System.currentTimeMillis() - lastHitMs > COMBO_TIMEOUT_MS) combo = 0;
        return combo;
    }

    /** 1.0 tuż po trafieniu, spada do 0 w ciągu MARKER_MS. */
    public static float markerStrength() {
        long dt = System.currentTimeMillis() - lastHitMs;
        if (lastHitMs == 0 || dt >= MARKER_MS) return 0f;
        return 1f - (dt / (float) MARKER_MS);
    }

    public static float comboTimeLeft() {
        long dt = System.currentTimeMillis() - lastHitMs;
        return Math.max(0f, 1f - dt / (float) COMBO_TIMEOUT_MS);
    }

    public static void reset() { combo = 0; }
}
