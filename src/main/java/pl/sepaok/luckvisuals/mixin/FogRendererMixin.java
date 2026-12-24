package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.sepaok.luckvisuals.fx.Sky;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
    @Inject(method = "computeFogColor", at = @At("RETURN"))
    private void luckvisuals$fog(Camera camera, float partial, ClientLevel level, int distance, float darken,
                                 CallbackInfoReturnable<Vector4f> cir) {
        Sky.tintFog(camera, cir.getReturnValue());
    }
}
