package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.sepaok.luckvisuals.net.Badge;

@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {
    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
    private void luckvisuals$badge(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
        cir.setReturnValue(Badge.decorate(info.getProfile().id(), cir.getReturnValue()));
    }
}
