package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.sepaok.luckvisuals.fx.Vibrance;

/** Świat i ręka są już narysowane, HUD jeszcze nie: tu działa post-process. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void luckvisuals$vibrance(DeltaTracker delta, CallbackInfo ci) {
        Vibrance.apply();
    }
}
