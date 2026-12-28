package pl.sepaok.luckvisuals.fx;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.system.MemoryStack;
import org.slf4j.LoggerFactory;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/** Podświetlanie bloków dookoła (po skoku i przy uderzeniach z animacji zabójstw), liczone z bufora głębi. */
public final class BlockPulse {
    private BlockPulse() {}

    private record Wave(double x, double y, double z, long start, long life, int color, float radius) {}

    private static final List<Wave> waves = new ArrayList<>();
    private static RenderPipeline pipeline;
    private static GpuBuffer config;
    private static boolean failed;

    public static void spawn(double x, double y, double z, int color, double radius, double seconds) {
        waves.add(new Wave(x, y, z, System.currentTimeMillis(), (long) (seconds * 1000), color, (float) radius));
        if (waves.size() > 4) waves.remove(0);
    }

    public static void clear() { waves.clear(); }

    public static void apply() {
        if (waves.isEmpty()) return;
        long now = System.currentTimeMillis();
        waves.removeIf(w -> now - w.start >= w.life);
        if (failed || waves.isEmpty()) return;
        try {
            draw(Minecraft.getInstance(), now);
        } catch (Exception e) {
            failed = true;
            LoggerFactory.getLogger("luckvisuals").error("Block pulse disabled", e);
        }
    }

    private static void draw(Minecraft mc, long now) {
        RenderTarget target = mc.getMainRenderTarget();
        GpuTextureView color = target.getColorTextureView(), depth = target.getDepthTextureView();
        if (color == null || depth == null) return;
        GpuDevice device = RenderSystem.getDevice();
        if (pipeline == null) {
            pipeline = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("luckvisuals", "pipeline/blockpulse"))
                    .withVertexShader("core/screenquad")
                    .withFragmentShader(Identifier.fromNamespaceAndPath("luckvisuals", "post/blockpulse"))
                    .withSampler("DepthSampler")
                    .withUniform("PulseConfig", UniformType.UNIFORM_BUFFER)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .build();
        }
        if (!device.precompilePipeline(pipeline).isValid()) throw new IllegalStateException("shader did not compile");

        Camera cam = mc.gameRenderer.getMainCamera();
        double yaw = Math.toRadians(cam.yRot()), pitch = Math.toRadians(cam.xRot());
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
        int w = color.texture().getWidth(0), h = color.texture().getHeight(0);
        double ty = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        Vec3 c = cam.position();
        Vec3 ndc = mc.gameRenderer.projectPointToScreen(new Vec3(c.x + fx * 10 + ux, c.y + fy * 10 + uy, c.z + fz * 10 + uz));
        double cot = ndc.y * 10.0;
        if (cot > 0.15 && cot < 40.0) ty = 1.0 / cot;

        CommandEncoder encoder = device.createCommandEncoder();
        if (config == null) config = device.createBuffer(() -> "luckvisuals pulse", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 192L);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            Std140Builder b = Std140Builder.onStack(stack, 192);
            b.putVec4((float) rx, 0f, (float) rz, (float) (ty * w / h));
            b.putVec4((float) ux, (float) uy, (float) uz, (float) ty);
            b.putVec4((float) fx, (float) fy, (float) fz, (now % 100000L) / 1000f);
            b.putVec4(wrap(c.x), (float) c.y, wrap(c.z), Modules.JUMP_BLOCKS.m("style").index);
            for (int i = 0; i < 4; i++) {
                if (i < waves.size()) {
                    Wave wv = waves.get(i);
                    b.putVec4((float) (wv.x - c.x), (float) (wv.y - c.y), (float) (wv.z - c.z), (now - wv.start) / (float) wv.life);
                } else b.putVec4(0f, 0f, 0f, 1f);
            }
            for (int i = 0; i < 4; i++) {
                if (i < waves.size()) {
                    Wave wv = waves.get(i);
                    b.putVec4(((wv.color >> 16) & 255) / 255f, ((wv.color >> 8) & 255) / 255f, (wv.color & 255) / 255f, wv.radius);
                } else b.putVec4(0f, 0f, 0f, 0f);
            }
            encoder.writeToBuffer(config.slice(), b.get());
        }
        try (RenderPass pass = encoder.createRenderPass(() -> "luckvisuals pulse", color, OptionalInt.empty())) {
            pass.setPipeline(pipeline);
            pass.setUniform("PulseConfig", config);
            pass.bindTexture("DepthSampler", depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.draw(0, 3);
        }
    }

    // zawijamy co 1024 bloki: dokładność float zostaje, a siatka bloków się nie przesuwa
    private static float wrap(double v) { return (float) (v - Math.floor(v / 1024.0) * 1024.0); }
}
