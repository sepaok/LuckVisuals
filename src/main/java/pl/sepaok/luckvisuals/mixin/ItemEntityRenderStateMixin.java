package pl.sepaok.luckvisuals.mixin;

import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import pl.sepaok.luckvisuals.world.GroundItem;

@Mixin(ItemEntityRenderState.class)
public class ItemEntityRenderStateMixin implements GroundItem {
    @Unique private boolean luck$ground;

    @Override public boolean luck$onGround() { return luck$ground; }
    @Override public void luck$setOnGround(boolean value) { luck$ground = value; }
}
