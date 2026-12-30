package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.sepaok.luckvisuals.module.Modules;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    /** Prędkość animacji machania (tylko wygląd, tylko własna postać po stronie klienta). */
    @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
    private void luck$swingSpeed(CallbackInfoReturnable<Integer> cir) {
        if (!((Object) this instanceof LocalPlayer) || !Modules.SWING.on()) return;
        double speed = Modules.SWING.n("speed").value;
        if (speed != 1.0) cir.setReturnValue(Math.max(2, (int) Math.round(cir.getReturnValueI() / speed)));
    }
}
