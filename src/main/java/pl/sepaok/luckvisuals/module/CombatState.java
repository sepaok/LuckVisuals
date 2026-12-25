package pl.sepaok.luckvisuals.module;

import net.minecraft.world.entity.LivingEntity;

/** Stan trafień: ostatni cel, hit marker i combo. */
public final class CombatState {
    private CombatState() {}

    private static long lastHitMs = 0;
    private static int combo = 0;
    private static LivingEntity target;
    private static boolean killHandled = true;
    
    private static long comboMs() { return (long) (Modules.COMBO.n("timeout").value * 1000); }
    private static long targetMs() { return (long) (Modules.TARGET_HUD.n("hold").value * 1000); }
    private static long markerMs() { return (long) Modules.HIT_MARKER.n("duration").value; }
    

    public static void registerHit(LivingEntity e) {
        long now = System.currentTimeMillis();
        if (now - lastHitMs > comboMs()) combo = 0;
        combo++;
        lastHitMs = now;
        target = e;
        killHandled = false;
        pl.sepaok.luckvisuals.HudNew.hit();
    }

    public static int combo() {
        if (System.currentTimeMillis() - lastHitMs > comboMs()) combo = 0;
        return combo;
    }

    public static float markerStrength() {
        long dt = System.currentTimeMillis() - lastHitMs;
        if (lastHitMs == 0 || dt >= markerMs()) return 0f;
        return 1f - (dt / (float) markerMs());
    }

    public static float comboTimeLeft() {
        long dt = System.currentTimeMillis() - lastHitMs;
        return Math.max(0f, 1f - dt / (float) comboMs());
    }

    /** Aktualny cel (null, gdy minęło TARGET_MS od ostatniego trafienia). */
    public static LivingEntity target() {
        if (target == null) return null;
        if (System.currentTimeMillis() - lastHitMs > targetMs()) return null;
        return target;
    }

    /** Zwraca zabity cel dokładnie raz, gdy ten zginął w trakcie okna po trafieniu. */
    public static LivingEntity pollKill() {
        if (target == null || killHandled) return null;
        if (System.currentTimeMillis() - lastHitMs > targetMs()) { killHandled = true; return null; }
        if (target.isDeadOrDying() || target.isRemoved()) { killHandled = true; pl.sepaok.luckvisuals.HudNew.kill(); return target; }
        return null;
    }

    public static void reset() { combo = 0; target = null; killHandled = true; }
}
