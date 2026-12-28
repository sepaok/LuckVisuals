package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.network.chat.FontDescription;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.sepaok.luckvisuals.fx.Fonts;

@Mixin(Font.class)
public class FontMixin {
    @Shadow @Final Font.Provider provider;

    @Inject(method = "getGlyphSource(Lnet/minecraft/network/chat/FontDescription;)Lnet/minecraft/client/gui/GlyphSource;", at = @At("HEAD"), cancellable = true)
    private void luckvisuals$font(FontDescription asked, CallbackInfoReturnable<GlyphSource> cir) {
        FontDescription other = Fonts.replacement(asked);
        if (other != null) cir.setReturnValue(provider.glyphs(other));
    }
}
