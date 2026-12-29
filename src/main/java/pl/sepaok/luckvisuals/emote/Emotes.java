package pl.sepaok.luckvisuals.emote;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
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

    public static final String[] NAMES = {"Take the L", "T-Pose", "Maybach", "Twerk", "Floss", "Griddy", "Scuba", "Joint"};
    public static final int TAKE_L = 0, T_POSE = 1, CAR = 2, TWERK = 3, FLOSS = 4, GRIDDY = 5, SCUBA = 6, JOINT = 7;

    private static int current = -1;
    private static long start;
    private static double sx, sy, sz;
    private static float yaw;
    private static CameraType before;

    public static int current() { return current; }

    public static double seconds() { return time(); }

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
        if (current == GRIDDY) pose.translate(0.0, Math.abs(Math.sin(t * 3.2 * Math.PI)) * 0.07, 0.0);
        if (current == CAR) {
            double up = smooth((t - 1.0) / 0.35);
            double hop = Math.sin(Math.PI * up) * 0.5;
            pose.translate(0.0, up * (CarGeo.HOOD - 0.56) + hop + bounce(t), 0.0);
        }
    }

    public static void pose(PlayerModel m, AvatarRenderState state) {
        if (!mine(state)) return;
        ModelPart[] parts = {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        float[][] v = new float[6][];
        for (int i = 0; i < 6; i++) v[i] = new float[]{parts[i].x, parts[i].y, parts[i].z, 0, 0, 0}; // od czystej postawy
        Poses.apply(current, time(), v);
        for (int i = 0; i < 6; i++) {
            ModelPart p = parts[i];
            p.x = v[i][0]; p.y = v[i][1]; p.z = v[i][2];
            p.xRot = v[i][3]; p.yRot = v[i][4]; p.zRot = v[i][5];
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
