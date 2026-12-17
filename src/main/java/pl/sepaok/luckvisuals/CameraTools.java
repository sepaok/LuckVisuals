package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Moduły sterujące opcjami klienta: Zoom, Auto Sprint, Camera Tweaks, Fullbright, Time & Weather. Oryginalne wartości są przywracane. */
public final class CameraTools {
    private CameraTools() {}

    private static Integer origFov;
    private static Boolean origBob;
    private static Double origTilt, origFovFx, origGamma;
    private static int nvTimer;

    public static void tick(Minecraft mc, boolean zoomDown) {
        Options o = mc.options;
        Player p = mc.player;

        // Zoom (przytrzymaj klawisz)
        Module z = Modules.ZOOM;
        if (z.on() && zoomDown && p != null && mc.screen == null) {
            if (origFov == null) origFov = o.fov().get();
            int target = Math.max(30, Math.min(110, z.n("fov").i()));
            int cur = o.fov().get();
            int next = z.b("smooth").value ? cur + (int) Math.signum(target - cur) * Math.min(Math.abs(target - cur), 6) : target;
            if (next != cur) o.fov().set(next);
        } else if (origFov != null) {
            int cur = o.fov().get();
            int next = cur + (int) Math.signum(origFov - cur) * Math.min(Math.abs(origFov - cur), 8);
            if (next != cur) o.fov().set(next);
            if (next == origFov) origFov = null;
        }

        // Camera Tweaks
        Module ct = Modules.CAMERA_TWEAKS;
        if (ct.on()) {
            if (origBob == null) origBob = o.bobView().get();
            if (origTilt == null) origTilt = o.damageTiltStrength().get();
            if (origFovFx == null) origFovFx = o.fovEffectScale().get();
            if (ct.b("no_bob").value) { if (o.bobView().get()) o.bobView().set(false); }
            else if (origBob != null && o.bobView().get() != origBob) o.bobView().set(origBob);
            if (ct.b("no_hurt").value) { if (o.damageTiltStrength().get() != 0.0) o.damageTiltStrength().set(0.0); }
            else if (o.damageTiltStrength().get() != origTilt) o.damageTiltStrength().set(origTilt);
            double fx = ct.b("no_fov").value ? 0.0 : origFovFx;
            if (o.fovEffectScale().get() != fx) o.fovEffectScale().set(fx);
        } else restoreCamera(o);

        // Fullbright (gamma + opcjonalny klientowy night vision)
        Module fb = Modules.FULLBRIGHT;
        if (fb.on()) {
            if (origGamma == null) origGamma = o.gamma().get();
            if (o.gamma().get() < 1.0) o.gamma().set(1.0);
            if (fb.b("night_vision").value && p != null && --nvTimer <= 0) {
                nvTimer = 100;
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false, false));
            }
        } else if (origGamma != null) {
            o.gamma().set(origGamma); origGamma = null;
            if (p != null) p.removeEffect(MobEffects.NIGHT_VISION);
        }

        // Time & Weather: czysta pogoda po stronie klienta
        Module tw = Modules.WEATHER;
        if (tw.on() && mc.level != null && tw.b("clear").value) {
            mc.level.setRainLevel(0f);
            mc.level.setThunderLevel(0f);
        }

        // Auto Sprint
        Module as = Modules.AUTO_SPRINT;
        if (as.on() && p != null && mc.screen == null && o.keyUp.isDown() && !p.isShiftKeyDown() && !p.isUsingItem()
                && !p.horizontalCollision && p.getFoodData().getFoodLevel() > 6 && !p.isSprinting()) {
            p.setSprinting(true);
        }
    }

    private static void restoreCamera(Options o) {
        if (origBob != null) { o.bobView().set(origBob); origBob = null; }
        if (origTilt != null) { o.damageTiltStrength().set(origTilt); origTilt = null; }
        if (origFovFx != null) { o.fovEffectScale().set(origFovFx); origFovFx = null; }
    }

    /** Przy zamykaniu gry: wszystkie opcje wracają do wartości użytkownika. */
    public static void restoreAll(Minecraft mc) {
        Options o = mc.options;
        restoreCamera(o);
        if (origFov != null) { o.fov().set(origFov); origFov = null; }
        if (origGamma != null) { o.gamma().set(origGamma); origGamma = null; }
    }
}
