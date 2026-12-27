package pl.sepaok.luckvisuals.gfx;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

import java.util.Arrays;

/** Partia czworokątów z jednego atlasu, wysyłana do GUI jako JEDEN element (dużo mniej narzutu niż setki fill/blit). */
public final class Quads implements GuiElementRenderState {
    private static final Identifier ATLAS = Identifier.fromNamespaceAndPath("luckvisuals", "textures/fx/atlas.png");
    private static final float T = 1f / 256f;
    public static final int SOLID = 11, DISC = 12, SOFT = 13;

    private float[] xy = new float[8 * 16], uv = new float[4 * 16];
    private int[] col = new int[4 * 16];
    private int n;
    private Matrix3x2f pose;
    private ScreenRectangle scissor, bounds;
    private TextureSetup setup;

    /** Czworokąt: (x,y) x4 i kolor na wierzchołek; kolejność wierzchołków jest poprawiana automatycznie. */
    public void quad(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3,
                     float u0, float v0, float u1, float v1, int c0, int c1, int c2, int c3) {
        if (n * 8 >= xy.length) {
            xy = Arrays.copyOf(xy, xy.length * 2);
            uv = Arrays.copyOf(uv, uv.length * 2);
            col = Arrays.copyOf(col, col.length * 2);
        }
        float area = x0 * y1 - x1 * y0 + x1 * y2 - x2 * y1 + x2 * y3 - x3 * y2 + x3 * y0 - x0 * y3;
        int k = n * 8, j = n * 4;
        xy[k] = x0; xy[k + 1] = y0; xy[k + 4] = x2; xy[k + 5] = y2;
        col[j] = c0; col[j + 2] = c2;
        if (area <= 0) {
            xy[k + 2] = x1; xy[k + 3] = y1; xy[k + 6] = x3; xy[k + 7] = y3; col[j + 1] = c1; col[j + 3] = c3;
            uv[j] = u0; uv[j + 1] = v0; uv[j + 2] = u1; uv[j + 3] = v1;
        } else { // odwrócona orientacja: zamiana wierzchołków 1 i 3 (i osi tekstury)
            xy[k + 2] = x3; xy[k + 3] = y3; xy[k + 6] = x1; xy[k + 7] = y1; col[j + 1] = c3; col[j + 3] = c1;
            uv[j] = u0; uv[j + 1] = v0; uv[j + 2] = u1; uv[j + 3] = -v1 - 1f; // znacznik: transpozycja
        }
        n++;
    }

    private static float cellU(int cell) { return (cell % 4) * 64 * T; }
    private static float cellV(int cell) { return (cell / 4) * 64 * T; }

    /** Prostokąt z fragmentu komórki atlasu (fu/fv w zakresie 0..1), z gradientem pionowym. */
    public void rect(float x0, float y0, float x1, float y1, int cell, float fu0, float fv0, float fu1, float fv1, int top, int bottom) {
        float u = cellU(cell), v = cellV(cell), s = 63 * T, h = 0.5f * T;
        quad(x0, y0, x0, y1, x1, y1, x1, y0, u + h + fu0 * s, v + h + fv0 * s, u + h + fu1 * s, v + h + fv1 * s, top, bottom, bottom, top);
    }

    public void fill(float x0, float y0, float x1, float y1, int top, int bottom) {
        if (x1 > x0 && y1 > y0) rect(x0, y0, x1, y1, SOLID, 0.4f, 0.4f, 0.6f, 0.6f, top, bottom);
    }

    /** Czworokąt w jednolitym kolorze (dowolny kształt). */
    public void poly(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int c0, int c1, int c2, int c3) {
        float u = cellU(SOLID) + 32 * T, v = cellV(SOLID) + 32 * T;
        quad(x0, y0, x1, y1, x2, y2, x3, y3, u, v, u, v, c0, c1, c2, c3);
    }

    /** Sprite o wymiarach w x h ze środkiem w (x, y), obrócony o rot radianów. */
    public void sprite(int cell, float x, float y, float w, float h, float rot, int argb) {
        float c = rot == 0f ? 1f : (float) Math.cos(rot), s = rot == 0f ? 0f : (float) Math.sin(rot);
        float ax = c * w / 2f, ay = s * w / 2f, bx = -s * h / 2f, by = c * h / 2f;
        float u = cellU(cell), v = cellV(cell), t = 0.5f * T;
        quad(x - ax - bx, y - ay - by, x - ax + bx, y - ay + by, x + ax + bx, y + ay + by, x + ax - bx, y + ay - by,
                u + t, v + t, u + 64 * T - t, v + 64 * T - t, argb, argb, argb, argb);
    }

    /** Wysyła partię; po tym obiektu nie wolno już używać. */
    public void submit(GuiGraphics g) {
        if (n == 0) return;
        pose = new Matrix3x2f(g.pose());
        scissor = g.scissorStack.peek();
        float x0 = 1e9f, y0 = 1e9f, x1 = -1e9f, y1 = -1e9f;
        Vector2f p = new Vector2f();
        for (int i = 0; i < n * 8; i += 2) {
            pose.transformPosition(xy[i], xy[i + 1], p);
            x0 = Math.min(x0, p.x); y0 = Math.min(y0, p.y); x1 = Math.max(x1, p.x); y1 = Math.max(y1, p.y);
        }
        ScreenRectangle r = new ScreenRectangle((int) Math.floor(x0), (int) Math.floor(y0),
                (int) Math.ceil(x1 - Math.floor(x0)), (int) Math.ceil(y1 - Math.floor(y0)));
        bounds = scissor != null ? scissor.intersection(r) : r;
        if (bounds == null) return;
        AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(ATLAS);
        setup = TextureSetup.singleTexture(tex.getTextureView(), tex.getSampler());
        g.guiRenderState.submitGuiElement(this);
    }

