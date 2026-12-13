package pl.sepaok.luckvisuals.fx;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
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
        RemotePlayer e;
        Vec3 kb = Vec3.ZERO;
        int invuln, deadTicks;
        long respawnAt;
        double sx, sy, sz;
        boolean armor;
    }

    private static final List<G> ghosts = new ArrayList<>();
    private static int counter = 0;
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
        GameProfile prof = new GameProfile(UUID.randomUUID(), "Ghost");
        RemotePlayer e = new RemotePlayer(mc.level, prof);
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
        double dmg = p.getAttributeValue(Attributes.ATTACK_DAMAGE) * (0.2 + str * str * 0.8);
        if (crit && str > 0.9f) dmg *= 1.5;
        dmg *= g.armor ? 0.7 : 1.0;
        g.e.setHealth((float) Math.max(0, g.e.getHealth() - dmg));
        g.invuln = 10;
        g.e.hurtTime = 10; g.e.hurtDuration = 10;
        double dx = g.e.getX() - p.getX(), dz = g.e.getZ() - p.getZ();
        double l = Math.max(0.001, Math.hypot(dx, dz));
        double kbs = 0.4 + (p.isSprinting() ? 0.5 : 0.0);
        g.kb = new Vec3(dx / l * kbs, g.e.onGround() ? 0.36 : 0.1, dz / l * kbs);
        Sfx.play(SoundEvents.PLAYER_HURT, 1.0f, 1.0f);
        if (g.e.getHealth() <= 0) {
            g.respawnAt = System.currentTimeMillis() + 2500;
            Sfx.play(SoundEvents.PLAYER_DEATH, 1.0f, 1.0f);
        }
        return true;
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
            // fizyka: odrzut + grawitacja (zdalne byty nie mają własnej fizyki po stronie klienta)
            Vec3 v = g.kb;
            if (walk) v = v.add(Math.cos(now / 900.0) * 0.06 * Math.cos(Math.toRadians(g.e.yBodyRot)), 0, Math.cos(now / 900.0) * 0.06 * Math.sin(Math.toRadians(g.e.yBodyRot)));
            if (!g.e.onGround() || v.y > 0) v = new Vec3(v.x, (v.y - 0.08) * 0.98, v.z); else v = new Vec3(v.x, -0.0784, v.z);
            g.e.move(MoverType.SELF, v);
            double fr = g.e.onGround() ? 0.55 : 0.91;
            g.kb = new Vec3(v.x * fr, v.y, v.z * fr);
            if (Math.abs(g.kb.x) < 0.003) g.kb = new Vec3(0, g.kb.y, g.kb.z);
            if (Math.abs(g.kb.z) < 0.003) g.kb = new Vec3(g.kb.x, g.kb.y, 0);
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
