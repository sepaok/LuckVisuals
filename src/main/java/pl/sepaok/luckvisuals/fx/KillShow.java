package pl.sepaok.luckvisuals.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import pl.sepaok.luckvisuals.Sfx;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Animacje zabójstw rysowane w świecie gry (nie kiwają się przy chodzeniu, bloki je zasłaniają). */
public final class KillShow {
    private KillShow() {}

    public static final String[] NAMES = {"Coin", "UFO", "Czarna dziura", "Nagrobek", "Rozpad", "Połamanie", "Wielka pięść", "Losowo"};
    private static final double[] LIFE = {3.1, 2.0, 2.15, 4.0, 3.5, 3.5, 3.8};
    private static final Random R = new Random();

    private static int kind = -1;
    private static long start;
    private static double ax, ay, az, height, yaw;
    private static boolean yawSet, hit;
    private static int cracks, coin;
    private static String victim = "";

    private static Identifier skin;
    private static int texHeight = 64, light = 0xF000F0;
    private static boolean textured, skeleton;
    private static double bodyYaw;

    record Quad(int layer, double[] xyz, int[] argb, double[] uv) {}

    public static void clear() { kind = -1; }

    public static void start(LivingEntity e) {
        Module m = Modules.KILL_ANIM;
        int pick = m.m("style").index;
        kind = pick >= LIFE.length ? R.nextInt(LIFE.length) : pick;
        start = System.currentTimeMillis();
        coin = m.m("coin").index;
        ax = e.getX(); ay = e.getY(); az = e.getZ();
        height = e.getBbHeight();
        victim = e.getName().getString();
        hit = false;
        yawSet = false;
        cracks = 0;
        skin = null;
        textured = skeleton = false;
        light = 0xF000F0;
        bodyYaw = -Math.toRadians(e.getYRot());
        if (kind == 1) sound(SoundEvents.BEACON_ACTIVATE, 1.6f);
        if (kind == 2) sound(SoundEvents.ENDERMAN_TELEPORT, 0.5f);
        if (kind == 3) sound(SoundEvents.BELL_BLOCK, 0.6f);
    }

    private static void sound(Object s, float pitch) {
        Module m = Modules.KILL_ANIM;
        if (m.b("sound").value) Sfx.play(s, m.n("volume").f(), pitch);
    }

    private static double age() { return (System.currentTimeMillis() - start) / 1000.0; }

