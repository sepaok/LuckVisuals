package pl.sepaok.luckvisuals.knife;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import pl.sepaok.luckvisuals.fx.NeonLayer;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Nóż w pierwszej osobie zamiast trzymanego miecza. */
public final class KnifeHand {
    private KnifeHand() {}

    /** Rysuje vanillową pustą rękę. */
    public interface Arm { void draw(PoseStack pose, float equip, HumanoidArm arm); }

    // koniec dłoni przy opuszczonej pustej ręce (przestrzeń widoku) i poprawka chwytu
    private static final float HX = 0.755f, HY = -0.438f, HZ = -1.095f, OX = -0.03f, OY = 0.07f;
    private static final float NEAR = 0.68f; // zbliżenie do kamery: ten sam obraz, ale nóż nie chowa się w ręce
    private static final float SCALE = 0.056f;

    private static String held = "";
    private static long drawStart, inspectStart = -1;
    private static boolean stab;
    private static float lastSwing;

    public static boolean active(ItemStack stack) { return Modules.KNIFE.on() && stack.is(ItemTags.SWORDS); }

    public static void inspect() { inspectStart = System.currentTimeMillis(); }

    /** Co tick: po zmianie slotu lub przedmiotu animacja wyciągania zaczyna się od nowa. */
    public static void tick(net.minecraft.client.Minecraft mc) {
        if (mc.player == null) { held = ""; return; }
        ItemStack s = mc.player.getMainHandItem();
        String now = active(s) ? mc.player.getInventory().getSelectedSlot() + ":" + s.getItem() + ":" + Modules.KNIFE.m("knife").index : "";
        if (!now.equals(held)) {
            held = now;
            drawStart = System.currentTimeMillis();
            inspectStart = -1;
        }
    }

