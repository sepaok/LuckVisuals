package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import pl.sepaok.luckvisuals.module.CombatState;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Efekty cząsteczkowe i dźwiękowe (pełna własna implementacja na zwykłych cząsteczkach). */
public final class Effects {
    private Effects() {}

    private static final DustParticleOptions GREEN = new DustParticleOptions(0x39E07A, 1.0f);
    private static final Random RNG = new Random();

    private static final class Ring {
        final double x, y, z; int age; final double maxR;
        Ring(double x, double y, double z, double maxR) { this.x = x; this.y = y; this.z = z; this.maxR = maxR; }
    }
    private static final List<Ring> rings = new ArrayList<>();
    private static boolean wasOnGround = true;

    public static void onHit(Minecraft mc, LivingEntity e) {
        CombatState.registerHit(e);
        if (mc.level == null) return;

        if (Modules.HIT_PARTICLES.on()) {
            int n = Modules.HIT_PARTICLES.n("count").i();
            for (int i = 0; i < n; i++) {
                double dx = (RNG.nextDouble() - 0.5) * 0.4;
                double dy = (RNG.nextDouble() - 0.2) * 0.4;
                double dz = (RNG.nextDouble() - 0.5) * 0.4;
                mc.level.addParticle(i % 3 == 0 ? ParticleTypes.HAPPY_VILLAGER : GREEN,
                        e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(), dx, dy, dz);
            }
        }
        if (Modules.HIT_SOUND.on()) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP,
                    Modules.HIT_SOUND.n("pitch").f(), Modules.HIT_SOUND.n("volume").f()));
        }
        Island.push(CombatState.combo() + "x  " + e.getName().getString(), 1200);
    }

    public static void onKill(Minecraft mc, LivingEntity e) {
        if (mc.level == null) return;
        if (Modules.KILL_EFFECT.on()) {
            int n = Modules.KILL_EFFECT.n("count").i();
            for (int i = 0; i < n; i++) {
                double a = RNG.nextDouble() * Math.PI * 2;
                double sp = 0.05 + RNG.nextDouble() * 0.15;
                mc.level.addParticle(i % 4 == 0 ? ParticleTypes.TOTEM_OF_UNDYING : GREEN,
                        e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(),
                        Math.cos(a) * sp, 0.1 + RNG.nextDouble() * 0.2, Math.sin(a) * sp);
            }
            if (Modules.HIT_SOUND.on()) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.2f, 0.5f));
            }
        }
        Island.push("Eliminated " + e.getName().getString(), 2000);
    }

    public static void tick(Minecraft mc) {
        Player p = mc.player;
        if (p == null || mc.level == null) { rings.clear(); return; }

        // Jump Circles: start pierścienia w momencie odbicia od ziemi
        boolean onGround = p.onGround();
        if (Modules.JUMP_CIRCLES.on() && wasOnGround && !onGround && p.getDeltaMovement().y > 0.1) {
            rings.add(new Ring(p.getX(), p.getY(), p.getZ(), Modules.JUMP_CIRCLES.n("radius").value));
        }
        wasOnGround = onGround;

        Iterator<Ring> it = rings.iterator();
        while (it.hasNext()) {
            Ring r = it.next();
            r.age++;
            double radius = 0.3 + (r.maxR - 0.3) * (r.age / 10.0);
            int pts = 28;
            for (int i = 0; i < pts; i++) {
                double a = i * Math.PI * 2 / pts;
                mc.level.addParticle(GREEN, r.x + Math.cos(a) * radius, r.y + 0.05, r.z + Math.sin(a) * radius, 0, 0, 0);
            }
            if (r.age >= 10) it.remove();
        }

        // Target Ring: obracający się pierścień wokół bitego celu
        LivingEntity t = CombatState.target();
        if (Modules.TARGET_ESP.on() && t != null && !t.isRemoved()) {
            double rad = Modules.TARGET_ESP.n("radius").value;
            double base = (System.currentTimeMillis() % 2000) / 2000.0 * Math.PI * 2;
            double y = t.getY() + (Math.sin(base) * 0.5 + 0.5) * t.getBbHeight();
            for (int i = 0; i < 3; i++) {
                double a = base + i * Math.PI * 2 / 3;
                mc.level.addParticle(GREEN, t.getX() + Math.cos(a) * rad, y, t.getZ() + Math.sin(a) * rad, 0, 0, 0);
            }
        }

        LivingEntity killed = CombatState.pollKill();
        if (killed != null) onKill(mc, killed);
    }
}
