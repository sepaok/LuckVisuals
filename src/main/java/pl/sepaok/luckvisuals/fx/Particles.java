package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Własne cząsteczki: symulacja w świecie, płynna (liczona co klatkę), rysowana własnymi teksturami. */
public final class Particles {
    private Particles() {}

    private static final int MAX = 600;
    private static final Random RNG = new Random();

    private static final class P {
        double x, y, z, vx, vy, vz, gravity, drag;
        float age, life, size, rot, spin;
        int sprite, rgb;
    }
    private static final List<P> list = new ArrayList<>();
    private static long last = System.nanoTime();

    public static void clear() { list.clear(); }

    /**
     * Prędkości w blokach na sekundę, rozmiar w blokach, czas życia w sekundach.
     * gravity dodatnie = spada, ujemne = unosi się; drag = tłumienie ruchu na sekundę.
     */
    public static void spawn(int sprite, int rgb, double x, double y, double z, double vx, double vy, double vz,
                             double size, double life, double gravity, double drag) {
        double k = Modules.PERFORMANCE.n("particles").value;
        if (k < 0.99 && RNG.nextDouble() > k) return;
        if (list.size() >= MAX) return;
        P p = new P();
        p.x = x; p.y = y; p.z = z; p.vx = vx; p.vy = vy; p.vz = vz; p.gravity = gravity; p.drag = drag;
        p.size = (float) (size * (0.75 + RNG.nextDouble() * 0.5));
        p.life = (float) (life * (0.75 + RNG.nextDouble() * 0.5));
        p.sprite = sprite;
        p.rgb = sprite == Sprites.PUFF ? rgb : Fx3D.blend(rgb, 0xFFFFFF, 0.3); // jaśniejsze, „świecące” kolory
        if (sprite != Sprites.PUFF) p.size *= 1.5f; // kształt ma wokół siebie poświatę
        if (sprite != Sprites.ORB && sprite != Sprites.DOT && sprite != Sprites.RING && sprite != Sprites.PUFF) {
            p.rot = (RNG.nextFloat() - 0.5f) * 1.2f; // lekkie przechylenie, serca nie stają do góry nogami
            p.spin = (RNG.nextFloat() - 0.5f) * 0.8f;
        }
        list.add(p);
    }

    public static void render(Minecraft mc) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        if (mc.isPaused()) dt = 0f;
        int keep = 0;
        for (int i = 0; i < list.size(); i++) {
            P p = list.get(i);
            p.age += dt;
            if (p.age >= p.life) continue;
            double damp = Math.max(0, 1 - p.drag * dt);
            p.vx *= damp; p.vz *= damp; p.vy = p.vy * damp - p.gravity * dt;
            p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt;
            p.rot += p.spin * dt;
            float t = p.age / p.life;
            float grow = Math.min(1f, p.age / 0.08f);            // miękkie pojawienie
            float fade = t < 0.55f ? 1f : (1f - t) / 0.45f;      // miękkie znikanie
            float size = p.size * (p.sprite == Sprites.PUFF ? 1f + t : grow * (1f - 0.35f * t));
            Fx3D.sprite(p.x, p.y, p.z, size, p.rot, p.sprite, p.rgb, (int) (255 * fade));
            list.set(keep++, p);
        }
        while (list.size() > keep) list.remove(list.size() - 1);
    }
}
