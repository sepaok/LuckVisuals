package pl.sepaok.luckvisuals.gui;

import net.minecraft.client.gui.GuiGraphics;
import pl.sepaok.luckvisuals.gfx.Quads;
import pl.sepaok.luckvisuals.knife.KnifeGeo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Obrazek noża w menu: ten sam model co w ręce, widziany z boku. */
final class KnifeTab {
    private KnifeTab() {}

    static void draw(GuiGraphics g, int knife, int finish, int x, int y, int w, int h) {
        float tilt = knife == KnifeGeo.KARAMBIT ? 0.3f : 0.2f;
        float cos = (float) Math.cos(tilt), sin = (float) Math.sin(tilt);
        List<KnifeGeo.Tri> front = new ArrayList<>();
        float minX = 1e9f, minY = 1e9f, maxX = -1e9f, maxY = -1e9f;
        for (KnifeGeo.Tri t : KnifeGeo.get(knife, finish)) {
            for (int i = 0; i < 3; i++) {
                float px = t.v[i * 3] * cos - t.v[i * 3 + 1] * sin, py = t.v[i * 3] * sin + t.v[i * 3 + 1] * cos;
                minX = Math.min(minX, px); maxX = Math.max(maxX, px); minY = Math.min(minY, py); maxY = Math.max(maxY, py);
            }
            // tylko strona zwrócona do patrzącego i krawędzie
            if (t.v[2] + t.v[5] + t.v[8] >= -0.01f) front.add(t);
        }
        front.sort(Comparator.comparingDouble(t -> t.v[2] + t.v[5] + t.v[8]));
        float scale = Math.min(w / (maxX - minX), h / (maxY - minY));
        float ox = x + w / 2f - (minX + maxX) / 2 * scale, oy = y + h / 2f + (minY + maxY) / 2 * scale;
        Quads q = new Quads();
        float[] v = new float[6];
        int[] c = new int[3];
        for (KnifeGeo.Tri t : front) {
            float light = 0.75f + 0.35f * Math.max(0, 0.6f * t.ny + 0.72f * Math.abs(t.nz));
            for (int i = 0; i < 3; i++) {
                v[i * 2] = ox + (t.v[i * 3] * cos - t.v[i * 3 + 1] * sin) * scale;
                v[i * 2 + 1] = oy - (t.v[i * 3] * sin + t.v[i * 3 + 1] * cos) * scale;
                int k = t.c[i];
                c[i] = 0xFF000000 | Math.min(255, (int) (((k >> 16) & 255) * light)) << 16 | Math.min(255, (int) (((k >> 8) & 255) * light)) << 8
                        | Math.min(255, (int) ((k & 255) * light));
            }
            // kolejność wierzchołków w GUI musi być przeciwna do zegara (oś y w dół)
            boolean flip = (v[2] - v[0]) * (v[5] - v[1]) - (v[3] - v[1]) * (v[4] - v[0]) > 0;
            int a = flip ? 2 : 1, b = flip ? 1 : 2;
            q.poly(v[0], v[1], v[a * 2], v[a * 2 + 1], v[b * 2], v[b * 2 + 1], v[b * 2], v[b * 2 + 1], c[0], c[a], c[b], c[b]);
        }
        q.submit(g);
    }
}
