package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.sepaok.luckvisuals.fx.KillShow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.sepaok.luckvisuals.fx.SkinFx;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @Inject(method = "getRenderType(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;ZZZ)Lnet/minecraft/client/renderer/rendertype/RenderType;", at = @At("HEAD"), cancellable = true)
    private void luckvisuals$glowSkin(LivingEntityRenderState state, boolean visible, boolean translucent, boolean glowing, CallbackInfoReturnable<RenderType> cir) {
        if (visible && state instanceof AvatarRenderState avatar && SkinFx.active() && SkinFx.local(avatar))
            cir.setReturnValue(RenderTypes.entityTranslucentEmissive(SkinFx.TEXTURE));
    }

    @Unique private boolean luckvisuals$moved;
    @Unique private boolean luckvisuals$emote;

    private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V";

    @Inject(method = SUBMIT, at = @At("HEAD"), cancellable = true)
    private void luckvisuals$killStart(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera, CallbackInfo ci) {
        if (pl.sepaok.luckvisuals.fx.Characters.hides(state) && !KillShow.matches(state)) { ci.cancel(); return; }
        luckvisuals$emote = pl.sepaok.luckvisuals.emote.Emotes.matches(state);
        if (luckvisuals$emote) pl.sepaok.luckvisuals.emote.Emotes.transform(state, pose);
        luckvisuals$moved = KillShow.matches(state);
        if (!luckvisuals$moved) return;
        KillShow.capture(state, ((LivingEntityRenderer) (Object) this).getTextureLocation(state));
        KillShow.transform(state, pose);
    }

    @Inject(method = SUBMIT, at = @At("RETURN"))
    private void luckvisuals$killEnd(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera, CallbackInfo ci) {
        if (luckvisuals$moved) pose.popPose();
        luckvisuals$moved = false;
        if (luckvisuals$emote) pose.popPose();
        luckvisuals$emote = false;
    }
}
