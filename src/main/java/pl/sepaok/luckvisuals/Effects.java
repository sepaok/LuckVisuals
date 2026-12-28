package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import pl.sepaok.luckvisuals.fx.Fx3D;
import pl.sepaok.luckvisuals.fx.Particles;
import pl.sepaok.luckvisuals.fx.Sprites;
import pl.sepaok.luckvisuals.module.CombatState;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Efekty cząsteczkowe, dźwięki i liczby obrażeń (własne cząsteczki i tekstury). */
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

    // ───────── pierścienie i błyskawice (rysowane co klatkę) ─────────
    private static final class Ring {
        final double x, y, z, maxR; final long start, duration; final int points, rgb;
        Ring(double x, double y, double z, double maxR, int ticks, int points, int rgb) {
            this.x = x; this.y = y; this.z = z; this.maxR = maxR; this.duration = ticks * 50L; this.points = points; this.rgb = rgb;
            this.start = System.currentTimeMillis();
        }
    }
    private static final List<Ring> rings = new ArrayList<>();
    private static final class Bolt { double[] xyz; long start; }
    private static final List<Bolt> bolts = new ArrayList<>();
    private static boolean wasOnGround = true;
    private static int lastTotems = -1;
    private static int ambientAcc = 0;

    /** Kształty z menu: 0 Mix, 1 Orb, 2 Star, 3 Heart, 4 Diamond, 5 Clover, 6 Flake. */
    private static final int[] TYPES = {Sprites.ORB, Sprites.STAR, Sprites.HEART, Sprites.DIAMOND, Sprites.CLOVER, Sprites.FLAKE};
    private static final int[] MIX = {Sprites.STAR, Sprites.HEART, Sprites.ORB, Sprites.STAR};

    private static int sprite(int type) {
        return type == 0 ? MIX[RNG.nextInt(MIX.length)] : TYPES[Math.floorMod(type - 1, TYPES.length)];
    }

    private static double rnd() { return RNG.nextDouble() - 0.5; }

    // ───────── zdarzenia ─────────
    public static void onHit(Minecraft mc, LivingEntity e, boolean crit) {
        Module hw = Modules.HIT_WAVE;
        if (hw.on()) {
            double r = hw.n("radius").value * (crit && hw.b("on_crit").value ? 1.4 : 1.0);
            pl.sepaok.luckvisuals.fx.Wave.spawn(e.getX(), e.getY() + e.getBbHeight() * 0.55, e.getZ(), r, (long) hw.n("duration").value,
                    Palette.rgb(hw.m("color").index, Palette.phase()), hw.b("bubble").value);
        }
        CombatState.registerHit(e);
        if (mc.level == null) return;
        double cx = e.getX(), cy = e.getY() + e.getBbHeight() * 0.6, cz = e.getZ();

        Module hp = Modules.HIT_PARTICLES;
        if (hp.on()) {
            int n = hp.n("count").i(), ci = hp.m("color").index;
            double sp = hp.n("speed").value * 16, spread = hp.n("spread").value, size = 0.13 * hp.n("scale").value;
            for (int i = 0; i < n; i++) {
                int rgb = ci == 8 ? Palette.rgb(8, RNG.nextDouble()) : Palette.rgb(hp.m("color"));
                Particles.spawn(sprite(hp.m("shape").index), rgb, cx, cy, cz,
                        rnd() * spread * sp * 2, (RNG.nextDouble() - 0.25) * spread * sp * 2, rnd() * spread * sp * 2,
                        size, 0.7, 4.0, 3.0);
            }
        }
        if (Modules.HIT_BUBBLES.on()) {
            int n = Modules.HIT_BUBBLES.n("count").i(); double sp = Modules.HIT_BUBBLES.n("speed").value * 14;
            for (int i = 0; i < n; i++) {
                Particles.spawn(Sprites.RING, Theme.accentRgb(), cx + rnd() * 0.7, cy + rnd() * 0.7, cz + rnd() * 0.7,
                        rnd() * 0.2, sp * (0.5 + RNG.nextDouble()), rnd() * 0.2, 0.14, 1.1, -0.2, 0.6);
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
        if (style == 4) { // Shockwave
            for (int l = 0; l < 3; l++)
                rings.add(new Ring(cx, e.getY() + 0.1 + l * 0.15, cz, (3.0 - l * 0.7) * speed, 14 + l * 3, 56, Palette.rgb(colorIdx, Palette.phase())));
            return;
        }
        for (int i = 0; i < n; i++) {
            int rgb = Palette.rgb(colorIdx, colorIdx == 8 ? RNG.nextDouble() : Palette.phase());
            double a = RNG.nextDouble() * Math.PI * 2;
            switch (style) {
                case 1: { // Spiral
                    double h = i / (double) n * e.getBbHeight() * 1.4, ang = i * 0.55;
                    Particles.spawn(Sprites.ORB, rgb, cx + Math.cos(ang) * 0.5, e.getY() + h, cz + Math.sin(ang) * 0.5,
                            Math.cos(ang) * 0.5 * speed, 0.9 * speed, Math.sin(ang) * 0.5 * speed, 0.16, 1.2, 0, 0.8);
                    break;
                }
                case 2: // Fountain
                    Particles.spawn(i % 2 == 0 ? Sprites.HEART : Sprites.STAR, rgb, cx, cy, cz,
                            Math.cos(a) * 2.5 * speed * RNG.nextDouble(), (2 + RNG.nextDouble() * 4) * speed, Math.sin(a) * 2.5 * speed * RNG.nextDouble(),
                            0.18, 1.6, 9.0, 0.7);
                    break;
                case 3: // Souls
                    Particles.spawn(i % 3 == 0 ? Sprites.ORB : Sprites.PUFF, rgb, cx + rnd() * 0.7, cy + rnd() * 0.8, cz + rnd() * 0.7,
                            rnd() * 0.2, (0.5 + RNG.nextDouble()) * speed, rnd() * 0.2, 0.3, 1.5, -0.3, 0.5);
                    break;
                default: { // Burst
                    double sp = (1.0 + RNG.nextDouble() * 4) * speed;
                    Particles.spawn(MIX[i % MIX.length], rgb, cx, cy, cz,
                            Math.cos(a) * sp, 2.0 + RNG.nextDouble() * 3, Math.sin(a) * sp, 0.17, 1.0, 8.0, 2.0);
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
        Particles.spawn(Sprites.ORB, 0xFFF4D6, x, y, z, 0, 0, 0, 2.6 * size, 0.25, 0, 0);          // błysk
        rings.add(new Ring(x, y, z, 2.6 * size, 8, 56, Theme.accentRgb()));                        // fala
        int n = (int) (22 * size);
        for (int i = 0; i < n; i++) {
            double a = RNG.nextDouble() * Math.PI * 2, up = (RNG.nextDouble() - 0.2);
            double sp = (2.0 + RNG.nextDouble() * 6) * size;
            Particles.spawn(i % 2 == 0 ? Sprites.SHARD : Sprites.STAR, i % 3 == 0 ? 0xFFFFFF : Theme.accentRgb(),
                    x, y, z, Math.cos(a) * sp, up * sp, Math.sin(a) * sp, 0.2, 0.9, 9.0, 2.0);
            if (m.b("fire").value) {
                Particles.spawn(Sprites.ORB, i % 2 == 0 ? 0xFF8A2A : 0xFFD24A, x, y, z,
                        Math.cos(a) * sp * 0.5, Math.abs(up) * sp * 0.7 + 0.5, Math.sin(a) * sp * 0.5, 0.3, 0.6, 2.0, 3.0);
                Particles.spawn(Sprites.PUFF, 0x3A4A40, x + rnd(), y + 0.3, z + rnd(),
                        Math.cos(a) * sp * 0.15, 0.8 + RNG.nextDouble(), Math.sin(a) * sp * 0.15, 0.6, 1.4, -0.4, 1.5);
            }
        }
        if (m.b("sound").value) Sfx.play(SoundEvents.GENERIC_EXPLODE, m.n("volume").f(), 0.9f);
    }

    private static void lightning(Minecraft mc, double x, double y, double z) {
        if (mc.level == null) return;
        int segs = 14;
        Bolt b = new Bolt();
        b.xyz = new double[(segs + 1) * 3];
        double px = x, pz = z;
        for (int i = segs; i >= 0; i--) { // od celu w górę, żeby koniec trafiał dokładnie w cel
            b.xyz[i * 3] = px; b.xyz[i * 3 + 1] = y + (segs - i); b.xyz[i * 3 + 2] = pz;
            px += rnd() * 0.8; pz += rnd() * 0.8;
        }
        b.start = System.currentTimeMillis();
        bolts.add(b);
        Sfx.play(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.0f);
    }

    public static void onKill(Minecraft mc, LivingEntity e) {
        Module k = Modules.KILL_EFFECT;
        if (mc.level == null) return;
        boolean show = Modules.KILL_ANIM.on();
        if (show) pl.sepaok.luckvisuals.fx.KillShow.start(e);
        boolean others = !show || !Modules.KILL_ANIM.b("only").value;
        boolean shark = others && Modules.SHARK.on();
        if (shark) Shark.start(mc, e);
        if (others && Modules.SPIRIT.on()) pl.sepaok.luckvisuals.fx.Spirit.start(e);
        Module ex = Modules.EXPLOSION;
        if (others && ex.on()) {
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
        if (p == null || mc.level == null) { rings.clear(); bolts.clear(); Particles.clear(); floats.clear(); booms.clear(); pl.sepaok.luckvisuals.fx.Seal.clear(); pl.sepaok.luckvisuals.fx.Spirit.clear(); pl.sepaok.luckvisuals.fx.Wave.clear(); pl.sepaok.luckvisuals.fx.KillShow.clear(); pl.sepaok.luckvisuals.fx.BlockPulse.clear(); pl.sepaok.luckvisuals.fx.Companion.reset(); lastTotems = -1; return; }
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
            Module jb = Modules.JUMP_BLOCKS;
            if (jb.on()) pl.sepaok.luckvisuals.fx.BlockPulse.spawn(p.getX(), p.getY(), p.getZ(), Palette.rgb(jb.m("color").index, phase), jb.n("radius").value, jb.n("time").value);
            Module jc = Modules.JUMP_CIRCLES;
            if (jc.on()) {
                int layers = jc.n("layers").i();
                for (int l = 0; l < layers; l++) {
                    rings.add(new Ring(p.getX(), p.getY() + 0.05 + l * 0.12, p.getZ(), jc.n("radius").value * (1 - l * 0.25),
                            jc.n("duration").i() + l * 2, jc.n("points").i(), Palette.rgb(jc.m("color").index, phase)));
                }
            }
            if (Modules.JUMP_SEAL.on()) pl.sepaok.luckvisuals.fx.Seal.spawn(p.getX(), p.getY(), p.getZ());
            Module jp = Modules.JUMP_PARTICLES;
            if (jp.on()) {
                double sp = jp.n("spread").value * 8;
                for (int i = 0; i < jp.n("count").i(); i++) {
                    double a = RNG.nextDouble() * Math.PI * 2;
                    Particles.spawn(sprite(jp.m("shape").index), Palette.rgb(jp.m("color")), p.getX(), p.getY() + 0.15, p.getZ(),
                            Math.cos(a) * sp, 0.6 + RNG.nextDouble() * 1.4, Math.sin(a) * sp, 0.14, 0.8, 3.0, 3.0);
                }
            }
        }
        wasOnGround = onGround;

        // Trails
        Module tr = Modules.TRAILS;
        if (tr.on() && p.getDeltaMovement().horizontalDistanceSqr() > 0.0025) {
            for (int i = 0; i < tr.n("density").i(); i++) {
                Particles.spawn(sprite(tr.m("shape").index), Palette.rgb(tr.m("color")),
                        p.getX() + rnd() * 0.4, p.getY() + 0.15 + RNG.nextDouble() * 0.25, p.getZ() + rnd() * 0.4,
                        0, 0.2, 0, 0.12, 0.9, 0, 0);
            }
        }

        // Ambient
        Module am = Modules.AMBIENT;
        if (am.on()) {
            ambientAcc += am.n("rate").i();
            int per = ambientAcc / 20; ambientAcc %= 20;
            int[] map = {Sprites.ORB, Sprites.FLAKE, Sprites.STAR, Sprites.CLOVER};
            double r = am.n("range").value;
            for (int i = 0; i < per; i++) {
                Particles.spawn(map[am.m("type").index], Palette.rgb(am.m("color")),
                        p.getX() + rnd() * 2 * r, p.getY() + RNG.nextDouble() * r * 0.6, p.getZ() + rnd() * 2 * r,
                        rnd() * 0.3, 0.15, rnd() * 0.3, 0.16, 3.0, 0, 0);
            }
        }

        LivingEntity killed = CombatState.pollKill();
        if (killed != null) onKill(mc, killed);
    }

    // ───────── rysowanie w świecie (wywoływane z World3D) ─────────
    public static void renderWorld(Minecraft mc, float partial) {
        long now = System.currentTimeMillis();

        rings.removeIf(r -> now - r.start >= r.duration);
        for (Ring r : rings) {
            double t = (now - r.start) / (double) r.duration;
            double radius = 0.3 + (r.maxR - 0.3) * (1 - (1 - t) * (1 - t));
            int alpha = (int) (255 * (1 - t));
            int n = Math.max(40, r.points);
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI * 2 / n, b = (i + 1) * Math.PI * 2 / n;
                double x1 = r.x + Math.cos(a) * radius, z1 = r.z + Math.sin(a) * radius, x2 = r.x + Math.cos(b) * radius, z2 = r.z + Math.sin(b) * radius;
                Fx3D.ribbon(x1, r.y, z1, x2, r.y, z2, 0.3, r.rgb, alpha * 2 / 5);
                Fx3D.ribbon(x1, r.y, z1, x2, r.y, z2, 0.07, Fx3D.blend(r.rgb, 0xFFFFFF, 0.5), alpha);
            }
        }

        bolts.removeIf(b -> now - b.start >= 350);
        for (Bolt b : bolts) {
            int alpha = (int) (255 * (1 - (now - b.start) / 350.0));
            double[] p = b.xyz;
            for (int i = 0; i + 5 < p.length; i += 3) {
                Fx3D.ribbon(p[i], p[i + 1], p[i + 2], p[i + 3], p[i + 4], p[i + 5], 0.5, Theme.accentRgb(), alpha / 2);
                Fx3D.ribbon(p[i], p[i + 1], p[i + 2], p[i + 3], p[i + 4], p[i + 5], 0.1, 0xF4FFF8, alpha);
            }
        }

        // Target ESP: orbitujące punkty z ogonem
        LivingEntity t = CombatState.target();
        Module te = Modules.TARGET_ESP;
        if (te.on() && t != null && !t.isRemoved()) {
            double rad = te.n("radius").value, sp = te.n("speed").value;
            double base = (now % 200000) / 2000.0 * Math.PI * 2 * sp;
            int pts = te.n("points").i(), mode = te.m("mode").index;
            double tx = net.minecraft.util.Mth.lerp(partial, t.xo, t.getX()), ty = net.minecraft.util.Mth.lerp(partial, t.yo, t.getY()),
                    tz = net.minecraft.util.Mth.lerp(partial, t.zo, t.getZ()), h = t.getBbHeight();
            double phase = Palette.phase();
            for (int i = 0; i < pts; i++) {
                int rgb = Palette.rgb(te.m("color").index, phase + i * 0.05);
                for (int k = 0; k < 10; k++) { // ogon
                    double a = base + i * Math.PI * 2 / pts - k * 0.11, y;
                    switch (mode) {
                        case 1: y = ty + (((a / (Math.PI * 4)) % 1.0 + 1.0) % 1.0) * h; break;
                        case 2: y = ty + h * 0.5 + Math.sin(a * 2) * h * 0.35; break;
                        case 3: y = ty + h + 0.2; break;
                        default: y = ty + (Math.sin((base - k * 0.11) * 0.5) * 0.5 + 0.5) * h;
                    }
                    Fx3D.dotA(tx + Math.cos(a) * rad, y, tz + Math.sin(a) * rad, 0.11 * (1 - k / 12.0), rgb, 255 - k * 23, k == 0 ? 1.0 : 0);
                }
            }
        }
    }
}
