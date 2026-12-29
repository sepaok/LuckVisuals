package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.sepaok.luckvisuals.fx.SkinFx;
import pl.sepaok.luckvisuals.module.Modules;

@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void luckvisuals$outline(Avatar avatar, AvatarRenderState state, float partial, CallbackInfo ci) {
        pl.sepaok.luckvisuals.emote.Emotes.freeze(state);
        state.nameTag = pl.sepaok.luckvisuals.net.Badge.decorate(avatar.getUUID(), state.nameTag);
        if (SkinFx.active() && Modules.SKIN_FX.b("outline").value && SkinFx.local(state) && !state.isInvisible)
            state.outlineColor = 0xFF000000 | SkinFx.color1();
    }

    @Inject(method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Lnet/minecraft/resources/Identifier;", at = @At("HEAD"), cancellable = true)
    private void luckvisuals$texture(AvatarRenderState state, CallbackInfoReturnable<Identifier> cir) {
        if (SkinFx.active() && SkinFx.local(state)) cir.setReturnValue(SkinFx.TEXTURE);
    }
}
