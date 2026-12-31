package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.sepaok.luckvisuals.fx.SkinFx;
import pl.sepaok.luckvisuals.module.Modules;

@Mixin(PlayerModel.class)
public class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void luckvisuals$parts(AvatarRenderState state, CallbackInfo ci) {
        PlayerModel model = (PlayerModel) (Object) this;
        model.head.xScale = model.head.yScale = model.head.zScale = 1.0F;
        model.body.xScale = model.body.yScale = model.body.zScale = 1.0F;
        model.rightArm.xScale = model.rightArm.yScale = model.rightArm.zScale = 1.0F;
        model.leftArm.xScale = model.leftArm.yScale = model.leftArm.zScale = 1.0F;
        model.rightLeg.xScale = model.rightLeg.yScale = model.rightLeg.zScale = 1.0F;
        model.leftLeg.xScale = model.leftLeg.yScale = model.leftLeg.zScale = 1.0F;
        if (SkinFx.local(state)) {
            int preset = pl.sepaok.luckvisuals.fx.PlayerModel3D.selected();
            if (preset == 1) {
                model.body.xScale = 0.88F; model.body.yScale = 1.08F; model.body.zScale = 0.92F;
                model.head.xScale = 0.96F; model.head.yScale = 1.02F; model.head.zScale = 0.96F;
                model.rightArm.xScale = model.leftArm.xScale = 0.86F;
                model.rightLeg.xScale = model.leftLeg.xScale = 0.88F;
            } else if (preset == 2) {
                model.body.xScale = 1.55F; model.body.yScale = 1.18F; model.body.zScale = 1.12F;
                model.head.xScale = 1.12F; model.head.yScale = 0.94F; model.head.zScale = 1.12F;
                model.rightArm.xScale = model.leftArm.xScale = 0.72F;
                model.rightLeg.xScale = model.leftLeg.xScale = 0.78F;
            } else if (preset == 3) {
                // Luffy-inspired athletic silhouette; hat and outfit geometry are not included yet.
                model.body.xScale = 0.96F; model.body.yScale = 1.08F; model.body.zScale = 0.94F;
                model.head.xScale = model.head.yScale = model.head.zScale = 1.02F;
                model.rightArm.xScale = model.leftArm.xScale = 1.12F;
                model.rightLeg.xScale = model.leftLeg.xScale = 0.96F;
            } else if (preset == 4) {
                // Tall, narrow wooden-dummy-like silhouette; custom face/wood geometry is not included yet.
                model.body.xScale = 0.72F; model.body.yScale = 1.28F; model.body.zScale = 0.72F;
                model.head.xScale = 0.82F; model.head.yScale = 1.08F; model.head.zScale = 0.82F;
                model.rightArm.xScale = model.leftArm.xScale = 0.68F;
                model.rightLeg.xScale = model.leftLeg.xScale = 0.72F;
            }
        }
        boolean mine = SkinFx.local(state);
        boolean headless = mine && Modules.HEADLESS.on();
        model.head.visible = !headless; // model jest wspólny dla wszystkich graczy, więc zawsze ustawiamy
        if (headless) model.hat.visible = false;
        pl.sepaok.luckvisuals.emote.Emotes.pose(model, state);
    }
}
