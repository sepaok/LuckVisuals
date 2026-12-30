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
import net.minecraft.world.level.material.FogType;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Modules;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
    @Inject(method = "computeFogColor", at = @At("RETURN"))
    private void luckvisuals$fog(Camera camera, float partial, ClientLevel level, int distance, float darken,
                                 CallbackInfoReturnable<Vector4f> cir) {
        Sky.tintFog(camera, cir.getReturnValue());
        var m = Modules.FOG_CLOUDS;
        Vector4f c = cir.getReturnValue();
        if (c == null || !m.on() || !m.b("fog").value || camera.getFluidInCamera() != FogType.NONE) return;
        int rgb = Palette.rgb(m.m("fog_color").index, Palette.phase());
        float k = m.n("fog_strength").f();
        c.x += (((rgb >> 16) & 255) / 255f - c.x) * k;
        c.y += (((rgb >> 8) & 255) / 255f - c.y) * k;
        c.z += ((rgb & 255) / 255f - c.z) * k;
    }
}
