package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import pl.sepaok.luckvisuals.module.CombatState;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Efekty cząsteczkowe, dźwięki i liczby obrażeń (własna implementacja na zwykłych cząsteczkach). */
public final class Effects {
    private Effects() {}

    private static final Random RNG = new Random();

    // ───────── pływające liczby obrażeń (rysowane w HUD) ─────────
    public static final class FloatText {
        public final String text; public final long start; public final float ox; public final int color;
        FloatText(String t, float ox, int color) { this.text = t; this.start = System.currentTimeMillis(); this.ox = ox; this.color = color; }
    }
    public static final List<FloatText> floats = new ArrayList<>();

    private static LivingEntity pendingTarget;
    private static float pendingHp;
    private static long pendingAt;
    private static boolean pendingCrit;

    // ───────── pierścienie (Jump Circles, Shockwave) ─────────
    private static final class Ring {
        final double x, y, z, maxR; final int duration, points, type, rgb; int age;
        Ring(double x, double y, double z, double maxR, int duration, int points, int type, int rgb) {
            this.x = x; this.y = y; this.z = z; this.maxR = maxR; this.duration = duration; this.points = points; this.type = type; this.rgb = rgb;
        }
    }
    private static final List<Ring> rings = new ArrayList<>();
    private static boolean wasOnGround = true;
    private static int lastTotems = -1;
    private static int ambientAcc = 0;

    /** typ: 0 Dust, 1 Happy, 2 Crit, 3 Enchant, 4 Flame, 5 Spark, 6 Glow, 7 End rod */
    public static ParticleOptions particle(int type, int rgb, float scale) {
        switch (type) {
            case 1: return ParticleTypes.HAPPY_VILLAGER;
            case 2: return ParticleTypes.CRIT;
            case 3: return ParticleTypes.ENCHANT;
            case 4: return ParticleTypes.FLAME;
            case 5: return ParticleTypes.ELECTRIC_SPARK;
            case 6: return ParticleTypes.GLOW;
            case 7: return ParticleTypes.END_ROD;
            default: return new DustParticleOptions(rgb & 0xFFFFFF, Math.max(0.4f, Math.min(4f, scale)));
        }
    }

    private static void add(Minecraft mc, ParticleOptions o, double x, double y, double z, double vx, double vy, double vz) {
        if (mc.level != null) mc.level.addParticle(o, x, y, z, vx, vy, vz);
    }

    // ───────── zdarzenia ─────────
    public static void onHit(Minecraft mc, LivingEntity e, boolean crit) {
        CombatState.registerHit(e);
        if (mc.level == null) return;
        double cx = e.getX(), cy = e.getY() + e.getBbHeight() * 0.6, cz = e.getZ();

        Module hp = Modules.HIT_PARTICLES;
        if (hp.on()) {
            int n = hp.n("count").i(); double sp = hp.n("speed").value, spread = hp.n("spread").value;
            int rgb = Palette.rgb(hp.m("color"));
            ParticleOptions po = particle(hp.m("type").index, rgb, hp.n("scale").f());
            for (int i = 0; i < n; i++) {
                if (hp.m("color").index == 8) po = particle(hp.m("type").index, Palette.rgb(8, RNG.nextDouble()), hp.n("scale").f());
                double dx = (RNG.nextDouble() - 0.5) * spread * sp * 2;
                double dy = (RNG.nextDouble() - 0.2) * spread * sp * 2;
                double dz = (RNG.nextDouble() - 0.5) * spread * sp * 2;
                add(mc, po, cx, cy, cz, dx, dy, dz);
            }
        }
        if (Modules.HIT_BUBBLES.on()) {
            int n = Modules.HIT_BUBBLES.n("count").i(); double sp = Modules.HIT_BUBBLES.n("speed").value;
            for (int i = 0; i < n; i++) {
                add(mc, ParticleTypes.END_ROD, cx + (RNG.nextDouble() - 0.5) * 0.6, cy + (RNG.nextDouble() - 0.5) * 0.6,
                        cz + (RNG.nextDouble() - 0.5) * 0.6, 0, sp * (0.5 + RNG.nextDouble()), 0);
            }
        }
        Module hs = Modules.HIT_SOUND;
        if (hs.on()) {
            int idx = hs.m("sound").index;
            float pitch = hs.n("pitch").f();
            if (crit && hs.b("crit").value) { idx = 2; pitch = Math.min(2f, pitch + 0.4f); }
            Sfx.play(Sfx.hitSound(idx), hs.n("volume").f(), pitch);
        }
        if (Modules.ISLAND.b("hits").value) Island.push(CombatState.combo() + "x  " + e.getName().getString(), 1200);

        pendingTarget = e; pendingHp = e.getHealth(); pendingAt = System.currentTimeMillis(); pendingCrit = crit;
    }