    private static double clamp(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    /** Czy to jest właśnie umierająca ofiara. */
    public static boolean matches(LivingEntityRenderState s) {
        if (kind < 0 || s.deathTime <= 0) return false;
        double dx = s.x - ax, dy = s.y - ay, dz = s.z - az;
        return dx * dx + dy * dy + dz * dz <= 6;
    }

    /** Zapamiętuje skin, światło i obrót ofiary dla animacji łamania. */
    public static void capture(LivingEntityRenderState s, Identifier texture) {
        if (kind < 4 || skin != null) return;
        skin = texture;
        textured = s instanceof HumanoidRenderState;
        skeleton = s instanceof SkeletonRenderState;
        light = s.lightCoords;
        bodyYaw = -Math.toRadians(s.bodyRot);
        texHeight = textured ? Minecraft.getInstance().getTextureManager().getTexture(texture).getTexture().getHeight(0) : 64;
    }

    /** Przekształca ofiarę (spłaszczenie, porwanie, wciągnięcie, zapadnięcie, ukrycie). Zawsze po pushPose. */
    public static void transform(LivingEntityRenderState s, PoseStack pose) {
        double t = age();
        pose.pushPose();
        switch (kind) {
            case 0 -> { if (t > 0.45) pose.scale(1.8f, 0.04f, 1.8f); }
            case 1 -> {
                double k = clamp((t - 0.3) / 0.7);
                pose.translate(0.0, k * k * 3.6, 0.0);
                pose.mulPose(Axis.YP.rotationDegrees((float) (k * 540)));
            }
            case 2 -> {
                double k = clamp(t / 1.1);
                pose.translate(0.0, k * k * 1.5, 0.0);
                pose.mulPose(Axis.YP.rotationDegrees((float) (k * k * 900)));
                float sc = (float) Math.max(0.001, 1 - k * k);
                pose.scale(sc, sc, sc);
            }
            case 3 -> pose.translate(0.0, -clamp(t / 0.8) * 2.1, 0.0);
            default -> pose.scale(0.001f, 0.001f, 0.001f); // rysujemy własne, łamiące się ciało
        }
    }

    private static void impact(int color, double radius) {
        hit = true;
        BlockPulse.spawn(ax, ay, az, color, radius, 1.6);
    }

    private static void events(double t, double sc) {
        if (kind == 0 && !hit && t >= 0.45) {
            impact(KillGeo.coinColor(coin), 7 * sc);
            sound(SoundEvents.ANVIL_LAND, 0.55f);
            sound(SoundEvents.GENERIC_EXPLODE, 0.7f);
        }
        if (kind == 1 && !hit && t > 0.25) impact(0x5CF0D8, 3.5 * sc);
        if (kind == 2 && !hit && t > 1.5) { impact(0xA66CFF, 5 * sc); sound(SoundEvents.GENERIC_EXPLODE, 1.5f); }
        if (kind == 3 && !hit && t > 0.85) impact(0x8FD8A8, 2.5 * sc);
        if (kind == 4 && !hit && t > 0.2) {
            impact(0xE8E0C8, 3.0 * sc);
            sound(SoundEvents.BONE_BLOCK_BREAK, 0.6f);
            sound(SoundEvents.SKELETON_HURT, 0.8f);
        }
        if (kind == 6 && !hit && t >= KillGeo.HIT) {
            impact(0x2FE08A, 3.5 * sc);
            sound(SoundEvents.GENERIC_EXPLODE, 1.3f);
            sound(SoundEvents.ANVIL_LAND, 0.6f);
        }
        if (kind == 5) {
            while (cracks < KillGeo.CRACKS.length && t > KillGeo.CRACKS[cracks]) sound(SoundEvents.BONE_BLOCK_BREAK, 0.75f + 0.08f * cracks++);
            if (!hit && t > 2.35) { impact(0xE8E0C8, 2.5 * sc); sound(SoundEvents.SKELETON_HURT, 0.7f); }
        }
    }

    public static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (kind < 0 || mc.level == null) return;
        double t = age();
        if (t > LIFE[kind] || !Modules.KILL_ANIM.on()) { kind = -1; return; }
        double sc = Modules.KILL_ANIM.n("scale").value;
        events(t, sc);

        Vec3 cam = context.worldState().cameraRenderState.pos;
        double toCamera = Math.atan2(cam.x - ax, cam.z - az);
        if (!yawSet) { yawSet = true; yaw = toCamera; } // kierunek zamrożony w chwili zabójstwa
        double turn = kind == 2 ? toCamera : kind == 4 || kind == 5 ? bodyYaw : yaw;

        List<Quad> quads = new ArrayList<>();
        KillGeo geo = new KillGeo((layer, xyz, argb, uv) -> quads.add(new Quad(layer, xyz, argb, uv)));
        switch (kind) {
            case 0 -> geo.coin(t, sc, start, coin);
            case 1 -> geo.ufo(t, sc);
            case 2 -> geo.blackHole(t, sc, Math.atan2(cam.y - (ay + KillGeo.HOLE_Y), Math.hypot(cam.x - ax, cam.z - az)), start);
            case 3 -> geo.grave(t, sc);
            default -> {
                if (skin == null && t < 0.3) return;
                KillGeo.Body body = new KillGeo.Body(height, textured && skin != null, texHeight, skeleton);
                if (kind == 4) geo.shatter(t, sc, body, start);
                else if (kind == 5) geo.snap(t, sc, body, start);
                else geo.punch(t, sc, body, bodyYaw - yaw);
            }
        }

        NeonLayer.ensureWhite();
        PoseStack pose = context.matrices() != null ? context.matrices() : new PoseStack();
        SubmitNodeCollector nodes = context.commandQueue();
        pose.pushPose();
        pose.translate(ax - cam.x, ay - cam.y, az - cam.z);
        pose.mulPose(Axis.YP.rotation((float) turn));
        submit(pose, nodes, quads, KillGeo.SOLID, RenderTypes.entityCutoutNoCull(NeonLayer.WHITE), 0xF000F0);
        submit(pose, nodes, quads, KillGeo.GLOW, RenderTypes.entityTranslucentEmissive(NeonLayer.WHITE), 0xF000F0);
        if (skin != null) submit(pose, nodes, quads, KillGeo.SKIN, RenderTypes.entityCutoutNoCull(skin), light);
        if (kind == 3 && t > 0.3) {
            text(mc.font, pose, nodes, "R.I.P.", KillGeo.graveTextY(t, sc), sc, 0.026);
            text(mc.font, pose, nodes, victim, KillGeo.graveTextY(t, sc) - 0.36 * sc, sc, Math.min(0.02, 1.05 / Math.max(1, mc.font.width(victim))));
        }
        pose.popPose();
    }

    private static void text(Font font, PoseStack pose, SubmitNodeCollector nodes, String s, double y, double sc, double size) {
        if (y < 0.2) return;
        pose.pushPose();
        pose.translate(0.0, y, 0.135 * sc);
        float k = (float) (size * sc);
        pose.scale(k, -k, k);
        nodes.submitText(pose, -font.width(s) / 2f, 0f, Component.literal(s).getVisualOrderText(), false,
                Font.DisplayMode.POLYGON_OFFSET, 0xF000F0, 0xFF15181A, 0, 0);
        pose.popPose();
    }

    static void submit(PoseStack pose, SubmitNodeCollector nodes, List<Quad> quads, int layer, RenderType type, int lightCoords) {
        if (quads.stream().noneMatch(q -> q.layer == layer)) return;
        nodes.submitCustomGeometry(pose, type, (entry, buffer) -> {
            for (Quad q : quads) if (q.layer == layer) emit(entry, buffer, q, lightCoords);
        });
    }

    private static void emit(PoseStack.Pose pose, VertexConsumer out, Quad q, int lightCoords) {
        for (int i = 0; i < 4; i++) {
            float u = q.uv == null ? 0.5f : (float) q.uv[i * 2], v = q.uv == null ? 0.5f : (float) q.uv[i * 2 + 1];
            out.addVertex(pose, (float) q.xyz[i * 3], (float) q.xyz[i * 3 + 1], (float) q.xyz[i * 3 + 2]).setColor(q.argb[i]).setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(lightCoords).setNormal(pose, 0f, 1f, 0f);
        }
    }
}
