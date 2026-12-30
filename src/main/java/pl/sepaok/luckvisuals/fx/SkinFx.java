package pl.sepaok.luckvisuals.fx;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Efekty na całym skinie: animowana tekstura 64x64 liczona z pozycji piksela na ciele (płynne przejścia między częściami). */
public final class SkinFx {
    private SkinFx() {}

    public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("luckvisuals", "skinfx");
    private static DynamicTexture texture;
    private static long last;

    private static final float[] X = new float[4096], Y = new float[4096], Z = new float[4096];
    private static final byte[] FACE = new byte[4096]; // 0 = piksel nieużywany, 1 = ściana, 2 = krawędź

    // u, v, szerokość, wysokość, głębokość, x, y, z (w pikselach modelu)
    private static final int[][] BOXES = {
            {0, 0, 8, 8, 8, -4, 24, -4}, {16, 16, 8, 12, 4, -4, 12, -2}, {40, 16, 4, 12, 4, -8, 12, -2},
            {32, 48, 4, 12, 4, 4, 12, -2}, {0, 16, 4, 12, 4, -4, 0, -2}, {16, 48, 4, 12, 4, 0, 0, -2},
            // druga warstwa skina (czapka, kurtka, rękawy, nogawki) – te same miejsca na ciele
            {32, 0, 8, 8, 8, -4, 24, -4}, {16, 32, 8, 12, 4, -4, 12, -2}, {40, 32, 4, 12, 4, -8, 12, -2},
            {48, 48, 4, 12, 4, 4, 12, -2}, {0, 32, 4, 12, 4, -4, 0, -2}, {0, 48, 4, 12, 4, 0, 0, -2}};

    private static final int[] SKIN = new int[4096];
    private static Identifier skinId;
    private static boolean skinReady;

    static {
        for (int[] b : BOXES) {
            int u = b[0], v = b[1], w = b[2], h = b[3], d = b[4], x = b[5], y = b[6], z = b[7];
            face(u + d, v, w, d, x, y + h, z, 1, 0, 0, 0, 0, 1);
            face(u + d + w, v, w, d, x, y, z, 1, 0, 0, 0, 0, 1);
            face(u, v + d, d, h, x, y + h, z, 0, 0, 1, 0, -1, 0);
            face(u + d, v + d, w, h, x, y + h, z, 1, 0, 0, 0, -1, 0);
            face(u + d + w, v + d, d, h, x + w, y + h, z, 0, 0, 1, 0, -1, 0);
            face(u + 2 * d + w, v + d, w, h, x + w, y + h, z + d, -1, 0, 0, 0, -1, 0);
        }
    }

    private static void face(int u, int v, int w, int h, int x, int y, int z, int ax, int ay, int az, int bx, int by, int bz) {
        for (int j = 0; j < h; j++)
            for (int i = 0; i < w; i++) {
                int k = (v + j) * 64 + u + i;
                X[k] = x + ax * (i + 0.5f) + bx * (j + 0.5f);
                Y[k] = y + ay * (i + 0.5f) + by * (j + 0.5f);
                Z[k] = z + az * (i + 0.5f) + bz * (j + 0.5f);
                FACE[k] = (byte) (i == 0 || j == 0 || i == w - 1 || j == h - 1 ? 2 : 1);
            }
    }

