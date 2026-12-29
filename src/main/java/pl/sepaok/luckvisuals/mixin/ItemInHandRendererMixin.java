package pl.sepaok.luckvisuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.sepaok.luckvisuals.camera.SwingAnim;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Shadow private ItemStack mainHandItem;
    @Shadow private float mainHandHeight;
    @Shadow private float oMainHandHeight;

    /** View Model: przesunięcie, obrót i rozmiar ręki z przedmiotem. */
    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void luck$viewStart(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swing,
                                ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector nodes, int light, CallbackInfo ci) {
        pose.pushPose();
        Module m = Modules.VIEW_MODEL;
        if (!m.on() || stack.has(net.minecraft.core.component.DataComponents.MAP_ID)) return;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        pose.translate(side * m.n("x").f(), m.n("y").f(), m.n("z").f());
        pose.translate(side * 0.56f, -0.52f, -0.72f); // obrót i skala wokół dłoni
        pose.mulPose(Axis.XP.rotationDegrees(m.n("rot_x").f()));
        pose.mulPose(Axis.YP.rotationDegrees(side * m.n("rot_y").f()));
        pose.mulPose(Axis.ZP.rotationDegrees(side * m.n("rot_z").f()));
        float s = m.n("scale").f();
        pose.scale(s, s, s);
        pose.translate(-side * 0.56f, 0.52f, 0.72f);
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void luck$viewEnd(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swing,
                              ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector nodes, int light, CallbackInfo ci) {
        pose.popPose();
    }

    @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
    private void luck$swing(float swing, PoseStack pose, int side, HumanoidArm arm, CallbackInfo ci) {
        Module m = Modules.SWING;
        if (!m.on()) return;
        SwingAnim.apply(m.m("style").index, pose, swing, side, m.n("strength").f());
        ci.cancel();
    }

    /** Bez opadania przedmiotu po ciosie. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void luck$noDip(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!Modules.SWING.on() || !Modules.SWING.b("no_dip").value || mc.player == null) return;
        if (ItemStack.matches(mainHandItem, mc.player.getMainHandItem())) mainHandHeight = oMainHandHeight = 1f;
    }
}
