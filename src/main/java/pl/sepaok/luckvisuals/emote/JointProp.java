package pl.sepaok.luckvisuals.emote;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Joint i dym; współrzędne w pikselach modelu (y w dół, przód w stronę -z). */
public final class JointProp {
    private JointProp() {}

    private static final int[][] FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};

    private static void box(PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, double hx, double hy, double hz, int argb) {
        for (int[] f : FACES)
            for (int i : f)
                out.addVertex(pose, (float) ((x + ((i & 4) == 0 ? -hx : hx)) / 16), (float) ((y + ((i & 2) == 0 ? -hy : hy)) / 16),
                                (float) ((z + ((i & 1) == 0 ? -hz : hz)) / 16))
                        .setColor(argb).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0f, -1f, 0f);
    }

    /** Skręt od punktu a (przy ustach) do b (żar). */
    public static void joint(PoseStack.Pose pose, VertexConsumer out, double[] a, double[] b, double glow) {
        int n = 9;
        for (int i = 0; i < n; i++) {
            double k = i / (double) (n - 1), r = 0.28 + 0.2 * k;
            int color = i < 2 ? 0xFFC9A46A : i % 3 == 0 ? 0xFFDAD3C0 : 0xFFF2EEE2;
            if (i == n - 1) color = 0xFF000000 | 0xFF0000 | ((int) (70 + 130 * glow) << 8) | 20;
            box(pose, out, a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k, r, r, r, color);
        }
    }

    private static int smoke(double alpha) { return ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | 0xD9DEDD; }

    /** Cienka smużka znad żaru. */
    public static void wisp(PoseStack.Pose pose, VertexConsumer out, double[] tip, double t) {
        for (int i = 0; i < 9; i++) {
            double p = (t * 0.6 + i / 9.0) % 1.0, s = 0.25 + 0.9 * p;
            box(pose, out, tip[0] + Math.sin(p * 7 + i) * 1.4 * p, tip[1] - 11 * p, tip[2] + Math.cos(p * 5 + i) * 1.1 * p, s, s, s, smoke(0.4 * (1 - p)));
        }
    }

    /** Chmura wypuszczana z ust; c = czas w cyklu palenia. */
    public static void exhale(PoseStack.Pose pose, VertexConsumer out, double c) {
        for (int i = 0; i < 22; i++) {
            double e = c - 2.45 - i * 0.055;
            if (e <= 0 || e >= 1.8) continue;
            double s = 0.5 + 1.9 * e, spread = Math.sin(i * 12.9);
            box(pose, out, spread * 2.6 * e, -2 - 2.2 * e * e + Math.cos(i * 7.7) * 1.3 * e, -4.6 - 11 * (1 - Math.exp(-1.8 * e)),
                    s, s, s, smoke(0.34 * (1 - e / 1.8)));
        }
    }
}