    public static boolean local(AvatarRenderState state) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && state.id == mc.player.getId();
    }

    /** Czy tekstura jest gotowa i efekt włączony. */
    public static boolean active() { return texture != null && skinReady && Modules.SKIN_FX.on(); }

    public static int color1() { return Palette.rgb(Modules.SKIN_FX.m("color").index, Palette.phase()); }
    public static int color2() { return Palette.rgb(Modules.SKIN_FX.m("color2").index, Palette.phase()); }

    public static void tick() {
        Module m = Modules.SKIN_FX;
        if (!m.on()) return;
        long now = System.currentTimeMillis();
        if (now - last < 33) return; // 30 razy na sekundę wystarcza, 4096 pikseli to bardzo tanio
        last = now;
        if (texture == null) {
            texture = new DynamicTexture(() -> "luckvisuals skin fx", 64, 64, true);
            Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
        }
        NativeImage img = texture.getPixels();
        if (img == null) return;
        if (!loadSkin()) return; // bez oryginału nic nie podmieniamy
        float t = time();
        int style = m.m("style").index, c1 = color1(), c2 = color2();
        float alpha = m.n("alpha").f(), strength = m.n("strength").f();
        for (int k = 0; k < 4096; k++) {
            int o = SKIN[k];
            if (FACE[k] != 0 && (o >>> 24) != 0) {
                float lum = (((o >> 16) & 255) * 0.3f + ((o >> 8) & 255) * 0.6f + (o & 255) * 0.1f) / 255f;
                o = mix(style, X[k], Y[k], Z[k], k, FACE[k] == 2, o, 0.35f + 0.95f * lum, t, c1, c2, strength, alpha);
            }
            img.setPixel(k % 64, k / 64, o);
        }
        texture.upload();
    }

    /** Czas animacji efektu (z ustawioną prędkością). */
    public static float time() { return (float) ((System.currentTimeMillis() % 600000L) / 1000.0 * Modules.SKIN_FX.n("speed").value); }

    /** Kopiuje piksele twojego skina (pobranego lub domyślnego). */
    private static boolean loadSkin() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return skinReady;
        Identifier id = mc.player.getSkin().body().texturePath();
        if (id.equals(skinId) && skinReady) return true;
        skinId = id;
        skinReady = false;
        try {
            if (mc.getTextureManager().getTexture(id) instanceof DynamicTexture d && d.getPixels() != null) {
                copy(d.getPixels());
            } else {
                var res = mc.getResourceManager().getResource(id);
                if (res.isEmpty()) return false;
                try (var in = res.get().open(); NativeImage image = NativeImage.read(in)) { copy(image); }
            }
            skinReady = true;
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger("luckvisuals").warn("Cannot read skin {}", id, e);
        }
        return skinReady;
    }

    private static void copy(NativeImage image) {
        int w = image.getWidth(), h = image.getHeight();
        for (int k = 0; k < 4096; k++) SKIN[k] = image.getPixel((k % 64) * w / 64, (k / 64) * h / 64);
    }

    /** Nakłada efekt na kolor bazowy (skin albo kosmetyk); shade przenosi jasność oryginału na efekt. */
    public static int mix(int style, float x, float y, float z, int k, boolean edge, int base, float shade,
                          float t, int c1, int c2, float strength, float alpha) {
        int rgb;
        float a = 1f;
        switch (style) {
            case 1 -> { // plasma: jasne żyły
                float n = noise(x * 0.22f + t * 0.35f, y * 0.22f - t * 0.55f, z * 0.22f);
                float vein = (float) Math.pow(Math.max(0, 1 - Math.abs(n - 0.5f) * 5f), 2);
                rgb = Fx3D.shade(Fx3D.blend(c2, c1, noise(x * 0.12f, y * 0.12f + t * 0.3f, z * 0.12f)), shade);
                rgb = Fx3D.blend(rgb, 0xFFFFFF, vein * 0.85);
            }
            case 2 -> { // hologram: przesuwające się linie
                float line = 0.5f + 0.5f * (float) Math.sin(y * 1.9f - t * 5f);
                float sweep = (float) Math.pow(0.5 + 0.5 * Math.sin(y * 0.22 - t * 2.0), 8);
                rgb = Fx3D.blend(Fx3D.shade(c1, shade * (0.75f + 0.45f * line)), 0xFFFFFF, sweep * 0.7 + (edge ? 0.15 : 0));
                a = edge ? 0.95f : 0.40f + 0.40f * line + 0.2f * sweep;
            }
            case 3 -> { // kryształ: fasetki i błysk
                float facet = noise(x * 0.55f + 7, y * 0.45f, z * 0.55f);
                float glint = (float) Math.pow(0.5 + 0.5 * Math.sin((x + y) * 0.28 - t * 2.2), 12);
                rgb = Fx3D.blend(Fx3D.shade(c1, shade), 0xFFFFFF, Math.min(1, facet * 0.6 + glint));
                a = edge ? 1f : 0.65f + 0.35f * facet;
            }
            case 4 -> { // gwiazdy: przyciemnione ciało z migoczącymi punktami
                rgb = Fx3D.shade(Fx3D.blend(0x02030A, c2, 0.25 + 0.3 * noise(x * 0.15f, y * 0.15f + t * 0.1f, z * 0.15f)), shade);
                float h = hash(k * 7 + 3);
                if (h > 0.9f) rgb = Fx3D.blend(rgb, Fx3D.blend(c1, 0xFFFFFF, 0.6), Math.pow(0.5 + 0.5 * Math.sin(t * 3 + h * 90), 3));
                if (edge) rgb = Fx3D.blend(rgb, c1, 0.45);
            }
            case 5 -> { // neon: ciemniejsze ciało, świecące krawędzie
                float flow = 0.5f + 0.5f * (float) Math.sin(y * 0.2f - t * 2.5f);
                rgb = edge ? Fx3D.blend(c1, c2, flow) : Fx3D.shade(base & 0xFFFFFF, 0.3f);
            }
            default -> { // aura: płynny gradient od stóp do głowy
                float g = Math.max(0, Math.min(1, y / 32f + 0.22f * (float) Math.sin(y * 0.16f + x * 0.1f - t * 1.6f)));
                rgb = Fx3D.shade(Fx3D.blend(c1, c2, g), shade);
                rgb = Fx3D.blend(rgb, 0xFFFFFF, edge ? 0.2 : 0.08 * (0.5 + 0.5 * Math.sin(y * 0.5 - t * 3)));
            }
        }
        int out = Fx3D.blend(base & 0xFFFFFF, rgb & 0xFFFFFF, strength);
        float fa = ((base >>> 24) & 255) * (1 - strength + strength * a * alpha);
        return (Math.max(0, Math.min(255, (int) fa)) << 24) | (out & 0xFFFFFF);
    }

    private static float hash(int n) {
        n = (n << 13) ^ n;
        return ((n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff) / 2147483647f;
    }

    private static float noise(float x, float y, float z) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        float fx = x - ix, fy = y - iy, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy); fz = fz * fz * (3 - 2 * fz);
        float r = 0;
        for (int i = 0; i < 8; i++) {
            int dx = i & 1, dy = (i >> 1) & 1, dz = (i >> 2) & 1;
            float w = (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz);
            r += w * hash((ix + dx) * 73 + (iy + dy) * 179 + (iz + dz) * 283);
        }
        return r;
    }
}
