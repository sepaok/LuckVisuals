package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.sepaok.luckvisuals.fx.SkinFx;
import pl.sepaok.luckvisuals.fx.PlayerModel3D;
import pl.sepaok.luckvisuals.module.Modules;

@Mixin(PlayerModel.class)
public class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void luckvisuals$parts(AvatarRenderState state, CallbackInfo ci) {
        PlayerModel model = (PlayerModel) (Object) this;
        boolean mine = SkinFx.local(state);
        boolean custom = mine && PlayerModel3D.selected() > 0;
        model.head.visible = !custom;
        model.body.visible = !custom;
        model.rightArm.visible = !custom;
        model.leftArm.visible = !custom;
        model.rightLeg.visible = !custom;
        model.leftLeg.visible = !custom;
        boolean headless = mine && Modules.HEADLESS.on();
        if (headless && !custom) model.head.visible = false;
        model.hat.visible = model.head.visible && !headless;
        pl.sepaok.luckvisuals.emote.Emotes.pose(model, state);
    }
}