    @Override
    public void buildVertices(VertexConsumer vc) {
        for (int i = 0; i < n; i++) {
            int k = i * 8, j = i * 4;
            float u0 = uv[j], v0 = uv[j + 1], u1 = uv[j + 2], v1 = uv[j + 3];
            boolean swapped = v1 < 0;
            if (swapped) v1 = -v1 - 1f;
            vc.addVertexWith2DPose(pose, xy[k], xy[k + 1]).setUv(u0, v0).setColor(col[j]);
            vc.addVertexWith2DPose(pose, xy[k + 2], xy[k + 3]).setUv(swapped ? u1 : u0, swapped ? v0 : v1).setColor(col[j + 1]);
            vc.addVertexWith2DPose(pose, xy[k + 4], xy[k + 5]).setUv(u1, v1).setColor(col[j + 2]);
            vc.addVertexWith2DPose(pose, xy[k + 6], xy[k + 7]).setUv(swapped ? u0 : u1, swapped ? v1 : v0).setColor(col[j + 3]);
        }
    }

    @Override public RenderPipeline pipeline() { return RenderPipelines.GUI_TEXTURED; }
    @Override public TextureSetup textureSetup() { return setup; }
    @Override public ScreenRectangle scissorArea() { return scissor; }
    @Override public ScreenRectangle bounds() { return bounds; }

    // ───────── kształty HUD ─────────
    private static int mix(int a, int b, float t) { return pl.sepaok.luckvisuals.Theme.mix(a, b, t); }

    /** Wygładzony zaokrąglony prostokąt z pionowym gradientem. */
    public void round(float x, float y, float w, float h, float r, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2f));
        if (r == 0) { fill(x, y, x + w, y + h, top, bottom); return; }
        int a = mix(top, bottom, r / h), b = mix(top, bottom, 1f - r / h);
        rect(x, y, x + r, y + r, DISC, 0f, 0f, 0.5f, 0.5f, top, a);
        rect(x + w - r, y, x + w, y + r, DISC, 0.5f, 0f, 1f, 0.5f, top, a);
        rect(x, y + h - r, x + r, y + h, DISC, 0f, 0.5f, 0.5f, 1f, b, bottom);
        rect(x + w - r, y + h - r, x + w, y + h, DISC, 0.5f, 0.5f, 1f, 1f, b, bottom);
        fill(x + r, y, x + w - r, y + r, top, a);
        fill(x, y + r, x + w, y + h - r, a, b);
        fill(x + r, y + h - r, x + w - r, y + h, b, bottom);
    }

    /** Obrys 1 px z gradientem (jaśniejsza góra, słabszy dół). */
    public void outline(float x, float y, float w, float h, float r, int top, int bottom) {
        if (w <= 1 || h <= 1) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2f));
        int a = mix(top, bottom, r / h), b = mix(top, bottom, 1f - r / h);
        fill(x + r, y, x + w - r, y + 1, top, top);
        fill(x + r, y + h - 1, x + w - r, y + h, bottom, bottom);
        fill(x, y + r, x + 1, y + h - r, a, b);
        fill(x + w - 1, y + r, x + w, y + h - r, a, b);
        if (r <= 0) return;
        float[][] corners = {{x + r, y + r, 2}, {x + w - r, y + r, 3}, {x + w - r, y + h - r, 0}, {x + r, y + h - r, 1}};
        int seg = r > 6 ? 6 : 4;
        for (float[] c : corners) {
            for (int i = 0; i < seg; i++) {
                double a0 = (c[2] + i / (double) seg) * Math.PI / 2, a1 = (c[2] + (i + 1.0) / seg) * Math.PI / 2;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float in = r - 1;
                int k0 = mix(top, bottom, Math.max(0, Math.min(1, (c[1] + s0 * r - y) / h)));
                int k1 = mix(top, bottom, Math.max(0, Math.min(1, (c[1] + s1 * r - y) / h)));
                poly(c[0] + c0 * r, c[1] + s0 * r, c[0] + c0 * in, c[1] + s0 * in,
                        c[0] + c1 * in, c[1] + s1 * in, c[0] + c1 * r, c[1] + s1 * r, k0, k0, k1, k1);
            }
        }
    }

    /** Miękki cień / poświata wokół prostokąta (9 kawałków). */
    public void soft(float x, float y, float w, float h, float r, int argb) {
        r = Math.min(r, Math.min(w, h) / 2f);
        float[] xs = {x, x + r, x + w - r, x + w}, ys = {y, y + r, y + h - r, y + h};
        float[] f = {0f, 0.5f, 0.5f, 1f};
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                if (xs[i + 1] > xs[i] && ys[j + 1] > ys[j])
                    rect(xs[i], ys[j], xs[i + 1], ys[j + 1], SOFT, f[i], f[j], i == 1 ? 0.5f : f[i] + 0.5f, j == 1 ? 0.5f : f[j] + 0.5f, argb, argb);
    }
}
