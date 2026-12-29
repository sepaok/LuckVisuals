package pl.sepaok.luckvisuals.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.List;

/** Aura z latających monet (widzisz ją tylko ty). */
public final class CoinAura {
    private CoinAura() {}

    public static void render(WorldRenderContext context) {
        Module m = Modules.COIN_AURA;
        Minecraft mc = Minecraft.getInstance();
        if (!m.on() || mc.player == null || mc.player.isInvisible()) return;
        if (mc.options.getCameraType().isFirstPerson() && !m.b("first_person").value) return;
        Vec3 pos = mc.player.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        Vec3 cam = context.worldState().cameraRenderState.pos;
        double t = (System.currentTimeMillis() % 3600000L) / 1000.0 * m.n("speed").value;
        List<KillShow.Quad> quads = new ArrayList<>();
        new KillGeo((layer, xyz, argb, uv) -> quads.add(new KillShow.Quad(layer, xyz, argb, uv)))
                .coinAura(t, m.n("radius").value, m.n("size").value, m.n("height").value);
        NeonLayer.ensureWhite();
        PoseStack pose = context.matrices() != null ? context.matrices() : new PoseStack();
        pose.pushPose();
        pose.translate(pos.x - cam.x, pos.y - cam.y, pos.z - cam.z);
        KillShow.submit(pose, context.commandQueue(), quads, KillGeo.SOLID, RenderTypes.entityCutoutNoCull(NeonLayer.WHITE), 0xF000F0);
        KillShow.submit(pose, context.commandQueue(), quads, KillGeo.GLOW, RenderTypes.entityTranslucentEmissive(NeonLayer.WHITE), 0xF000F0);
        pose.popPose();
    }
}
