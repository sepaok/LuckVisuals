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
import pl.sepaok.luckvisuals.net.Sync;
import net.minecraft.world.entity.Entity;

/** Emotki (widoczne tylko u ciebie): pozy modelu gracza i limuzyna. */
public final class Emotes {
    private Emotes() {}

    public static final String[] NAMES = {"Take the L", "T-Pose", "Maybach", "Twerk", "Floss", "Griddy", "Scuba", "Joint", "Orange Justice"};
    public static final int TAKE_L = 0, T_POSE = 1, CAR = 2, TWERK = 3, FLOSS = 4, GRIDDY = 5, SCUBA = 6, JOINT = 7, ORANGE = 8;

    /** Trwająca emotka jednego gracza (własna albo odebrana od innych). */
    public record State(int id, long start, double x, double y, double z, float yaw) {
        public double seconds() { return (System.currentTimeMillis() - start) / 1000.0; }
    }

    private static State own;
    private static CameraType before;

    public static State own() { return own; }

    public static void play(int id) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        stop();
        own = new State(id, System.currentTimeMillis(), p.getX(), p.getY(), p.getZ(), p.getYRot());
        if (Modules.EMOTES.b("camera").value) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }
    }

    public static void stop() {
        if (own == null) return;
        own = null;
        if (before != null) Minecraft.getInstance().options.setCameraType(before);
        before = null;
    }

    /** Ruch, skok albo obrażenia przerywają emotkę. */
    public static void tick(Minecraft mc) {
        if (own == null) return;
        LocalPlayer p = mc.player;
        if (p == null || !Modules.EMOTES.on()) { stop(); return; }
        double dx = p.getX() - own.x(), dz = p.getZ() - own.z();
        if (dx * dx + dz * dz > 0.04 || Math.abs(p.getY() - own.y()) > 0.2 || p.hurtTime > 0 || mc.options.keyAttack.isDown()) stop();
    }

    private static double smooth(double v) { v = v < 0 ? 0 : v > 1 ? 1 : v; return v * v * (3 - 2 * v); }

    /** Emotka postaci z danego stanu renderowania albo null. */
    public static State of(LivingEntityRenderState s) {
        if (!(s instanceof AvatarRenderState a)) return null;
        if (SkinFx.local(a)) return own;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        Entity e = mc.level.getEntity(a.id);
        if (e == null) return null;
        Sync.Remote r = Sync.get(e.getUUID());
        if (r == null || r.emote == null) return null;
        double dx = e.getX() - r.emote.x(), dz = e.getZ() - r.emote.z();
        return dx * dx + dz * dz < 9 ? r.emote : null;
    }

    /** Ciało stoi przodem w jedną stronę, więc kamerą można obejść postać dookoła. */
    public static void freeze(AvatarRenderState state) {
        State e = of(state);
        if (e == null) return;
        state.bodyRot = e.yaw();
        state.yRot = 0;
        state.xRot = 0;
        state.walkAnimationSpeed = 0;
    }

    private static double bounce(double t) { return Math.abs(Math.sin(t * Math.PI * 1.9)) * 0.16 * smooth((t - 1.2) / 0.3); }

    public static boolean matches(LivingEntityRenderState s) { return of(s) != null; }

    /** Przesunięcie całej postaci w świecie (podskoki, siedzenie na masce). Zawsze po pushPose. */
    public static void transform(LivingEntityRenderState s, PoseStack pose) {
        State e = of(s);
        pose.pushPose();
        if (e == null) return;
        double t = e.seconds();
        if (e.id() == TAKE_L) pose.translate(0.0, Math.abs(Math.sin(t * Math.PI * 4.4)) * 0.11, 0.0);
        if (e.id() == ORANGE) pose.translate(0.0, Math.abs(Math.sin(t * 3.0 * Math.PI)) * 0.06, 0.0);
        if (e.id() == GRIDDY) pose.translate(0.0, Math.abs(Math.sin(t * 3.2 * Math.PI)) * 0.07, 0.0);
        if (e.id() == CAR) {
            double up = smooth((t - 1.0) / 0.35);
            double hop = Math.sin(Math.PI * up) * 0.5;
            pose.translate(0.0, up * (CarGeo.HOOD - 0.56) + hop + bounce(t), 0.0);
        }
    }

    public static void pose(PlayerModel m, AvatarRenderState state) {
        State e = of(state);
        if (e == null) return;
        ModelPart[] parts = {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        float[][] v = new float[6][];
        for (int i = 0; i < 6; i++) v[i] = new float[]{parts[i].x, parts[i].y, parts[i].z, 0, 0, 0}; // od czystej postawy
        Poses.apply(e.id(), e.seconds(), v);
        for (int i = 0; i < 6; i++) {
            ModelPart p = parts[i];
            p.x = v[i][0]; p.y = v[i][1]; p.z = v[i][2];
            p.xRot = v[i][3]; p.yRot = v[i][4]; p.zRot = v[i][5];
        }
    }

    public static boolean active() { return own != null; }

    public static void renderWorld(WorldRenderContext context) {
        if (own != null) car(context, own);
        for (Sync.Remote r : Sync.all().values()) if (r.emote != null) car(context, r.emote);
    }

    private static void car(WorldRenderContext context, State e) {
        if (e.id() != CAR) return;
        double t = e.seconds();
        double arrive = 1 - smooth(t / 0.95);
        Vec3 cam = context.worldState().cameraRenderState.pos;
        double rad = Math.toRadians(e.yaw()), fx = -Math.sin(rad), fz = Math.cos(rad);
        // maska auta pod postacią, reszta za plecami; na początku auto podjeżdża od tyłu
        double back = CarGeo.FRONT - 0.3 + arrive * 14;
        double b = bounce(t);
        CarRender.draw(context, e.x() - fx * back - cam.x, e.y() - cam.y, e.z() - fz * back - cam.z, (float) -rad, b, b * 0.12);
    }
}
