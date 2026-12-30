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
import pl.sepaok.luckvisuals.emote.Emotes;
import pl.sepaok.luckvisuals.emote.JointProp;
import pl.sepaok.luckvisuals.emote.Poses;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;
import pl.sepaok.luckvisuals.net.Sync;

import java.util.function.Consumer;

/** Neonowe kosmetyki przypięte do modelu gracza: zasłaniane przez bloki i ciało, widoczne też w podglądzie w menu. */
public final class NeonLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public static final Identifier WHITE = Identifier.fromNamespaceAndPath("luckvisuals", "white");
    private static boolean whiteReady;

    private NeonLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

    @SuppressWarnings("unchecked")
    public static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?>)
                helper.register(new NeonLayer((RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) renderer));
        });
    }

    public static void ensureWhite() {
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
        l.horn = hornColor(m.m("horn_color").index);
        l.time = (System.currentTimeMillis() % 3600000L) / 1000.0;
        return l;
    }

    /** 0 = oryginalny kolor, dalej pozycje z palety. */
    private static int hornColor(int choice) {
        return choice <= 0 || choice > Palette.NAMES.length ? -1 : Palette.rgb(choice - 1, Palette.phase());
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, AvatarRenderState state, float yRot, float xRot) {
        Module m = Modules.NEON;
        if (state.isInvisible) return;
        boolean local = SkinFx.local(state);
        Emotes.State emote = Emotes.of(state);
        if (emote != null && emote.id() == Emotes.JOINT) smoking(pose, nodes, emote.seconds());
        Sync.Remote remote = null;
        if (!local) {
            var level = Minecraft.getInstance().level;
            var entity = level == null ? null : level.getEntity(state.id);
            if (entity != null) remote = Sync.get(entity.getUUID());
            if (remote == null) return;
        } else if (!m.on()) return;
        ensureWhite();
        PlayerModel model = getParentModel();
        NeonShapes.Look main = look(false), second = look(true);
        if (remote != null) { // kolory drugiego gracza
            main.color = Palette.rgb(remote.n[6] % Palette.NAMES.length, Palette.phase());
            second.color = Palette.rgb(remote.n[7] % Palette.NAMES.length, Palette.phase());
        }
        main.walk = second.walk = Math.min(1.0, state.walkAnimationSpeed);

        if (remote != null) main.horn = second.horn = hornColor(remote.n[0] / 8 + 8 * (remote.n[2] / 4));
        int back = remote != null ? remote.n[0] % 8 : m.m("back").index, head = remote != null ? remote.n[1] : m.m("head").index,
                face = remote != null ? remote.n[2] % 4 : m.m("face").index, arms = remote != null ? remote.n[3] : m.m("arms").index,
                feet = remote != null ? remote.n[4] : m.m("feet").index, aura = remote != null ? remote.n[5] : m.m("aura").index;
        boolean headless = local && Modules.HEADLESS.on();
        if (back > 0) part(pose, nodes, model.body, p -> NeonShapes.back(p, back, main));
        if (head > 0 && !headless || head == 1 || head == 2) part(pose, nodes, model.head, p -> NeonShapes.head(p, head, second));
        if (face > 0 && !headless) part(pose, nodes, model.head, p -> NeonShapes.face(p, face, second));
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

    /** Joint w dłoni albo w ustach oraz dym. */
    private void smoking(PoseStack pose, SubmitNodeCollector nodes, double t) {
        if (t < 0.8) return; // jeszcze w kieszeni
        ensureWhite();
        PlayerModel model = getParentModel();
        var type = RenderTypes.entityTranslucentEmissive(WHITE);
        double c = Poses.puff(t), glow = c >= 0 && c < 1.8 ? Math.sin(c / 1.8 * Math.PI) : 0.15;
        boolean lips = c >= 0 && Poses.atMouth(t) > 0.9;
        double[] from = lips ? new double[]{-0.2, -2.0, -4.2} : new double[]{-1, 9.6, -1.8};
        double[] tip = lips ? new double[]{-1.3, -2.6, -9.0} : new double[]{-1, 9.6, -6.8};
        pose.pushPose();
        (lips ? model.head : model.rightArm).translateAndRotate(pose);
        nodes.submitCustomGeometry(pose, type, (entry, buffer) -> {
            JointProp.joint(entry, buffer, from, tip, glow);
            if (lips) JointProp.wisp(entry, buffer, tip, t);
        });
        pose.popPose();
        if (c >= 2.4) {
            pose.pushPose();
            model.head.translateAndRotate(pose);
            nodes.submitCustomGeometry(pose, type, (entry, buffer) -> JointProp.exhale(entry, buffer, c));
            pose.popPose();
        }
    }

    private static void part(PoseStack pose, SubmitNodeCollector nodes, ModelPart part, Consumer<NeonShapes.Pen> draw) {
        pose.pushPose();
        if (part != null) part.translateAndRotate(pose);
        // początek części w pikselach ciała, żeby efekt płynął tak samo jak na skinie
        float ox = part == null ? 0 : part.x, oy = 24 - (part == null ? 0 : part.y);
        Module fx = Modules.SKIN_FX;
        boolean on = fx.on() && fx.b("tint_cosmetics").value;
        nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(WHITE), (entry, buffer) -> draw.accept(new MeshPen(entry, buffer, ox, oy, on)));
        pose.popPose();
    }

    private record MeshPen(PoseStack.Pose pose, VertexConsumer out, float ox, float oy, boolean fx) implements NeonShapes.Pen {
        private void v(double x, double y, double z, int argb, boolean edge) {
            if (fx) {
                Module s = Modules.SKIN_FX;
                float px = (float) (x * 16) + ox, py = oy - (float) (y * 16), pz = (float) (z * 16);
                int k = (int) (px * 7) * 73 + (int) (py * 7) * 179 + (int) (pz * 7) * 283;
                argb = SkinFx.mix(s.m("style").index, px, py, pz, k, edge, argb, 1f, SkinFx.time(),
                        SkinFx.color1(), SkinFx.color2(), s.n("strength").f(), s.n("alpha").f());
            }
            out.addVertex(pose, (float) x, (float) y, (float) z).setColor(argb).setUv(0.5f, 0.5f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0f, -1f, 0f);
        }

        private void flat(double[] a, double[] b, double[] c, double[] d, int argb, boolean edge) {
            v(a[0], a[1], a[2], argb, edge); v(b[0], b[1], b[2], argb, edge);
            v(c[0], c[1], c[2], argb, edge); v(d[0], d[1], d[2], argb, edge);
        }

        private static double[] lerp(double[] a, double[] b, double t) {
            return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
        }

        @Override
        public void quad(double x1, double y1, double z1, double x2, double y2, double z2,
                         double x3, double y3, double z3, double x4, double y4, double z4, int argb) {
            double[] a = {x1, y1, z1}, b = {x2, y2, z2}, c = {x3, y3, z3}, d = {x4, y4, z4};
            int n = fx ? 5 : 1; // z efektem dzielimy na mniejsze kawałki, żeby było widać wzór
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++) {
                    double u0 = i / (double) n, u1 = (i + 1) / (double) n, w0 = j / (double) n, w1 = (j + 1) / (double) n;
                    flat(lerp(lerp(a, b, u0), lerp(d, c, u0), w0), lerp(lerp(a, b, u1), lerp(d, c, u1), w0),
                            lerp(lerp(a, b, u1), lerp(d, c, u1), w1), lerp(lerp(a, b, u0), lerp(d, c, u0), w1), argb, false);
                }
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
            int n = fx ? Math.max(1, Math.min(8, (int) Math.ceil(len / 0.09))) : 1;
            for (int i = 0; i < n; i++) {
                double[] p = lerp(new double[]{x1, y1, z1}, new double[]{x2, y2, z2}, i / (double) n);
                double[] q = lerp(new double[]{x1, y1, z1}, new double[]{x2, y2, z2}, (i + 1) / (double) n);
                for (double[] o : new double[][]{{ax, ay, az}, {bx, by, bz}})
                    flat(new double[]{p[0] - o[0], p[1] - o[1], p[2] - o[2]}, new double[]{p[0] + o[0], p[1] + o[1], p[2] + o[2]},
                            new double[]{q[0] + o[0], q[1] + o[1], q[2] + o[2]}, new double[]{q[0] - o[0], q[1] - o[1], q[2] - o[2]}, argb, true);
            }
        }
    }
}
