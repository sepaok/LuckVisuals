package pl.sepaok.luckvisuals.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayDeque;
import java.util.Iterator;

/** Smuga za ostrzem: pozycje ostrza zbierane z macierzy ręki (pierwsza osoba). */
public final class SwordTrail {
    private SwordTrail() {}

    private record Sample(long time, Vector3f base, Vector3f tip) {}

    private static final ArrayDeque<Sample> samples = new ArrayDeque<>();
    private static final Matrix4f ref = new Matrix4f();

    /** Poza ręki przed animacją – punkt odniesienia (bez kołysania kamery). */
    public static void reference(PoseStack pose) {
        if (Modules.SWORD_TRAIL.on()) ref.set(pose.last().pose()).invert();
    }

    public static void sample(LivingEntity entity, ItemStack stack, ItemDisplayContext context, PoseStack pose) {
        Minecraft mc = Minecraft.getInstance();
        if (!Modules.SWORD_TRAIL.on() || entity != mc.player || !context.firstPerson() || !stack.is(ItemTags.SWORDS)
                || !mc.player.swinging) return;
        float side = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND ? -1 : 1;
        Matrix4f m = new Matrix4f(ref).mul(pose.last().pose());
        // środek i czubek ostrza po przekształceniu modelu miecza w ręce
        Vector3f base = m.transformPosition(new Vector3f(side * 0.07f, 0.29f, 0.10f));
        Vector3f tip = m.transformPosition(new Vector3f(side * 0.07f, 0.60f, 0.215f));
        samples.addLast(new Sample(System.currentTimeMillis(), base, tip));
        while (samples.size() > 40) samples.removeFirst();
    }

    public static void render(Minecraft mc) {
        Module m = Modules.SWORD_TRAIL;
        if (!m.on() || !mc.options.getCameraType().isFirstPerson()) { samples.clear(); return; }
        long now = System.currentTimeMillis();
        double life = m.n("length").value;
        while (!samples.isEmpty() && now - samples.peekFirst().time > life) samples.removeFirst();
        if (samples.size() < 2) return;
        // ręka ma stałe FOV 70, świat własne – przeskalowanie, żeby smuga trafiła w ostrze
        double k = (Fx3D.screenH() / 2.0 / Math.tan(Math.toRadians(35))) / Fx3D.screenFocal();
        double[] f = Fx3D.fwd(), r = Fx3D.right(), u = Fx3D.up();
        int c1 = Palette.rgb(m.m("color").index, Palette.phase()), c2 = Palette.rgb(m.m("color2").index, Palette.phase());
        double a0 = m.n("alpha").value * 255;
        double[] a = new double[3], b = new double[3];
        Iterator<Sample> it = samples.iterator();
        Sample prev = it.next();
        while (it.hasNext()) {
            Sample s = it.next();
            if (s.time - prev.time < 120) {
                double fade = Math.max(0, 1 - (now - s.time) / life);
                for (int i = 0; i <= 4; i++) {
                    float t = i / 4f;
                    world(a, prev, t, k, f, r, u);
                    world(b, s, t, k, f, r, u);
                    Fx3D.ribbon(a[0], a[1], a[2], b[0], b[1], b[2], 0.012 + 0.02 * fade,
                            Fx3D.blend(c2, c1, t), (int) (a0 * fade * (0.35 + 0.65 * t)));
                }
            }
            prev = s;
        }
    }

    private static void world(double[] out, Sample s, float t, double k, double[] f, double[] r, double[] u) {
        double x = (s.base.x + (s.tip.x - s.base.x) * t) * k;
        double y = (s.base.y + (s.tip.y - s.base.y) * t) * k;
        double d = -(s.base.z + (s.tip.z - s.base.z) * t);
        out[0] = Fx3D.camX() + r[0] * x + u[0] * y + f[0] * d;
        out[1] = Fx3D.camY() + r[1] * x + u[1] * y + f[1] * d;
        out[2] = Fx3D.camZ() + r[2] * x + u[2] * y + f[2] * d;
    }
}
