package pl.sepaok.luckvisuals.fx;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import pl.sepaok.luckvisuals.Sfx;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/** Ghost: fałszywy gracz tylko po stronie klienta, na którym można testować efekty. */
public final class Ghost {
    private Ghost() {}

    private static final class G {
        GhostPlayer e;
        Vec3 kb = Vec3.ZERO;
        int invuln, deadTicks;
        long respawnAt;
        double sx, sy, sz;
        boolean armor;
    }

    private static final List<G> ghosts = new ArrayList<>();
    private static int counter = 0;
    public static final String NAME = "xry8";
    public static boolean walk = false, autoRespawn = true, lookAt = true;

    public static boolean isGhost(Entity e) {
        for (G g : ghosts) if (g.e == e) return true;
        return false;
    }

    public static int count() { return ghosts.size(); }

    public static void clear() {
        for (G g : ghosts) if (g.e != null && !g.e.isRemoved()) g.e.discard();
        ghosts.clear();
    }

    public static void spawn(Minecraft mc, boolean armor) {
        Player p = mc.player;
        if (p == null || mc.level == null) return;
        double yaw = Math.toRadians(p.getYRot());
        double x = p.getX() - Math.sin(yaw) * 3.0, z = p.getZ() + Math.cos(yaw) * 3.0;
        G g = new G();
        g.sx = x; g.sy = p.getY(); g.sz = z; g.armor = armor;
        make(mc, g);
        ghosts.add(g);
    }

    private static void make(Minecraft mc, G g) {
        Player p = mc.player;
        GameProfile prof = new GameProfile(UUID.randomUUID(), NAME);
        GhostPlayer e = new GhostPlayer(mc.level, prof);
        e.setId(-(1000 + (counter++)));
        e.setPos(g.sx, g.sy, g.sz);
        e.snapTo(g.sx, g.sy, g.sz, p.getYRot() + 180f, 0f);
        e.setYHeadRot(p.getYRot() + 180f);
        e.yBodyRot = p.getYRot() + 180f;
        e.setHealth(20f);
        if (g.armor) {
            e.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
            e.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
            e.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
            e.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
            e.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
        }
        mc.level.addEntity(e);
        g.e = e; g.kb = Vec3.ZERO; g.invuln = 0; g.deadTicks = 0; g.respawnAt = 0;
    }

    /** Wywoływane po stronie ataku gracza; zwraca true, jeśli trafiono ducha (anuluje prawdziwy atak). */
    public static boolean hit(Minecraft mc, Player p, Entity target, boolean crit) {
        G g = null;
        for (G x : ghosts) if (x.e == target) g = x;
        if (g == null || g.e.isRemoved() || g.e.getHealth() <= 0) return g != null;
        float str = p.getAttackStrengthScale(0.5f);
        p.resetAttackStrengthTicker();
        if (g.invuln > 0) return true;
        double dmg = damage(p.getMainHandItem(), p, str, crit);
        if (g.armor) dmg = afterArmor(dmg, 20.0, 12.0); // pełny netherite
        g.e.setHealth((float) Math.max(0, g.e.getHealth() - dmg));
        g.invuln = 10;
        g.e.hurtTime = 10; g.e.hurtDuration = 10;
        double dx = g.e.getX() - p.getX(), dz = g.e.getZ() - p.getZ();
        double l = Math.max(0.001, Math.hypot(dx, dz));
        double kbs = 0.4 + (p.isSprinting() ? 0.5 : 0.0);
        Vec3 cur = g.e.getDeltaMovement();
        g.e.setDeltaMovement(cur.x * 0.5 + dx / l * kbs, g.e.onGround() ? 0.36 : Math.min(0.4, cur.y + 0.1), cur.z * 0.5 + dz / l * kbs);
        Sfx.play(SoundEvents.PLAYER_HURT, 1.0f, 1.0f);
        if (g.e.getHealth() <= 0) {
            g.respawnAt = System.currentTimeMillis() + 2500;
            Sfx.play(SoundEvents.PLAYER_DEATH, 1.0f, 1.0f);
        }
        return true;
    }

    /** Obrażenia jak na serwerze. Klient nie dostaje ATTACK_DAMAGE, więc liczymy z przedmiotu w ręce. */
    private static double damage(ItemStack stack, Player p, float charge, boolean crit) {
        double base = 1.0, add = 0, mulBase = 0, mulTotal = 1;
        for (var entry : stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
            if (!entry.attribute().equals(Attributes.ATTACK_DAMAGE) || !entry.slot().test(EquipmentSlot.MAINHAND)) continue;
            var mod = entry.modifier();
            switch (mod.operation()) {
                case ADD_VALUE -> add += mod.amount();
                case ADD_MULTIPLIED_BASE -> mulBase += mod.amount();
                case ADD_MULTIPLIED_TOTAL -> mulTotal *= 1 + mod.amount();
            }
        }
        var strength = p.getEffect(MobEffects.STRENGTH);
        if (strength != null) add += 3 * (strength.getAmplifier() + 1);
        var weakness = p.getEffect(MobEffects.WEAKNESS);
        if (weakness != null) add -= 4 * (weakness.getAmplifier() + 1);
        double dmg = Math.max(0, (base + add) * (1 + mulBase) * mulTotal) * (0.2 + charge * charge * 0.8);
        if (crit && charge > 0.9f) dmg *= 1.5;
        for (var e : stack.getEnchantments().entrySet())
            if (e.getKey().is(Enchantments.SHARPNESS)) dmg += (0.5 * e.getIntValue() + 0.5) * charge;
        return dmg;
    }

    private static double afterArmor(double dmg, double armor, double toughness) {
        double eff = Math.min(20, Math.max(armor / 5, armor - 4 * dmg / (toughness + 8)));
        return dmg * (1 - eff / 25);
    }

    public static void tick(Minecraft mc) {
        if (ghosts.isEmpty()) return;
        if (mc.level == null || mc.player == null) { ghosts.clear(); return; }
        Iterator<G> it = ghosts.iterator();
        long now = System.currentTimeMillis();
        while (it.hasNext()) {
            G g = it.next();
            if (g.e == null || g.e.level() != mc.level) { it.remove(); continue; }
            if (g.e.isRemoved() && g.respawnAt == 0) { it.remove(); continue; }
            if (g.invuln > 0) g.invuln--;
            if (g.e.getHealth() <= 0) {
                g.deadTicks++;
                if (g.deadTicks > 24 && !g.e.isRemoved()) g.e.discard();
                if (g.e.isRemoved()) {
                    if (autoRespawn && now >= g.respawnAt) make(mc, g); else if (!autoRespawn) it.remove();
                }
                continue;
            }
            // fizyka liczy sam silnik (GhostPlayer.isEffectiveAi); tu tylko opcjonalne chodzenie na boki
            if (walk) { g.e.setSpeed(0.1f); g.e.xxa = (float) Math.sin(now / 900.0) * 0.9f; }
            else { g.e.xxa = 0f; g.e.zza = 0f; }
            if (lookAt) {
                double dx = mc.player.getX() - g.e.getX(), dz = mc.player.getZ() - g.e.getZ();
                float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
                float cur = g.e.yBodyRot;
                float ny = cur + Mth.clamp(Mth.wrapDegrees(yaw - cur), -18f, 18f);
                g.e.yBodyRot = ny; g.e.setYRot(ny); g.e.setYHeadRot(ny);
            }
        }
    }
}
