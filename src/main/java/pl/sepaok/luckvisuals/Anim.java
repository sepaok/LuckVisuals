package pl.sepaok.luckvisuals;

/** Animacje niezależne od FPS: czas klatki liczony raz na klatkę. */
public final class Anim {
    private Anim() {}

    private static long last = System.nanoTime();
    private static float frames = 1f; // długość klatki w "klatkach przy 60 FPS"

    public static void tick() {
        long now = System.nanoTime();
        frames = Math.min(6f, (now - last) / 16_666_667f);
        last = now;
    }

    public static float frames() { return frames; }

    /** Współczynnik dociągania: k to krok na klatkę przy 60 FPS. */
    public static float k(float k) {
        return 1f - (float) Math.pow(1f - k, frames);
    }

    public static float easeOutBack(float t) {
        float u = t - 1f;
        return 1f + 2.4f * u * u * u + 1.4f * u * u;
    }
}
