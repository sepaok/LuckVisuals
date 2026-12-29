package pl.sepaok.luckvisuals.camera;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

/** Style machania ręką w pierwszej osobie. Dla s = 0 i s = 1 ręka jest w pozycji wyjściowej. */
public final class SwingAnim {
    private SwingAnim() {}

    public static final String[] NAMES = {"Up & down", "Gentle", "Smooth", "No rotation", "Cut", "Thrust", "Fan",
            "Long swing", "Hammer", "Drill", "Spring", "Sweep"};

    /** side: +1 prawa ręka, -1 lewa. */
    public static void apply(int style, PoseStack pose, float s, int side, float k) {
        float a = sin(s * (float) Math.PI), r = sin((float) Math.sqrt(s) * (float) Math.PI), env = Math.min(1f, a * 2);
        switch (style) {
            case 0 -> rot(pose, -75 * a * k, 0, 0);
            case 1 -> { pose.translate(0, -0.1f * a * k, 0); rot(pose, -30 * a * k, 0, side * 8 * a * k); }
            case 2 -> { float e = a * a * k; pose.translate(-side * 0.15f * e, 0, 0); rot(pose, -55 * e, -side * 30 * e, 0); }
            case 3 -> pose.translate(-side * 0.25f * r * k, 0.12f * sin((float) Math.sqrt(s) * (float) Math.PI * 2) * k, -0.28f * a * k);
            case 4 -> { pose.translate(-side * 0.35f * r * k, 0.1f * a * k, -0.1f * a * k); rot(pose, -60 * r * k, side * 35 * r * k, side * 55 * r * k); }
            case 5 -> { pose.translate(-side * 0.22f * a * k, 0.08f * a * k, -0.6f * a * k); rot(pose, -75 * env * k, 0, 0); }
            case 6 -> { rot(pose, -25 * a * k, 0, side * 75 * sin(s * (float) Math.PI * 2) * k); }
            case 7 -> { pose.translate(-side * 0.45f * a * k, 0, -0.15f * a * k); rot(pose, -80 * r * k, side * 80 * sin(s * (float) Math.PI * 2) * k, 0); }
            case 8 -> { // zamach do tyłu i uderzenie
                float x = s < 0.3f ? 40 * smooth(s / 0.3f) : s < 0.6f ? 40 - 135 * smooth((s - 0.3f) / 0.3f) : -95 * (1 - smooth((s - 0.6f) / 0.4f));
                pose.translate(0, 0.12f * a * k, -0.15f * a * k);
                rot(pose, x * k, 0, 0);
            }
            case 9 -> { // wiertło: kręci się wokół ostrza
                pose.translate(-side * 0.15f * env, 0, -0.45f * a * k);
                rot(pose, -70 * env * k, 0, 0);
                pose.mulPose(Axis.YP.rotationDegrees(side * 720 * smooth(s)));
            }
            case 10 -> { float d = sin(s * (float) Math.PI * 3) * (1 - s) * k; pose.translate(0, 0.18f * d, -0.2f * d); rot(pose, -70 * d, 0, 0); }
            default -> { // szerokie cięcie w poziomie
                float side2 = (float) Math.cos(s * Math.PI) * side;
                pose.translate(side2 * 0.3f * env * k, 0.05f * env, -0.2f * a * k);
                rot(pose, -80 * env * k, 0, side2 * 70 * env * k);
            }
        }
    }

    private static void rot(PoseStack pose, float x, float y, float z) {
        pose.mulPose(Axis.YP.rotationDegrees(y));
        pose.mulPose(Axis.ZP.rotationDegrees(z));
        pose.mulPose(Axis.XP.rotationDegrees(x));
    }

    private static float sin(float v) { return (float) Math.sin(v); }

    private static float smooth(float v) { v = v < 0 ? 0 : v > 1 ? 1 : v; return v * v * (3 - 2 * v); }
}
