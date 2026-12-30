package pl.sepaok.luckvisuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.sepaok.luckvisuals.module.Modules;
import pl.sepaok.luckvisuals.world.GroundItem;

/** Item Physics: przedmioty leżą na ziemi i obracają się w locie zamiast wisieć i kręcić się. */
@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {
    @Unique private final RandomSource luck$random = RandomSource.create();

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
    private void luck$extract(ItemEntity entity, ItemEntityRenderState state, float partialTick, CallbackInfo ci) {
        ((GroundItem) state).luck$setOnGround(entity.onGround());
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
            at = @At("HEAD"), cancellable = true)
    private void luck$submit(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera, CallbackInfo ci) {
        if (!Modules.ITEM_PHYSICS.on() || state.item.isEmpty()) return;
        AABB box = state.item.getModelBoundingBox();
        boolean flat = box.getZsize() <= 0.0625;
        float yaw = (state.seed * 37 + state.count * 53) % 360 + state.bobOffset * 57;
        pose.pushPose();
        if (((GroundItem) state).luck$onGround()) {
            if (flat) {
                pose.translate(0.0, box.getZsize() / 2 + 0.006, 0.0);
                pose.mulPose(Axis.YP.rotationDegrees(yaw));
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.translate(-box.getCenter().x, -box.getCenter().y, -box.getCenter().z);
            } else {
                pose.mulPose(Axis.YP.rotationDegrees(yaw));
                pose.translate(0.0, -box.minY + 0.002, 0.0);
            }
        } else {
            pose.translate(0.0, 0.2, 0.0);
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.mulPose(Axis.XP.rotationDegrees(state.ageInTicks * 18 * Modules.ITEM_PHYSICS.n("spin").f()));
            pose.translate(-box.getCenter().x, -box.getCenter().y, -box.getCenter().z);
        }
        ItemEntityRenderer.submitMultipleFromCount(pose, nodes, state.lightCoords, state, luck$random);
        pose.popPose();
        ci.cancel();
    }
}
