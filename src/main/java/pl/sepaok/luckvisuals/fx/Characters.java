package pl.sepaok.luckvisuals.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.List;

/** Własne postacie: zamiast twojego modelu albo jako towarzysz (widzisz je tylko ty). */
public final class Characters {
    private Characters() {}

    private static long lastMove = System.currentTimeMillis(), last;
    private static double cx, cy, cz;
    private static float cyaw;
    private static boolean init;
    private static double walkPhase, amp;
    private static List<KillShow.Quad> quads = new ArrayList<>();
    private static int builtWho = -1;
    private static long builtAt;

    private static boolean replacing() {
        return Modules.CHARACTERS.on() && Modules.CHARACTERS.m("mode").index == 0;
    }

    /** Czy ukryć zwykły model gracza (w ekwipunku zostaje). */
    public static boolean hides(LivingEntityRenderState state) {
        if (!replacing() || !(state instanceof AvatarRenderState a) || !SkinFx.local(a) || state.isInvisible) return false;
        var screen = Minecraft.getInstance().screen;
        return !(screen instanceof InventoryScreen) && !(screen instanceof CreativeModeInventoryScreen)
                && !pl.sepaok.luckvisuals.emote.Emotes.matches(state);
    }

    public static void render(WorldRenderContext context) {
        Module m = Modules.CHARACTERS;
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (!m.on() || p == null || mc.level == null || p.isInvisible() || p.isSpectator()) { init = false; return; }
        boolean replace = m.m("mode").index == 0;
        if (replace && (mc.options.getCameraType().isFirstPerson() || pl.sepaok.luckvisuals.emote.Emotes.active())) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        long now = System.currentTimeMillis();
        double dt = Math.min(0.1, (now - last) / 1000.0);
        last = now;
        double x = Mth.lerp(partial, p.xo, p.getX()), y = Mth.lerp(partial, p.yo, p.getY()), z = Mth.lerp(partial, p.zo, p.getZ());
        float yaw = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
        double speed = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
        if (speed > 0.02 || p.swinging || p.isCrouching()) lastMove = now;
        amp += (Math.min(1, speed * 6) - amp) * Math.min(1, dt * 10);
        walkPhase += dt * (6 + speed * 22) * (amp > 0.03 ? 1 : 0);

        if (!replace) { // idzie obok, lekko z tyłu
            double r = Math.toRadians(yaw);
            double tx = x - Math.cos(r) * 1.4 + Math.sin(r) * 0.6, tz = z - Math.sin(r) * 1.4 - Math.cos(r) * 0.6;
            if (!init || Math.abs(cx - tx) + Math.abs(cy - y) + Math.abs(cz - tz) > 12) { cx = tx; cy = y; cz = tz; cyaw = yaw; init = true; }
            double k = 1 - Math.exp(-dt * 4);
            cx += (tx - cx) * k; cy += (y - cy) * k; cz += (tz - cz) * k;
            cyaw = Mth.rotLerp((float) k, cyaw, yaw);
            x = cx; y = cy; z = cz; yaw = cyaw;
        }

        // model przeliczany najwyżej 30 razy na sekundę, żeby nie zjadać FPS-ów
        int who = m.m("who").index;
        if (who != builtWho || now - builtAt >= 33) {
            CharGeo.Pose pose = new CharGeo.Pose(walkPhase, amp, (now - lastMove) / 1000.0, (now % 3_600_000L) / 1000.0,
                    p.isCrouching() ? 1 : 0);
            List<KillShow.Quad> built = new ArrayList<>();
            CharGeo.build(new KillGeo((layer, xyz, argb, uv) -> built.add(new KillShow.Quad(layer, xyz, argb, uv))), who, pose);
            quads = built;
            builtWho = who;
            builtAt = now;
        }
        NeonLayer.ensureWhite();
        Vec3 cam = context.worldState().cameraRenderState.pos;
        BlockPos at = BlockPos.containing(x, y + 1, z);
        int light = LightTexture.pack(mc.level.getBrightness(LightLayer.BLOCK, at), mc.level.getBrightness(LightLayer.SKY, at));
        PoseStack stack = context.matrices() != null ? context.matrices() : new PoseStack();
        stack.pushPose();
        stack.translate(x - cam.x, y - cam.y, z - cam.z);
        stack.mulPose(Axis.YP.rotationDegrees(-yaw));
        float s = m.n("scale").f();
        stack.scale(s, s, s);
        KillShow.submit(stack, context.commandQueue(), quads, KillGeo.SOLID, RenderTypes.entityCutoutNoCull(NeonLayer.WHITE), light);
        KillShow.submit(stack, context.commandQueue(), quads, KillGeo.GLOW, RenderTypes.entityTranslucentEmissive(NeonLayer.WHITE), 0xF000F0);
        stack.popPose();
    }
}
