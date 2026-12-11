package pl.sepaok.luckvisuals.module;

import net.minecraft.world.entity.LivingEntity;

/** Stan trafień: ostatni cel, hit marker i combo. */
public final class CombatState {
    private CombatState() {}

    private static long lastHitMs = 0;
    private static int combo = 0;
    private static LivingEntity target;
    private static boolean killHandled = true;
    private static final long COMBO_TIMEOUT_MS = 3000;
    private static final long MARKER_MS = 350;
    public static final long TARGET_MS = 6000;

    public static void registerHit(LivingEntity e) {
        long now = System.currentTimeMillis();
        if (now - lastHitMs > COMBO_TIMEOUT_MS) combo = 0;
        combo++;
        lastHitMs = now;
        target = e;
        killHandled = false;
    }

    public static int combo() {
        if (System.currentTimeMillis() - lastHitMs > COMBO_TIMEOUT_MS) combo = 0;
        return combo;
    }

    public static float markerStrength() {
        long dt = System.currentTimeMillis() - lastHitMs;
        if (lastHitMs == 0 || dt >= MARKER_MS) return 0f;
        return 1f - (dt / (float) MARKER_MS);
    }

    public static float comboTimeLeft() {
        long dt = System.currentTimeMillis() - lastHitMs;
        return Math.max(0f, 1f - dt / (float) COMBO_TIMEOUT_MS);
    }

    /** Aktualny cel (null, gdy minęło TARGET_MS od ostatniego trafienia). */
    public static LivingEntity target() {
        if (target == null) return null;
        if (System.currentTimeMillis() - lastHitMs > TARGET_MS) return null;
        return target;
    }

    /** Zwraca zabity cel dokładnie raz, gdy ten zginął w trakcie okna po trafieniu. */
    public static LivingEntity pollKill() {
        if (target == null || killHandled) return null;
        if (System.currentTimeMillis() - lastHitMs > TARGET_MS) { killHandled = true; return null; }
        if (target.isDeadOrDying() || target.isRemoved()) { killHandled = true; return target; }
        return null;
    }

    public static void reset() { combo = 0; target = null; killHandled = true; }
}