    private static void spawnDamageNumber(float dmg, boolean crit) {
        Module m = Modules.DAMAGE_NUMBERS;
        String t = m.b("decimals").value ? String.format("%.1f", dmg) : String.valueOf(Math.round(dmg));
        float ox = (float) ((RNG.nextDouble() - 0.5) * 2 * m.n("spread").value);
        int rgb = Palette.rgb(crit ? m.m("crit_color") : m.m("color"));
        floats.add(new FloatText(crit ? t + "!" : t, ox, 0xFF000000 | rgb));
    }

    private static void burst(Minecraft mc, LivingEntity e, int style, int n, double speed, int colorIdx) {
        double cx = e.getX(), cy = e.getY() + e.getBbHeight() * 0.5, cz = e.getZ();
        for (int i = 0; i < n; i++) {
            int rgb = Palette.rgb(colorIdx, colorIdx == 8 ? RNG.nextDouble() : Palette.phase());
            ParticleOptions dust = particle(0, rgb, 1.0f);
            double a = RNG.nextDouble() * Math.PI * 2;
            switch (style) {
                case 1: { // Spiral
                    double h = i / (double) n * e.getBbHeight() * 1.4;
                    double ang = i * 0.55;
                    add(mc, dust, cx + Math.cos(ang) * 0.5, e.getY() + h, cz + Math.sin(ang) * 0.5, Math.cos(ang) * 0.03 * speed, 0.05 * speed, Math.sin(ang) * 0.03 * speed);
                    break;
                }
                case 2: // Totem
                    add(mc, ParticleTypes.TOTEM_OF_UNDYING, cx, cy, cz, Math.cos(a) * 0.3 * speed, (RNG.nextDouble() - 0.1) * 0.5 * speed, Math.sin(a) * 0.3 * speed);
                    break;
                case 3: // Souls
                    add(mc, ParticleTypes.SOUL, cx + (RNG.nextDouble() - 0.5) * 0.6, cy, cz + (RNG.nextDouble() - 0.5) * 0.6, 0, 0.06 * speed, 0);
                    break;
                case 4: // Shockwave
                    if (i == 0) rings.add(new Ring(e.getX(), e.getY() + 0.1, e.getZ(), 3.0 * speed, 14, 40, 0, Palette.rgb(colorIdx, Palette.phase())));
                    break;
                default: { // Burst
                    double sp = 0.05 + RNG.nextDouble() * 0.2 * speed;
                    add(mc, dust, cx, cy, cz, Math.cos(a) * sp, 0.1 + RNG.nextDouble() * 0.2, Math.sin(a) * sp);
                }
            }
        }
    }

    // ───────── wybuchy (opóźnione) ─────────
    private static final class Boom {
        final double x, y, z; final long at; boolean done;
        Boom(double x, double y, double z, long at) { this.x = x; this.y = y; this.z = z; this.at = at; }
    }
    private static final List<Boom> booms = new ArrayList<>();

    private static void explode(Minecraft mc, double x, double y, double z) {
        Module m = Modules.EXPLOSION;
        if (mc.level == null) return;
        double size = m.n("size").value;
        mc.level.addParticle(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 0, 0, 0);
        int n = (int) (16 * size);
        for (int i = 0; i < n; i++) {
            double a = RNG.nextDouble() * Math.PI * 2, up = (RNG.nextDouble() - 0.2) * 0.6;
            double sp = (0.15 + RNG.nextDouble() * 0.45) * size;
            mc.level.addParticle(ParticleTypes.EXPLOSION, x, y, z, Math.cos(a) * sp, up * sp, Math.sin(a) * sp);
            if (m.b("fire").value) {
                mc.level.addParticle(ParticleTypes.FLAME, x, y, z, Math.cos(a) * sp * 0.9, Math.abs(up) * sp + 0.05, Math.sin(a) * sp * 0.9);
                mc.level.addParticle(ParticleTypes.LARGE_SMOKE, x, y + 0.3, z, Math.cos(a) * sp * 0.4, 0.08 + RNG.nextDouble() * 0.1, Math.sin(a) * sp * 0.4);
            }
        }
        if (m.b("sound").value) Sfx.play(SoundEvents.GENERIC_EXPLODE, m.n("volume").f(), 0.9f);
    }

