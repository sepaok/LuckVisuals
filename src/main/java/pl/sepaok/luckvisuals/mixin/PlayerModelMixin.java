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
        boolean mine = SkinFx.local(state);
        boolean headless = mine && Modules.HEADLESS.on();
        model.head.visible = !headless; // model jest wspólny dla wszystkich graczy, więc zawsze ustawiamy
        if (headless) model.hat.visible = false;
        pl.sepaok.luckvisuals.emote.Emotes.pose(model, state);
    }
}