    public static void render(AbstractClientPlayer player, HumanoidArm arm, float swing, float equip, PoseStack pose,
                              SubmitNodeCollector nodes, Arm armDrawer) {
        Module m = Modules.KNIFE;
        int knife = m.m("knife").index, finish = m.m("finish").index;
        long now = System.currentTimeMillis();
        if (swing > 0 && (lastSwing <= 0 || swing < lastSwing - 0.3f)) { stab = !stab; inspectStart = -1; }
        lastSwing = swing;
        double speed = m.n("speed").value;
        double draw = m.b("draw").value ? (now - drawStart) / 1000.0 * speed : 99;
        double look = inspectStart < 0 ? -1 : (now - inspectStart) / 1000.0 * speed;
        KnifeAnim.Frame f = KnifeAnim.frame(knife, now / 1000.0, draw, look, swing, stab);
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float drop = draw < KnifeAnim.DRAW ? 0 : equip; // przy wyciąganiu ruch daje już animacja

        pose.pushPose();
        // ruch całej ręki z nożem
        pose.translate(side * (f.x + HX), f.y + HY - drop * 0.6f, f.z + HZ);
        pose.mulPose(Axis.XP.rotationDegrees(f.rx));
        pose.mulPose(Axis.YP.rotationDegrees(side * f.ry));
        pose.mulPose(Axis.ZP.rotationDegrees(side * f.rz));
        pose.translate(-side * HX, -HY + drop * 0.6f, -HZ);
        boolean glove = m.m("hand").index == 0;
        if (!player.isInvisible() && !glove) {
            pose.pushPose();
            armDrawer.draw(pose, drop, arm);
            pose.popPose();
        }
        // nóż
        pose.scale(side, 1, 1);
        pose.scale(NEAR, NEAR, NEAR);
        pose.translate(HX + OX, HY + OY - drop * 0.6f + f.lift, HZ);
        float[] base = KnifeAnim.base(knife), grip = KnifeAnim.grip(knife);
        pose.mulPose(Axis.YP.rotationDegrees(base[1]));
        pose.mulPose(Axis.XP.rotationDegrees(base[2]));
        pose.mulPose(Axis.ZP.rotationDegrees(base[0]));
        float s = SCALE * m.n("scale").f() * (knife == KnifeGeo.BUTTERFLY ? 0.9f : 1f);
        pose.scale(s, s, s);
        if (glove && !player.isInvisible()) {
            pose.pushPose();
            pose.translate(0, -f.lift / s, 0); // dłoń nie leci razem z podrzuconym nożem
            pose.translate(-grip[0], -grip[1], 0);
            submit(pose, nodes, Glove.get(knife), 0);
            pose.popPose();
        }
        // karambit kręci się wokół kółka na palcu, reszta wokół chwytu
        boolean ring = knife == KnifeGeo.KARAMBIT && Math.abs(f.spinZ) > 1;
        float cx = ring ? -3.25f : grip[0], cy = ring ? -0.15f : grip[1];
        pose.translate(cx - grip[0], cy - grip[1], 0);
        pose.mulPose(Axis.YP.rotationDegrees(f.spinY));
        pose.mulPose(Axis.XP.rotationDegrees(f.spinX));
        pose.mulPose(Axis.ZP.rotationDegrees(f.spinZ));
        pose.translate(-cx, -cy, 0);
        for (int part = 0; part < 3; part++) {
            float angle = part == 1 ? f.a1 : part == 2 ? f.a2 : 0;
            pose.pushPose();
            if (knife == KnifeGeo.BUTTERFLY && part < 2 && f.ab != 0) {
                float[] p = KnifeGeo.pivot(knife, 2);
                pose.translate(p[0], p[1], 0);
                pose.mulPose(Axis.ZP.rotationDegrees(f.ab));
                pose.translate(-p[0], -p[1], 0);
            }
            if (part > 0 && angle != 0) {
                float[] p = KnifeGeo.pivot(knife, part);
                pose.translate(p[0], p[1], 0);
                pose.mulPose(Axis.ZP.rotationDegrees(angle));
                pose.translate(-p[0], -p[1], 0);
            }
            submit(pose, nodes, KnifeGeo.get(knife, finish), part);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void submit(PoseStack pose, SubmitNodeCollector nodes, java.util.List<KnifeGeo.Tri> tris, int part) {
        NeonLayer.ensureWhite();
        nodes.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(NeonLayer.WHITE), (entry, buffer) -> {
            Vector3f n = new Vector3f(), p = new Vector3f();
            for (KnifeGeo.Tri t : tris) {
                if (t.part != part) continue;
                // cieniowanie i połysk liczone w przestrzeni widoku, więc błyszczy się przy obracaniu
                entry.transformNormal(t.nx, t.ny, t.nz, n).normalize();
                entry.pose().transformPosition(t.v[0], t.v[1], t.v[2], p);
                if (n.dot(p) > 0) n.negate();
                float diffuse = 0.55f + 0.55f * Math.max(0, -0.35f * n.x + 0.6f * n.y + 0.72f * n.z);
                float h = Math.max(0, -0.19f * n.x + 0.32f * n.y + 0.93f * n.z);
                int spec = (int) (t.gloss * Math.pow(h, 24) * 140);
                for (int i = 0; i < 4; i++) vertex(buffer, entry, t, Math.min(i, 2), diffuse, spec);
            }
        });
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, KnifeGeo.Tri t, int i, float diffuse, int spec) {
        int c = t.c[i];
        int r = Math.min(255, (int) (((c >> 16) & 255) * diffuse) + spec), g = Math.min(255, (int) (((c >> 8) & 255) * diffuse) + spec),
                b = Math.min(255, (int) ((c & 255) * diffuse) + spec);
        out.addVertex(pose, t.v[i * 3], t.v[i * 3 + 1], t.v[i * 3 + 2]).setColor(0xFF000000 | r << 16 | g << 8 | b).setUv(0.5f, 0.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0f, 1f, 0f);
    }
}