    private static void lightning(Minecraft mc, double x, double y, double z) {
        if (mc.level == null) return;
        double px = x, pz = z;
        for (double yy = y + 14; yy >= y; yy -= 0.35) {
            px += (RNG.nextDouble() - 0.5) * 0.35; pz += (RNG.nextDouble() - 0.5) * 0.35;
            mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, px, yy, pz, 0, 0, 0);
            if (RNG.nextInt(3) == 0) mc.level.addParticle(ParticleTypes.END_ROD, px, yy, pz, 0, 0, 0);
        }
        Sfx.play(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.0f);
    }

    public static void onKill(Minecraft mc, LivingEntity e) {
        Module k = Modules.KILL_EFFECT;
        if (mc.level == null) return;
        boolean shark = Modules.SHARK.on();
        if (shark) Shark.start(mc, e);
        Module ex = Modules.EXPLOSION;
        if (ex.on()) {
            long delay = (shark && ex.b("after_shark").value) ? Shark.biteDelayMs() + 60 : 0;
            booms.add(new Boom(e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), System.currentTimeMillis() + delay));
            if (ex.b("lightning").value) lightning(mc, e.getX(), e.getY(), e.getZ());
        }
        if (k.on()) {
            burst(mc, e, k.m("style").index, k.n("count").i(), k.n("speed").value, k.m("color").index);
            if (k.b("sound").value) Sfx.play(SoundEvents.PLAYER_LEVELUP, k.n("volume").f(), 0.6f);
        }
        if (Modules.ISLAND.b("kills").value) Island.push("Eliminated  " + e.getName().getString(), 2200);
    }

    private static void onTotemPop(Minecraft mc, Player p) {
        Module t = Modules.TOTEM_POP;
        if (!t.on()) return;
        int style = t.m("style").index == 0 ? 0 : (t.m("style").index == 1 ? 2 : 1);
        burst(mc, p, style, t.n("count").i(), 1.0, t.m("color").index);
        if (t.b("sound").value) Sfx.play(SoundEvents.TOTEM_USE, 0.6f, 1.2f);
        if (t.b("island").value) Island.push("Totem popped", 1800);
    }

    // ───────── tick ─────────
    public static void tick(Minecraft mc) {
        Player p = mc.player;
        if (p == null || mc.level == null) { rings.clear(); floats.clear(); booms.clear(); lastTotems = -1; return; }
        long now = System.currentTimeMillis();
        double phase = Palette.phase();

        for (Boom b : booms) if (!b.done && now >= b.at) { b.done = true; explode(mc, b.x, b.y, b.z); }
        booms.removeIf(b -> b.done);

        // liczba obrażeń: sprawdzamy zdrowie celu chwilę po trafieniu
        if (pendingTarget != null && now - pendingAt >= 120) {
            float diff = pendingHp - pendingTarget.getHealth();
            if (Modules.DAMAGE_NUMBERS.on() && diff > 0.05f) spawnDamageNumber(diff, pendingCrit);
            pendingTarget = null;
        }
        floats.removeIf(f -> now - f.start > Modules.DAMAGE_NUMBERS.n("duration").value);

        // własny totem
        int totems = (p.getMainHandItem().is(Items.TOTEM_OF_UNDYING) ? p.getMainHandItem().getCount() : 0)
                + (p.getOffhandItem().is(Items.TOTEM_OF_UNDYING) ? p.getOffhandItem().getCount() : 0);
        if (lastTotems >= 0 && totems < lastTotems && p.isAlive() && p.getHealth() > 0) onTotemPop(mc, p);
        lastTotems = totems;

        // skok: Jump Circles + Jump Particles
        boolean onGround = p.onGround();
        if (wasOnGround && !onGround && p.getDeltaMovement().y > 0.1) {
            Module jc = Modules.JUMP_CIRCLES;
            if (jc.on()) {
                int layers = jc.n("layers").i();
                for (int l = 0; l < layers; l++) {
                    rings.add(new Ring(p.getX(), p.getY() + 0.05 + l * 0.12, p.getZ(), jc.n("radius").value * (1 - l * 0.25),
                            jc.n("duration").i() + l * 2, jc.n("points").i(), 0, Palette.rgb(jc.m("color").index, phase)));
                }
            }
            Module jp = Modules.JUMP_PARTICLES;
            if (jp.on()) {
                ParticleOptions po = particle(jp.m("type").index, Palette.rgb(jp.m("color")), 1.0f);
                double sp = jp.n("spread").value;
                for (int i = 0; i < jp.n("count").i(); i++) {
                    double a = RNG.nextDouble() * Math.PI * 2;
                    add(mc, po, p.getX(), p.getY() + 0.1, p.getZ(), Math.cos(a) * sp * 0.4, 0.05 + RNG.nextDouble() * 0.1, Math.sin(a) * sp * 0.4);
                }
            }
        }
        wasOnGround = onGround;

        Iterator<Ring> it = rings.iterator();
        while (it.hasNext()) {
            Ring r = it.next();
            r.age++;
            double radius = 0.3 + (r.maxR - 0.3) * (r.age / (double) r.duration);
            ParticleOptions po = particle(r.type, r.rgb, 1.0f);
            for (int i = 0; i < r.points; i++) {
                double a = i * Math.PI * 2 / r.points;
                add(mc, po, r.x + Math.cos(a) * radius, r.y, r.z + Math.sin(a) * radius, 0, 0, 0);
            }
            if (r.age >= r.duration) it.remove();
        }

        // Target ESP
        LivingEntity t = CombatState.target();
        Module te = Modules.TARGET_ESP;
        if (te.on() && t != null && !t.isRemoved()) {
            double rad = te.n("radius").value, sp = te.n("speed").value;
            double base = (now % 2000) / 2000.0 * Math.PI * 2 * sp;
            int pts = te.n("points").i();
            int mode = te.m("mode").index;
            for (int i = 0; i < pts; i++) {
                double a = base + i * Math.PI * 2 / pts;
                int rgb = Palette.rgb(te.m("color").index, phase + i * 0.05);
                ParticleOptions po = particle(0, rgb, 0.9f);
                double x = t.getX() + Math.cos(a) * rad, z = t.getZ() + Math.sin(a) * rad, y;
                switch (mode) {
                    case 1: y = t.getY() + ((a / (Math.PI * 2)) % 1.0 + 1.0) % 1.0 * t.getBbHeight(); break;
                    case 2: y = t.getY() + t.getBbHeight() * 0.5 + Math.sin(a * 2) * t.getBbHeight() * 0.35; break;
                    case 3: y = t.getY() + t.getBbHeight() + 0.2; break;
                    default: y = t.getY() + (Math.sin(base) * 0.5 + 0.5) * t.getBbHeight();
                }
                add(mc, po, x, y, z, 0, 0, 0);
            }
        }

        // Halo / China Hat (własna głowa)
        Module halo = Modules.HALO;
        if (halo.on()) {
            int pts = halo.n("points").i();
            double base = (now % 4000) / 4000.0 * Math.PI * 2 * halo.n("speed").value;
            ParticleOptions po = particle(0, Palette.rgb(halo.m("color").index, phase), 0.8f);
            for (int i = 0; i < pts; i++) {
                double a = base + i * Math.PI * 2 / pts;
                add(mc, po, p.getX() + Math.cos(a) * halo.n("radius").value, p.getY() + p.getBbHeight() + halo.n("offset").value,
                        p.getZ() + Math.sin(a) * halo.n("radius").value, 0, 0, 0);
            }
        }
        Module hat = Modules.CHINA_HAT;
        if (hat.on()) {
            int layers = hat.n("layers").i();
            ParticleOptions po = particle(0, Palette.rgb(hat.m("color").index, phase), 0.8f);
            for (int l = 0; l < layers; l++) {
                double f = (l + 1) / (double) layers;
                double rad = hat.n("radius").value * f;
                double y = p.getY() + p.getBbHeight() + hat.n("height").value * (1 - f) + 0.05;
                int pts = 6 + l * 4;
                for (int i = 0; i < pts; i++) {
                    double a = i * Math.PI * 2 / pts;
                    add(mc, po, p.getX() + Math.cos(a) * rad, y, p.getZ() + Math.sin(a) * rad, 0, 0, 0);
                }
            }
        }

        // Trails
        Module tr = Modules.TRAILS;
        if (tr.on() && p.getDeltaMovement().horizontalDistanceSqr() > 0.0025) {
            ParticleOptions po = particle(tr.m("type").index, Palette.rgb(tr.m("color")), 1.0f);
            for (int i = 0; i < tr.n("density").i(); i++) {
                add(mc, po, p.getX() + (RNG.nextDouble() - 0.5) * 0.4, p.getY() + 0.1 + RNG.nextDouble() * 0.2,
                        p.getZ() + (RNG.nextDouble() - 0.5) * 0.4, 0, 0.01, 0);
            }
        }

        // Ambient
        Module am = Modules.AMBIENT;
        if (am.on()) {
            ambientAcc += am.n("rate").i();
            int per = ambientAcc / 20; ambientAcc %= 20;
            int[] map = {0, 6, 7, 5};
            ParticleOptions po = particle(map[am.m("type").index], Palette.rgb(am.m("color")), 0.9f);
            double r = am.n("range").value;
            for (int i = 0; i < per; i++) {
                add(mc, po, p.getX() + (RNG.nextDouble() - 0.5) * 2 * r, p.getY() + RNG.nextDouble() * r * 0.6,
                        p.getZ() + (RNG.nextDouble() - 0.5) * 2 * r, 0, 0.01, 0);
            }
        }

        LivingEntity killed = CombatState.pollKill();
        if (killed != null) onKill(mc, killed);
    }
}
