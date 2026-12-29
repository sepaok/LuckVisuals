package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.sepaok.luckvisuals.HotbarHud;
import pl.sepaok.luckvisuals.module.Modules;

@Mixin(Gui.class)
public class GuiMixin {
    @Inject(method = "renderItemHotbar", at = @At("HEAD"), cancellable = true)
    private void luck$hotbar(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        if (Modules.HOTBAR.on() && HotbarHud.render(g)) ci.cancel();
    }
}
