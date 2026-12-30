package pl.sepaok.luckvisuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import pl.sepaok.luckvisuals.knife.KnifeHand;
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

    @Shadow private void renderPlayerArm(PoseStack pose, SubmitNodeCollector nodes, int light, float equip, float swing, HumanoidArm arm) {}

    /** View Model: przesunięcie, obrót i rozmiar ręki z przedmiotem. */
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void luck$viewStart(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swing,
                                ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector nodes, int light, CallbackInfo ci) {
        if (hand == InteractionHand.MAIN_HAND && !player.isScoping() && KnifeHand.active(stack)) {
            // zamiast miecza: ręka z nożem
            pose.pushPose();
            luck$view(player, hand, stack, pose);
            KnifeHand.render(player, player.getMainArm(), swing, equip, pose, nodes,
                    (p, drop, arm) -> renderPlayerArm(p, nodes, light, drop, 0f, arm));
            pose.popPose();
            ci.cancel();
            return;
        }
        pl.sepaok.luckvisuals.fx.SwordTrail.reference(pose);
        pose.pushPose();
        luck$view(player, hand, stack, pose);
    }

    @Inject(method = "renderItem", at = @At("HEAD"))
    private void luck$trail(LivingEntity entity, ItemStack stack, ItemDisplayContext context, PoseStack pose,
                            SubmitNodeCollector nodes, int light, CallbackInfo ci) {
        pl.sepaok.luckvisuals.fx.SwordTrail.sample(entity, stack, context, pose);
    }

    @Unique
    private void luck$view(AbstractClientPlayer player, InteractionHand hand, ItemStack stack, PoseStack pose) {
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
