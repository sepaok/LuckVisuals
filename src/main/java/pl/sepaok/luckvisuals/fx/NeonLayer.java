package pl.sepaok.luckvisuals.fx;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.function.Consumer;

/** Neonowe kosmetyki przypięte do modelu gracza: zasłaniane przez bloki i ciało, widoczne też w podglądzie w menu. */
public final class NeonLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("luckvisuals", "white");
    private static boolean whiteReady;

    private NeonLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

    @SuppressWarnings("unchecked")
    public static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?>)
                helper.register(new NeonLayer((RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) renderer));
        });
    }

    private static void ensureWhite() {
        if (whiteReady) return;
        DynamicTexture tex = new DynamicTexture(() -> "luckvisuals white", 4, 4, true);
        NativeImage img = tex.getPixels();
        for (int i = 0; i < 16; i++) img.setPixel(i % 4, i / 4, 0xFFFFFFFF);
        tex.upload();
        Minecraft.getInstance().getTextureManager().register(WHITE, tex);
        whiteReady = true;
    }

    /** Ustawienia wyglądu dla slotu; secondary = drugi kolor, gdy „Jeden kolor” jest wyłączony. */
    public static NeonShapes.Look look(boolean secondary) {
        Module m = Modules.NEON;
        NeonShapes.Look l = new NeonShapes.Look();
        boolean two = secondary && !m.b("one_color").value;
        l.color = Palette.rgb(m.m(two ? "color2" : "color").index, Palette.phase());
        if (Modules.SKIN_FX.on() && Modules.SKIN_FX.b("tint_cosmetics").value) l.color = secondary ? SkinFx.color2() : SkinFx.color1();
        l.filled = m.b("filled").value;
        l.glow = m.n("glow").value;
        l.motion = m.n("motion").value;
        l.scale = m.n("scale").value;
        l.effect = m.m("effect").index;
        l.time = (System.currentTimeMillis() % 3600000L) / 1000.0;
        return l;
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, AvatarRenderState state, float yRot, float xRot) {
        Module m = Modules.NEON;
        if (!m.on() || state.isInvisible || !SkinFx.local(state)) return;
        ensureWhite();
        PlayerModel model = getParentModel();
        NeonShapes.Look main = look(false), second = look(true);
        main.walk = second.walk = Math.min(1.0, state.walkAnimationSpeed);

        int back = m.m("back").index, head = m.m("head").index, face = m.m("face").index,
                arms = m.m("arms").index, feet = m.m("feet").index, aura = m.m("aura").index;
        if (back > 0) part(pose, nodes, model.body, p -> NeonShapes.back(p, back, main));
        if (head > 0 && !Modules.HEADLESS.on() || head == 1 || head == 2) part(pose, nodes, model.head, p -> NeonShapes.head(p, head, second));
        if (face > 0 && !Modules.HEADLESS.on()) part(pose, nodes, model.head, p -> NeonShapes.face(p, face, second));
        if (arms > 0) {
            part(pose, nodes, model.rightArm, p -> NeonShapes.arm(p, arms, -1, second));
            part(pose, nodes, model.leftArm, p -> NeonShapes.arm(p, arms, 1, second));
        }
        if (feet > 0) {
            part(pose, nodes, model.rightLeg, p -> NeonShapes.leg(p, feet, -1, second));
            part(pose, nodes, model.leftLeg, p -> NeonShapes.leg(p, feet, 1, second));
        }
        if (aura > 0) part(pose, nodes, null, p -> NeonShapes.aura(p, aura, main));
    }

    private static void part(PoseStack pose, SubmitNodeCollector nodes, ModelPart part, Consumer<NeonShapes.Pen> draw) {
        pose.pushPose();
        if (part != null) part.translateAndRotate(pose);
        nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(WHITE), (entry, buffer) -> draw.accept(new MeshPen(entry, buffer)));
        pose.popPose();
    }

    private record MeshPen(PoseStack.Pose pose, VertexConsumer out) implements NeonShapes.Pen {
        private void v(double x, double y, double z, int argb) {
            out.addVertex(pose, (float) x, (float) y, (float) z).setColor(argb).setUv(0.5f, 0.5f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0f, -1f, 0f);
        }

        @Override
        public void quad(double x1, double y1, double z1, double x2, double y2, double z2,
                         double x3, double y3, double z3, double x4, double y4, double z4, int argb) {
            v(x1, y1, z1, argb); v(x2, y2, z2, argb); v(x3, y3, z3, argb); v(x4, y4, z4, argb);
        }

        // linia = dwie skrzyżowane wstążki, więc widać ją z każdej strony
        @Override
        public void line(double x1, double y1, double z1, double x2, double y2, double z2, double width, int argb) {
            double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < 1e-5) return;
            dx /= len; dy /= len; dz /= len;
            double ax, ay, az;
            if (Math.abs(dz) < 0.9) { ax = dy; ay = -dx; az = 0; } else { ax = 0; ay = dz; az = -dy; }
            double al = Math.sqrt(ax * ax + ay * ay + az * az), h = width / 2;
            ax /= al; ay /= al; az /= al;
            double bx = dy * az - dz * ay, by = dz * ax - dx * az, bz = dx * ay - dy * ax;
            ax *= h; ay *= h; az *= h; bx *= h; by *= h; bz *= h;
            double ex = dx * h * 0.5, ey = dy * h * 0.5, ez = dz * h * 0.5;
            x1 -= ex; y1 -= ey; z1 -= ez; x2 += ex; y2 += ey; z2 += ez;
            quad(x1 - ax, y1 - ay, z1 - az, x1 + ax, y1 + ay, z1 + az, x2 + ax, y2 + ay, z2 + az, x2 - ax, y2 - ay, z2 - az, argb);
            quad(x1 - bx, y1 - by, z1 - bz, x1 + bx, y1 + by, z1 + bz, x2 + bx, y2 + by, z2 + bz, x2 - bx, y2 - by, z2 - bz, argb);
        }
    }
}
