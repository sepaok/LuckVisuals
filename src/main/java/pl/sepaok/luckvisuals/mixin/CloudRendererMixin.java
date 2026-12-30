package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.renderer.CloudRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Modules;

@Mixin(CloudRenderer.class)
public class CloudRendererMixin {
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int luck$cloudColor(int color) {
        var m = Modules.FOG_CLOUDS;
        if (!m.on() || !m.b("clouds").value) return color;
        return (color & 0xFF000000) | (Palette.rgb(m.m("cloud_color").index, Palette.phase()) & 0xFFFFFF);
    }
}
