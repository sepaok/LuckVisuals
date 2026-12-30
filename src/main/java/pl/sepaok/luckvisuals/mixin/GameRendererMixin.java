package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.sepaok.luckvisuals.fx.SkyPass;
import pl.sepaok.luckvisuals.fx.Vibrance;

/** Świat i ręka są już narysowane, HUD jeszcze nie: tu działa post-process. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    // tuż przed wyczyszczeniem głębi pod rękę: głębia świata jeszcze istnieje
    @Inject(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/CommandEncoder;clearDepthTexture(Lcom/mojang/blaze3d/textures/GpuTexture;D)V"))
    private void luckvisuals$sky(DeltaTracker delta, CallbackInfo ci) {
        SkyPass.apply();
        pl.sepaok.luckvisuals.fx.BlockPulse.apply();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void luckvisuals$vibrance(DeltaTracker delta, CallbackInfo ci) {
        Vibrance.apply();
        pl.sepaok.luckvisuals.fx.MotionBlur.apply();
    }
}
