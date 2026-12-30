package pl.sepaok.luckvisuals.fx;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.mixin.OverlayTextureAccessor;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Hit Color i Toggle Sneak (ustawiane w ticku). */
public final class MiscTweaks {
    private MiscTweaks() {}

    private static final int VANILLA = 0xB2FF0000;
    private static int applied = VANILLA;
    private static Boolean oldToggle;

    public static void tick(Minecraft mc) {
        hitColor(mc);
        if (Modules.TOGGLE_SNEAK.on()) {
            if (oldToggle == null) oldToggle = mc.options.toggleCrouch().get();
            if (!mc.options.toggleCrouch().get()) mc.options.toggleCrouch().set(true);
        } else restoreSneak(mc);
    }

    public static void restoreSneak(Minecraft mc) {
        if (oldToggle == null) return;
        mc.options.toggleCrouch().set(oldToggle);
        oldToggle = null;
        mc.options.keyShift.setDown(false);
    }

    private static void hitColor(Minecraft mc) {
        Module m = Modules.HIT_COLOR;
        int argb = VANILLA;
        if (m.on()) {
            int alpha = (int) (255 * (1 - m.n("strength").value)); // alfa = ile zostaje oryginału
            argb = (alpha << 24) | (Palette.rgb(m.m("color").index, Palette.phase()) & 0xFFFFFF);
        }
        if (argb == applied) return;
        DynamicTexture tex = ((OverlayTextureAccessor) mc.gameRenderer.overlayTexture()).luck$texture();
        NativeImage px = tex.getPixels();
        if (px == null) return;
        for (int y = 0; y < 8; y++) for (int x = 0; x < 16; x++) px.setPixel(x, y, argb);
        tex.upload();
        applied = argb;
    }
}
