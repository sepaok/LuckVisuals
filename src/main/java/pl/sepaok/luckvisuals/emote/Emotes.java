package pl.sepaok.luckvisuals.emote;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.Vec3;
import pl.sepaok.luckvisuals.fx.CarGeo;
import pl.sepaok.luckvisuals.fx.CarRender;
import pl.sepaok.luckvisuals.fx.SkinFx;
import pl.sepaok.luckvisuals.module.Modules;

/** Emotki (widoczne tylko u ciebie): pozy modelu gracza i limuzyna. */
public final class Emotes {
    private Emotes() {}

    public static final String[] NAMES = {"Take the L", "T-Pose", "Maybach", "Twerk"};
    public static final int TAKE_L = 0, T_POSE = 1, CAR = 2, TWERK = 3;

    private static int current = -1;
    private static long start;
    private static double sx, sy, sz;
    private static float yaw;
    private static CameraType before;

    public static int current() { return current; }

    public static void play(int id) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        stop();
        current = id;
        start = System.currentTimeMillis();
        sx = p.getX(); sy = p.getY(); sz = p.getZ();
        yaw = p.getYRot();
        if (Modules.EMOTES.b("camera").value) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }
    }

    public static void stop() {
        if (current < 0) return;
        current = -1;
        if (before != null) Minecraft.getInstance().options.setCameraType(before);
        before = null;
    }

    /** Ruch, skok albo obrażenia przerywają emotkę. */
    public static void tick(Minecraft mc) {
        if (current < 0) return;
        LocalPlayer p = mc.player;
        if (p == null || !Modules.EMOTES.on()) { stop(); return; }
        double dx = p.getX() - sx, dz = p.getZ() - sz;
        if (dx * dx + dz * dz > 0.04 || Math.abs(p.getY() - sy) > 0.2 || p.hurtTime > 0 || mc.options.keyAttack.isDown()) stop();
    }

    private static double time() { return (System.currentTimeMillis() - start) / 1000.0; }

    private static double smooth(double v) { v = v < 0 ? 0 : v > 1 ? 1 : v; return v * v * (3 - 2 * v); }

    private static boolean mine(LivingEntityRenderState s) {
        return current >= 0 && s instanceof AvatarRenderState a && SkinFx.local(a);
    }

    /** Ciało stoi przodem w jedną stronę, więc kamerą można obejść postać dookoła. */
    public static void freeze(AvatarRenderState state) {
        if (!mine(state)) return;
        state.bodyRot = yaw;
        state.yRot = 0;
        state.xRot = 0;
        state.walkAnimationSpeed = 0;
    }

    private static double bounce(double t) { return Math.abs(Math.sin(t * Math.PI * 1.9)) * 0.16 * smooth((t - 1.2) / 0.3); }

    /** Przesunięcie całej postaci w świecie (podskoki, siedzenie na masce). Wywoływane po pushPose. */
    public static boolean matches(LivingEntityRenderState s) { return mine(s); }

    public static void transform(LivingEntityRenderState s, PoseStack pose) {
        double t = time();
        pose.pushPose();
        if (current == TAKE_L) pose.translate(0.0, Math.abs(Math.sin(t * Math.PI * 4.4)) * 0.11, 0.0);
        if (current == CAR) {
            double up = smooth((t - 1.0) / 0.35);
            double hop = Math.sin(Math.PI * up) * 0.5;
            pose.translate(0.0, up * (CarGeo.HOOD - 0.56) + hop + bounce(t), 0.0);
        }
    }

    public static void pose(PlayerModel m, AvatarRenderState state) {
        if (!mine(state)) return;
        double t = time();
        // zaczynamy od czystej postawy
        for (var part : new net.minecraft.client.model.geom.ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) {
            part.xRot = 0; part.yRot = 0; part.zRot = 0;
        }
        switch (current) {
            case TAKE_L -> {
                double p = t * 2.2 * 2, k = Math.sin((p % 1.0) * Math.PI);
                boolean right = ((int) p) % 2 == 0;
                // prawa dłoń z "L" przy czole, lewa macha w dole
                m.rightArm.xRot = -2.55f; m.rightArm.yRot = -0.55f; m.rightArm.zRot = -0.25f;
                m.leftArm.xRot = (float) (-0.35 - 0.5 * k); m.leftArm.zRot = (float) (right ? -0.9 * k - 0.15 : 0.35 * k - 0.15);
                if (right) { m.rightLeg.zRot = (float) (0.85 * k); m.rightLeg.xRot = (float) (-0.45 * k); m.leftLeg.xRot = (float) (0.12 * k); }
                else { m.leftLeg.zRot = (float) (-0.85 * k); m.leftLeg.xRot = (float) (-0.45 * k); m.rightLeg.xRot = (float) (0.12 * k); }
                m.body.yRot = (float) ((right ? -1 : 1) * 0.18 * k);
                m.head.zRot = (float) ((right ? 1 : -1) * 0.14 * k);
            }
            case T_POSE -> {
                float a = (float) (smooth(t / 0.25) * Math.PI / 2);
                m.rightArm.zRot = a;
                m.leftArm.zRot = -a;
            }
            case CAR -> {
                double up = smooth((t - 1.0) / 0.35);
                m.rightLeg.xRot = (float) (-1.42 * up); m.leftLeg.xRot = (float) (-1.42 * up);
                m.rightLeg.yRot = (float) (0.22 * up); m.leftLeg.yRot = (float) (-0.22 * up);
                double b = Math.sin(t * Math.PI * 3.8);
                // lewa ręka podpiera się o maskę, prawa uniesiona przy twarzy (pokazuje zegarek)
                m.leftArm.xRot = (float) (0.45 * up); m.leftArm.zRot = (float) (-0.3 * up);
                m.rightArm.xRot = (float) ((-1.9 + 0.12 * b) * up); m.rightArm.yRot = (float) (-0.85 * up);
                m.head.xRot = (float) (0.1 * b * up); m.head.zRot = (float) (-0.08 * up);
            }
            case TWERK -> {
                double in = smooth(t / 0.3), wob = Math.sin(t * Math.PI * 2 * 3.6);
                double bend = (0.62 + 0.22 * wob) * in;
                float hipZ = (float) (12 * Math.sin(bend)), hipY = (float) (12 * Math.cos(bend));
                double legX = -Math.asin(Math.min(0.95, hipZ / 12.0));
                float drop = (float) (24 - (hipY + 12 * Math.cos(legX) * Math.cos(0.3 * in)));
                m.body.xRot = (float) bend; m.body.y += drop;
                m.body.yRot = (float) (Math.sin(t * Math.PI * 3.6) * 0.1 * in);
                for (var leg : new net.minecraft.client.model.geom.ModelPart[]{m.rightLeg, m.leftLeg}) {
                    leg.y += hipY + drop - 12; leg.z += hipZ; leg.xRot = (float) legX;
                }
                m.rightLeg.zRot = (float) (0.3 * in); m.leftLeg.zRot = (float) (-0.3 * in);
                for (var arm : new net.minecraft.client.model.geom.ModelPart[]{m.rightArm, m.leftArm}) {
                    arm.y += drop; arm.z += (float) (2 * Math.sin(bend)); arm.xRot = (float) (-0.55 * in);
                }
                m.head.y += drop; m.head.yRot = (float) (0.65 * in); m.head.xRot = (float) (-0.1 * in);
            }
        }
    }

    public static void renderWorld(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (current != CAR || mc.player == null) return;
        double t = time();
        double arrive = 1 - smooth(t / 0.95);
        Vec3 cam = context.worldState().cameraRenderState.pos;
        double rad = Math.toRadians(yaw), fx = -Math.sin(rad), fz = Math.cos(rad);
        // maska auta pod postacią, reszta za plecami; na początku auto podjeżdża od tyłu
        double back = CarGeo.FRONT - 0.3 + arrive * 14;
        double b = bounce(t);
        CarRender.draw(context, sx - fx * back - cam.x, sy - cam.y, sz - fz * back - cam.z, (float) -rad, b, b * 0.12);
    }
}
