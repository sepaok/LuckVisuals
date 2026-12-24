package pl.sepaok.luckvisuals.lyrics;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Base64;

/** Okładka utworu: dekodowana w wątku odczytu, wysyłana do GPU w wątku renderowania. */
public final class Cover {
    private Cover() {}

    public static final int SIZE = 96;
    private static final Identifier ID = Identifier.fromNamespaceAndPath("luckvisuals", "dynamic/cover");

    private static final class Pixels { final String key; final int[] argb; Pixels(String k, int[] a) { key = k; argb = a; } }
    private static volatile Pixels pending;
    private static volatile String readyKey = "";
    private static boolean registered;

    /** Wątek odczytu: kwadratowe przycięcie od środka, skalowanie i zaokrąglone rogi. */
    static void decode(String key, String base64) {
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(base64)));
            if (img == null) return;
            int side = Math.min(img.getWidth(), img.getHeight());
            int ox = (img.getWidth() - side) / 2, oy = (img.getHeight() - side) / 2;
            int[] out = new int[SIZE * SIZE];
            double r = SIZE * 0.18;
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int x0 = ox + x * side / SIZE, x1 = Math.max(x0 + 1, ox + (x + 1) * side / SIZE);
                    int y0 = oy + y * side / SIZE, y1 = Math.max(y0 + 1, oy + (y + 1) * side / SIZE);
                    long red = 0, green = 0, blue = 0;
                    for (int sy = y0; sy < y1; sy++)
                        for (int sx = x0; sx < x1; sx++) {
                            int c = img.getRGB(sx, sy);
                            red += (c >> 16) & 255; green += (c >> 8) & 255; blue += c & 255;
                        }
                    int n = (x1 - x0) * (y1 - y0);
                    double dx = Math.max(0, Math.max(r - (x + 0.5), (x + 0.5) - (SIZE - r)));
                    double dy = Math.max(0, Math.max(r - (y + 0.5), (y + 0.5) - (SIZE - r)));
                    int a = (int) (255 * Math.max(0, Math.min(1, r - Math.sqrt(dx * dx + dy * dy) + 0.5)));
                    out[y * SIZE + x] = (a << 24) | ((int) (red / n) << 16) | ((int) (green / n) << 8) | (int) (blue / n);
                }
            }
            pending = new Pixels(key, out);
        } catch (Throwable t) {
            LoggerFactory.getLogger("luckvisuals-lyrics").warn("[cover] nie udało się odczytać okładki: {}", t.toString());
        }
    }

    /** Wątek renderowania: zwraca teksturę okładki dla utworu albo null (pokaż zastępczą ikonę). */
    public static Identifier get(String key) {
        Pixels p = pending;
        if (p != null) {
            pending = null;
            NativeImage image = new NativeImage(SIZE, SIZE, false);
            for (int y = 0; y < SIZE; y++)
                for (int x = 0; x < SIZE; x++) image.setPixel(x, y, p.argb[y * SIZE + x]);
            DynamicTexture tex = new DynamicTexture(() -> "luckvisuals cover", image);
            Minecraft.getInstance().getTextureManager().register(ID, tex); // zwalnia poprzednią
            registered = true;
            readyKey = p.key;
        }
        return registered && readyKey.equals(key) ? ID : null;
    }
}
