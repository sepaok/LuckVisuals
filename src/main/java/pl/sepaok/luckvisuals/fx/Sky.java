package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.SkyRenderState;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.Random;

/** Custom Sky: wschód słońca, kosmos i „glamour” z własnymi kolorami (tylko wygląd po stronie klienta). */
public final class Sky {
    private Sky() {}

    // preset: góra nieba, horyzont
    private static final int[][] PRESETS = {{0x6C8FD8, 0xFF9A5C}, {0x04050F, 0x120E2C}, {0x3B1466, 0xFF62C0}, {0x39B8FF, 0xFFD59A}};

    private static boolean active;
    private static int top, horizon;
    private static boolean degrees;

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
        // w tej wersji kąty są w radianach; jeśli jednak przyjdą w stopniach, dopasowujemy się
        if (Math.abs(state.sunAngle) > 7f) degrees = true;
        float unit = degrees ? 1f : (float) (Math.PI / 180.0);
        float sun;
        float stars;
        int glowAlpha;
        switch (preset) {
            case 1: sun = 180f; stars = 1f; glowAlpha = 0; break;        // kosmos: słońce pod horyzontem
            case 2: sun = 255f; stars = 0.9f; glowAlpha = 200; break;    // glamour
            case 3: sun = 325f; stars = 0f; glowAlpha = 90; break;       // jasny dzień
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
        float k = Modules.CUSTOM_SKY.n("fog").f();
        int mix = Fx3D.blend(top, horizon, 0.55);
        color.x += (((mix >> 16) & 255) / 255f - color.x) * k;
        color.y += (((mix >> 8) & 255) / 255f - color.y) * k;
        color.z += ((mix & 255) / 255f - color.z) * k;
    }

    // ───────── brokat na niebie (kolorowe, migoczące gwiazdki) ─────────
    private static final int MAX = 90;
    private static final double[][] DIR = new double[MAX][3];
    private static final float[] visible = new float[MAX], size = new float[MAX], phase = new float[MAX];
    private static final boolean[] open = new boolean[MAX];
    private static int cursor;

    static {
        Random r = new Random(31);
        for (int i = 0; i < MAX; i++) {
            double yaw = r.nextDouble() * Math.PI * 2, pitch = Math.asin(0.2 + r.nextDouble() * 0.75);
            DIR[i] = new double[]{Math.cos(pitch) * Math.cos(yaw), Math.sin(pitch), Math.cos(pitch) * Math.sin(yaw)};
            size[i] = 0.5f + r.nextFloat();
            phase[i] = r.nextFloat() * 6.28f;
        }
    }

    /** Rysowane w przebiegu 3D; widoczność (czy nic nie zasłania) sprawdzana po kilka gwiazdek na klatkę. */
    public static void glitter(Minecraft mc) {
        Module m = Modules.CUSTOM_SKY;
        if (!active || !m.on() || !m.b("glitter").value || mc.level == null || mc.player == null) return;
        int n = Math.min(MAX, m.n("count").i());
        Vec3 from = new Vec3(Fx3D.camX(), Fx3D.camY(), Fx3D.camZ());
        for (int k = 0; k < 4; k++) {
            cursor = (cursor + 1) % n;
            Vec3 to = from.add(DIR[cursor][0] * 160, DIR[cursor][1] * 160, DIR[cursor][2] * 160);
            open[cursor] = mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player))
                    .getType() == HitResult.Type.MISS;
        }
        double time = System.currentTimeMillis() / 700.0;
        int color = Palette.rgb(m.m("color3").index, Palette.phase());
        float step = pl.sepaok.luckvisuals.Anim.frames() / 20f;
        for (int i = 0; i < n; i++) {
            visible[i] = Math.max(0f, Math.min(1f, visible[i] + (open[i] ? step : -step)));
            if (visible[i] <= 0f) continue;
            double twinkle = 0.55 + 0.45 * Math.sin(time + phase[i]);
            double d = 100;
            Fx3D.sprite(from.x + DIR[i][0] * d, from.y + DIR[i][1] * d, from.z + DIR[i][2] * d,
                    1.3 * size[i], 0f, i % 3 == 0 ? Sprites.STAR : Sprites.ORB,
                    Fx3D.blend(color, 0xFFFFFF, i % 4 == 0 ? 0.7 : 0.2), (int) (230 * twinkle * visible[i]));
        }
    }
}
