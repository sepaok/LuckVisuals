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
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.system.MemoryStack;
import org.slf4j.LoggerFactory;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.OptionalInt;

/** Gwiazdy, mgławice, planety i spadające gwiazdy rysowane shaderem tylko na pikselach nieba. */
public final class SkyPass {
    private SkyPass() {}

    private static RenderPipeline pipeline;
    private static GpuBuffer config;
    private static GpuTexture copy;
    private static GpuTextureView copyView;
    private static final long START = System.nanoTime();
    private static boolean failed, wasOn;

    public static void apply() {
        Module m = Modules.CUSTOM_SKY;
        if (!m.on()) { wasOn = false; return; }
        if (!wasOn) { wasOn = true; failed = false; }
        Minecraft mc = Minecraft.getInstance();
        Camera cam = mc.gameRenderer.getMainCamera();
        if (failed || !Sky.active() || cam.getFluidInCamera() != FogType.NONE) return;
        try {
            draw(mc, cam, m);
        } catch (Exception e) {
            failed = true;
            LoggerFactory.getLogger("luckvisuals").error("Sky pass disabled", e);
        }
    }

    private static void draw(Minecraft mc, Camera cam, Module m) {
        RenderTarget target = mc.getMainRenderTarget();
        GpuTextureView color = target.getColorTextureView(), depth = target.getDepthTextureView();
        if (color == null || depth == null) return;
        GpuDevice device = RenderSystem.getDevice();
        if (pipeline == null) {
            pipeline = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("luckvisuals", "pipeline/sky"))
                    .withVertexShader("core/screenquad")
                    .withFragmentShader(Identifier.fromNamespaceAndPath("luckvisuals", "post/sky"))
                    .withSampler("DepthSampler")
                    .withSampler("SceneSampler")
                    .withUniform("SkyConfig", UniformType.UNIFORM_BUFFER)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .build();
        }
        if (!device.precompilePipeline(pipeline).isValid()) throw new IllegalStateException("shader did not compile");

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
        // kopia obrazu świata: z niej podłoga bierze odbicia bloków i graczy
        if (copy == null || copy.getWidth(0) != w || copy.getHeight(0) != h) {
            if (copy != null) { copyView.close(); copy.close(); }
            copy = device.createTexture("luckvisuals sky copy", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, w, h, 1, 1);
            copyView = device.createTextureView(copy);
        }
        if (m.n("reflect").value > 0) encoder.copyTextureToTexture(color.texture(), copy, 0, 0, 0, 0, 0, w, h);
        if (config == null) config = device.createBuffer(() -> "luckvisuals sky", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 128L);
        int top = Sky.top(), hor = Sky.horizon(), accent = Sky.energy();
        float time = (float) (((System.nanoTime() - START) / 1e9) % 3600.0);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            Std140Builder b = Std140Builder.onStack(stack, 128);
            b.putVec4((float) rx, 0f, (float) rz, (float) (ty * w / h));
            b.putVec4((float) ux, (float) uy, (float) uz, (float) ty);
            b.putVec4((float) fx, (float) fy, (float) fz, time);
            b.putVec4(red(top), green(top), blue(top), m.m("preset").index);
            b.putVec4(red(hor), green(hor), blue(hor), m.n("stars").f());
            b.putVec4(red(accent), green(accent), blue(accent), m.b("planets").value ? 1f : 0f);
            b.putVec4(m.n("nebula").f(), m.b("meteors").value ? 1f : 0f, m.n("planet_size").f(), (float) (2.0 * ty / h));
            b.putVec4((float) (c.x % 512.0), (float) c.y, (float) (c.z % 512.0), m.n("reflect").f());
            encoder.writeToBuffer(config.slice(), b.get());
        }
        try (RenderPass pass = encoder.createRenderPass(() -> "luckvisuals sky", color, OptionalInt.empty())) {
            pass.setPipeline(pipeline);
            pass.setUniform("SkyConfig", config);
            pass.bindTexture("DepthSampler", depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.bindTexture("SceneSampler", copyView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.draw(0, 3);
        }
    }

    private static float red(int c) { return ((c >> 16) & 255) / 255f; }
    private static float green(int c) { return ((c >> 8) & 255) / 255f; }
    private static float blue(int c) { return (c & 255) / 255f; }
}
