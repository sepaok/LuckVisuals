package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.sepaok.luckvisuals.world.TimeChanger;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {
    @ModifyVariable(method = "setTimeFromServer", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private long luck$time(long dayTime) { return TimeChanger.on() ? TimeChanger.ticks() : dayTime; }

    @ModifyVariable(method = "setTimeFromServer", at = @At("HEAD"), argsOnly = true)
    private boolean luck$freeze(boolean tickDayTime) { return !TimeChanger.on() && tickDayTime; }
}
