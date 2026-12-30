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

/** Motion blur: bieżąca klatka mieszana z poprzednią. */
public final class MotionBlur {
    private MotionBlur() {}

    private static RenderPipeline pipeline;
    private static GpuTexture current, history;
    private static GpuTextureView currentView, historyView;
    private static GpuBuffer settings;
    private static boolean failed, hasHistory;
    private static long last;

    public static void apply() {
        Module m = Modules.MOTION_BLUR;
        if (!m.on()) { hasHistory = false; failed = false; return; }
        if (failed) return;
        try {
            draw(m.n("strength").f());
        } catch (Exception e) {
            failed = true;
            LoggerFactory.getLogger("luckvisuals").error("Motion blur disabled", e);
        }
    }

    private static GpuTexture texture(GpuDevice device, String name, int w, int h) {
        return device.createTexture(name, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, w, h, 1, 1);
    }

    private static void draw(float strength) {
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        GpuTexture color = target.getColorTexture();
        GpuTextureView view = target.getColorTextureView();
        if (color == null || view == null) return;
        GpuDevice device = RenderSystem.getDevice();
        if (pipeline == null) {
            pipeline = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("luckvisuals", "pipeline/motionblur"))
                    .withVertexShader("core/screenquad")
                    .withFragmentShader(Identifier.fromNamespaceAndPath("luckvisuals", "post/motionblur"))
                    .withSampler("InSampler")
                    .withSampler("PrevSampler")
                    .withUniform("BlurConfig", UniformType.UNIFORM_BUFFER)
                    .build();
        }
        if (!device.precompilePipeline(pipeline).isValid()) throw new IllegalStateException("shader did not compile");
        int w = color.getWidth(0), h = color.getHeight(0);
        if (current == null || current.getWidth(0) != w || current.getHeight(0) != h) {
            if (current != null) { currentView.close(); current.close(); historyView.close(); history.close(); }
            current = texture(device, "luckvisuals blur current", w, h);
            history = texture(device, "luckvisuals blur history", w, h);
            currentView = device.createTextureView(current);
            historyView = device.createTextureView(history);
            hasHistory = false;
        }
        CommandEncoder encoder = device.createCommandEncoder();
        long now = System.nanoTime();
        double dt = (now - last) / 1e9;
        last = now;
        if (dt > 0.25) hasHistory = false; // po menu / lagu nie ciągniemy starego obrazu
        if (hasHistory) {
            if (settings == null) settings = device.createBuffer(() -> "luckvisuals blur", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            float mix = (float) Math.min(0.9, Math.pow(strength, dt * 60)); // taki sam efekt przy każdym FPS
            try (MemoryStack stack = MemoryStack.stackPush()) {
                encoder.writeToBuffer(settings.slice(), Std140Builder.onStack(stack, 16).putFloat(mix).putFloat(0f).putFloat(0f).putFloat(0f).get());
            }
            encoder.copyTextureToTexture(color, current, 0, 0, 0, 0, 0, w, h);
            try (RenderPass pass = encoder.createRenderPass(() -> "luckvisuals blur", view, OptionalInt.empty())) {
                pass.setPipeline(pipeline);
                pass.setUniform("BlurConfig", settings);
                pass.bindTexture("InSampler", currentView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                pass.bindTexture("PrevSampler", historyView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                pass.draw(0, 3);
            }
        }
        encoder.copyTextureToTexture(color, history, 0, 0, 0, 0, 0, w, h);
        hasHistory = true;
    }
}
