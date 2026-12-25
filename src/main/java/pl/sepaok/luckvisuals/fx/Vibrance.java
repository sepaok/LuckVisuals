package pl.sepaok.luckvisuals.fx;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryStack;
import org.slf4j.LoggerFactory;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.OptionalInt;

/** Przebieg post-process: vibrance i nasycenie (OKLab) po narysowaniu świata, przed HUD. */
public final class Vibrance {
    private Vibrance() {}

    private static RenderPipeline pipeline;
    private static GpuTexture copy;
    private static GpuTextureView copyView;
    private static GpuBuffer settings;
    private static float lastV = -1, lastS = -1, lastP = -1;
    private static boolean failed, wasOn;

    public static void apply() {
        Module m = Modules.VIBRANCE;
        if (!m.on()) { wasOn = false; return; }
        if (!wasOn) { wasOn = true; failed = false; } // ponowne włączenie = nowa próba po błędzie
        float v = m.n("vibrance").f(), s = m.n("saturation").f(), p = m.b("protect").value ? 1f : 0f;
        if (failed || (Math.abs(v - 1f) < 0.001f && Math.abs(s - 1f) < 0.001f)) return; // neutralnie = zero kosztu
        try {
            draw(v, s, p);
        } catch (Exception e) {
            failed = true;
            LoggerFactory.getLogger("luckvisuals").error("Vibrance pass disabled", e);
        }
    }

    private static void draw(float v, float s, float p) {
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        GpuTexture color = target.getColorTexture();
        GpuTextureView view = target.getColorTextureView();
        if (color == null || view == null) return;
        GpuDevice device = RenderSystem.getDevice();
        if (pipeline == null) {
            pipeline = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("luckvisuals", "pipeline/vibrance"))
                    .withVertexShader("core/screenquad")
                    .withFragmentShader(Identifier.fromNamespaceAndPath("luckvisuals", "post/vibrance"))
                    .withSampler("InSampler")
                    .withUniform("VibranceConfig", UniformType.UNIFORM_BUFFER)
                    .build();
        }
        if (!device.precompilePipeline(pipeline).isValid()) throw new IllegalStateException("shader did not compile");
        int w = color.getWidth(0), h = color.getHeight(0);
        if (copy == null || copy.getWidth(0) != w || copy.getHeight(0) != h) {
            if (copy != null) { copyView.close(); copy.close(); }
            copy = device.createTexture("luckvisuals vibrance copy",
                    GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, w, h, 1, 1);
            copyView = device.createTextureView(copy);
        }
        CommandEncoder encoder = device.createCommandEncoder();
        if (settings == null) settings = device.createBuffer(() -> "luckvisuals vibrance", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
        if (v != lastV || s != lastS || p != lastP) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                encoder.writeToBuffer(settings.slice(), Std140Builder.onStack(stack, 16).putFloat(v).putFloat(s).putFloat(p).putFloat(0f).get());
            }
            lastV = v; lastS = s; lastP = p;
        }
        encoder.copyTextureToTexture(color, copy, 0, 0, 0, 0, 0, w, h);
        try (RenderPass pass = encoder.createRenderPass(() -> "luckvisuals vibrance", view, OptionalInt.empty())) {
            pass.setPipeline(pipeline);
            pass.setUniform("VibranceConfig", settings);
            pass.bindTexture("InSampler", copyView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.draw(0, 3);
        }
    }
}
