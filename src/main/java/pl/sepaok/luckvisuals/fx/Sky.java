package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.state.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Custom Sky: wschód słońca, kosmos i „glamour” z własnymi kolorami (tylko wygląd po stronie klienta). */
public final class Sky {
    private Sky() {}

    // preset: góra nieba, horyzont
    private static final int[][] PRESETS = {{0x6C8FD8, 0xFF9A5C}, {0x04050F, 0x120E2C}, {0x3B1466, 0xFF62C0}, {0x39B8FF, 0xFFD59A}, {0x140903, 0x54280A}, {0x17052E, 0x56128F}, {0x020830, 0x0C3AB4}};

    private static boolean active;
    private static int top, horizon;

    private static int scale(int rgb, double k) {
        int r = (int) Math.min(255, ((rgb >> 16) & 255) * k), g = (int) Math.min(255, ((rgb >> 8) & 255) * k), b = (int) Math.min(255, (rgb & 255) * k);
        return (r << 16) | (g << 8) | b;
    }

    public static void apply(SkyRenderState state) {
        Module m = Modules.CUSTOM_SKY;
        active = m.on() && state.skybox == DimensionType.Skybox.OVERWORLD;
        if (!active) return;
        int preset = m.m("preset").index;
        top = PRESETS[preset][0];
        horizon = PRESETS[preset][1];
        if (m.b("own_colors").value) {
            top = scale(Palette.rgb(m.m("color").index, Palette.phase()), m.n("brightness").value);
            horizon = Palette.rgb(m.m("color2").index, Palette.phase());
        }
        float unit = (float) (Math.PI / 180.0); // gra trzyma kąty nieba w radianach
        float sun;
        float stars;
        int glowAlpha;
        switch (preset) {
            case 1: sun = 180f; stars = 1f; glowAlpha = 0; break;        // kosmos: słońce pod horyzontem
            case 2: sun = 255f; stars = 0.9f; glowAlpha = 200; break;    // glamour
            case 3: sun = 325f; stars = 0f; glowAlpha = 90; break;       // jasny dzień
            case 4, 5, 6: sun = 180f; stars = 0f; glowAlpha = 0; break; // całe niebo rysuje shader
            default: sun = 283f; stars = 0.15f; glowAlpha = 255;         // wschód słońca
        }
        state.sunAngle = sun * unit;
        state.moonAngle = (sun + 180f) * unit;
        state.starBrightness = (float) Math.min(1.0, stars * m.n("stars").value);
        state.rainBrightness = 1f;
        state.skyColor = 0xFF000000 | top;
        state.sunriseAndSunsetColor = (glowAlpha << 24) | horizon;
        state.shouldRenderDarkDisc = false;
    }

    public static void tintFog(Camera camera, Vector4f color) {
        if (!active || !Modules.CUSTOM_SKY.on() || color == null || camera.getFluidInCamera() != FogType.NONE) return;
        // kosmos: mgła zawsze w kolorze nieba, żeby horyzont był bez szwu
        float k = Modules.CUSTOM_SKY.m("preset").index == 1 || Modules.CUSTOM_SKY.m("preset").index >= 4 ? 1f : Modules.CUSTOM_SKY.n("fog").f();
        int mix = Fx3D.blend(top, horizon, 0.55);
        color.x += (((mix >> 16) & 255) / 255f - color.x) * k;
        color.y += (((mix >> 8) & 255) / 255f - color.y) * k;
        color.z += ((mix & 255) / 255f - color.z) * k;
    }

    private static final int[] ENERGY = {0xFFA424, 0xC85CFF, 0x4FB4FF};

    /** Kolor błyskawic / mgławic: własny z palety albo domyślny dla nowych nieb. */
    public static int energy() {
        Module m = Modules.CUSTOM_SKY;
        int preset = m.m("preset").index;
        if (preset >= 4 && !m.b("own_colors").value) return ENERGY[preset - 4];
        return Palette.rgb(m.m("color3").index, Palette.phase());
    }

    public static boolean active() { return active; }
    public static int top() { return top; }
    public static int horizon() { return horizon; }
}
