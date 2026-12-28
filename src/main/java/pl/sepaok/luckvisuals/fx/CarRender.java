package pl.sepaok.luckvisuals.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import java.util.ArrayList;
import java.util.List;

public final class CarRender {
    private CarRender() {}

    public static void draw(WorldRenderContext context, double x, double y, double z, float turn, double bounce, double pitch) {
        List<KillShow.Quad> quads = new ArrayList<>();
        CarGeo.car(new KillGeo((layer, xyz, argb, uv) -> quads.add(new KillShow.Quad(layer, xyz, argb, uv))), bounce, -pitch * 0.3);
        NeonLayer.ensureWhite();
        PoseStack pose = context.matrices() != null ? context.matrices() : new PoseStack();
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotation(turn));
        KillShow.submit(pose, context.commandQueue(), quads, KillGeo.SOLID, RenderTypes.entityCutoutNoCull(NeonLayer.WHITE), 0xF000F0);
        KillShow.submit(pose, context.commandQueue(), quads, KillGeo.GLOW, RenderTypes.entityTranslucentEmissive(NeonLayer.WHITE), 0xF000F0);
        pose.popPose();
    }
}
