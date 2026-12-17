package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Player ESP, Hitboxes i Block Outline: kolorowe ramki 3D z kropek. */
public final class Boxes {
    private Boxes() {}

    private static AABB lerped(Entity e, float partial) {
        double dx = Mth.lerp(partial, e.xo, e.getX()) - e.getX();
        double dy = Mth.lerp(partial, e.yo, e.getY()) - e.getY();
        double dz = Mth.lerp(partial, e.zo, e.getZ()) - e.getZ();
        return e.getBoundingBox().move(dx, dy, dz);
    }

    public static void render(Minecraft mc, float partial) {
        if (mc.level == null || mc.player == null) return;
        double ph = Palette.phase();

        Module esp = Modules.PLAYER_ESP;
        if (esp.on()) {
            double range = esp.n("range").value, size = esp.n("thickness").value * 0.03, glow = esp.n("glow").value;
            boolean corners = esp.m("style").index == 0;
            int shown = 0;
            for (Player p : mc.level.players()) {
                if (p == mc.player || p.isRemoved() || !p.isAlive() || p.isInvisible()) continue;
                if (mc.player.distanceTo(p) > range || shown >= esp.n("max").i()) continue;
                int c = Palette.rgb(esp.m("color").index, ph);
                if (esp.b("health_color").value) {
                    float f = p.getHealth() / Math.max(1f, p.getMaxHealth());
                    c = f > 0.5f ? c : (f > 0.25f ? 0xE0B63A : 0xE0463A);
                }
                AABB b = lerped(p, partial).inflate(0.05);
                Fx3D.box(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, size, size * 1.9, c, glow, corners);
                shown++;
            }
        }

        Module hb = Modules.HITBOXES;
        if (hb.on()) {
            double range = hb.n("range").value, size = hb.n("thickness").value * 0.022;
            int mode = hb.m("targets").index, shown = 0;
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e == mc.player || e.isRemoved() || shown >= 40) continue;
                boolean player = e instanceof Player, living = e instanceof LivingEntity;
                if (mode == 0 && !player) continue;
                if (mode == 1 && !living) continue;
                if (mc.player.distanceTo(e) > range) continue;
                int c;
                if (hb.b("by_type").value) c = player ? Palette.rgb(hb.m("color").index, ph) : (e instanceof Enemy ? 0xFF5A4A : (living ? 0x6AF07A : 0xBDEBFF));
                else c = Palette.rgb(hb.m("color").index, ph);
                AABB b = lerped(e, partial);
                Fx3D.box(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, size, size * 2.4, c, hb.n("glow").value, false);
                if (hb.b("eye_line").value && living) {
                    double ey = b.minY + e.getEyeHeight();
                    Fx3D.segment(b.minX, ey, b.minZ, b.maxX, ey, b.minZ, 0, 1, size, size * 2.4, 0xFFFF4A4A, 0);
                    Fx3D.segment(b.maxX, ey, b.minZ, b.maxX, ey, b.maxZ, 0, 1, size, size * 2.4, 0xFFFF4A4A, 0);
                    Fx3D.segment(b.maxX, ey, b.maxZ, b.minX, ey, b.maxZ, 0, 1, size, size * 2.4, 0xFFFF4A4A, 0);
                    Fx3D.segment(b.minX, ey, b.maxZ, b.minX, ey, b.minZ, 0, 1, size, size * 2.4, 0xFFFF4A4A, 0);
                }
                shown++;
            }
        }

        Module bo = Modules.BLOCK_OUTLINE;
        if (bo.on() && mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = bhr.getBlockPos();
            VoxelShape shape = mc.level.getBlockState(pos).getShape(mc.level, pos);
            if (!shape.isEmpty()) {
                AABB b = shape.bounds().move(pos).inflate(0.004);
                double size = bo.n("thickness").value * 0.02;
                int c = Palette.rgb(bo.m("color").index, ph);
                double pulse = bo.b("pulse").value ? 0.6 + 0.4 * Math.sin(System.currentTimeMillis() / 250.0) : 1.0;
                Fx3D.box(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, size, size * 2.2, c, bo.n("glow").value * pulse, false);
            }
        }
    }
}
