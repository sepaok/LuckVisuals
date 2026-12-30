package pl.sepaok.luckvisuals.gui;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.sepaok.luckvisuals.Theme;
import pl.sepaok.luckvisuals.emote.Emotes;
import pl.sepaok.luckvisuals.gfx.Quads;

/** Koło emotek: przytrzymaj klawisz, najedź i puść (albo kliknij). */
public class EmoteWheel extends Screen {
    private final KeyMapping key;
    private final long opened = System.currentTimeMillis();
    private int hover = -1;

    public EmoteWheel(KeyMapping key) { super(Component.literal("Emotki")); this.key = key; }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0x40000000); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        int n = Emotes.NAMES.length, cx = width / 2, cy = height / 2;
        float open = Math.min(1f, (System.currentTimeMillis() - opened) / 140f);
        float r1 = Math.min(110, Math.min(width, height) * 0.38f) * (0.85f + 0.15f * open), r0 = r1 * 0.52f;
        double dx = mx - cx, dy = my - cy, step = Math.PI * 2 / n;
        hover = -1;
        if (dx * dx + dy * dy > r0 * r0 * 0.45) {
            double a = Math.atan2(dx, -dy);
            hover = Math.floorMod((int) Math.round(a / step), n);
        }
        Quads q = new Quads();
        for (int i = 0; i < n; i++) {
            float out = i == hover ? r1 + 6 : r1;
            int c = i == hover ? 0xF0000000 | Theme.accentRgb() : 0xD81B2026;
            for (int s = 0; s < 16; s++) {
                double a = i * step - step / 2 + 0.012 + (step - 0.024) * s / 16, b = i * step - step / 2 + 0.012 + (step - 0.024) * (s + 1) / 16;
                q.poly(cx + (float) Math.sin(a) * r0, cy - (float) Math.cos(a) * r0, cx + (float) Math.sin(a) * out, cy - (float) Math.cos(a) * out,
                        cx + (float) Math.sin(b) * out, cy - (float) Math.cos(b) * out, cx + (float) Math.sin(b) * r0, cy - (float) Math.cos(b) * r0, c, c, c, c);
            }
        }
        double t = System.currentTimeMillis() / 1000.0;
        for (int i = 0; i < n; i++) {
            float mid = (r0 + r1) / 2;
            figure(q, i, cx + (float) Math.sin(i * step) * mid, cy - (float) Math.cos(i * step) * mid - 3, r1 / 110f,
                    i == hover ? t : 0.11, i == hover ? 0xFFFFFFFF : 0xFFB8C2CC);
        }
        q.submit(g);
        String name = hover >= 0 ? Emotes.NAMES[hover] : "Wybierz emotkę";
        g.drawCenteredString(font, "EMOTKI", cx, (int) (cy - r1) - 18, 0xFFFFFFFF);
        g.drawCenteredString(font, name, cx, (int) (cy + r1) + 12, hover >= 0 ? Theme.accent() : 0xFFFFFFFF);
    }

    private static void line(Quads q, float x1, float y1, float x2, float y2, float w, int c) {
        float dx = x2 - x1, dy = y2 - y1, len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.01f) return;
        float nx = -dy / len * w / 2, ny = dx / len * w / 2;
        q.poly(x1 + nx, y1 + ny, x2 + nx, y2 + ny, x2 - nx, y2 - ny, x1 - nx, y1 - ny, c, c, c, c);
    }

    /** Ludzik pokazujący ruch (a dla limuzyny sylwetka auta). */
    private static void figure(Quads q, int id, float x, float y, float s, double t, int c) {
        float w = 4.5f * s;
        if (id == Emotes.CAR) {
            line(q, x - 20 * s, y + 4 * s, x + 20 * s, y + 4 * s, 11 * s, c);
            line(q, x - 16 * s, y - 6 * s, x + 6 * s, y - 6 * s, 9 * s, c);
            for (float wx : new float[]{-12, 12}) line(q, x + (wx - 4) * s, y + 12 * s, x + (wx + 4) * s, y + 12 * s, 8 * s, c);
            return;
        }
        float k = (float) Math.sin(t * 9) * s;
        float neck = y - 9 * s, hip = y + 5 * s, lean = id == Emotes.TWERK ? 10 * s : 0;
        float nx = x + lean, ny = id == Emotes.TWERK ? y - 4 * s : neck, hx = x - lean * 0.4f, hy = id == Emotes.TWERK ? hip + k * 3 : hip;
        line(q, nx, ny - 9 * s, nx, ny - 1 * s, 8 * s, c);
        line(q, nx, ny, hx, hy, w * 1.4f, c);
        if (id == Emotes.T_POSE) {
            line(q, x - 18 * s, neck + 3 * s, x + 18 * s, neck + 3 * s, w, c);
            line(q, hx, hy, x - 5 * s, y + 21 * s, w, c);
            line(q, hx, hy, x + 5 * s, y + 21 * s, w, c);
        } else if (id == Emotes.TAKE_L) {
            line(q, x, neck + 2 * s, x - 11 * s, neck - 2 * s, w, c);
            line(q, x - 11 * s, neck - 2 * s, x - 4 * s, neck - 9 * s, w, c);
            line(q, x, neck + 2 * s, x + 14 * s, y + 2 * s + k * 4, w, c);
            line(q, hx, hy, x - 4 * s, y + 21 * s, w, c);
            line(q, hx, hy, x + 14 * s + k * 3, y + 13 * s - k * 2, w, c);
        } else if (id == Emotes.FLOSS) {
            line(q, x, neck + 2 * s, x + 15 * s + k * 3, y + 7 * s, w, c);
            line(q, x, neck + 2 * s, x + 11 * s + k * 3, y + 11 * s, w, c);
            line(q, hx, hy, x - 9 * s, y + 21 * s, w, c);
            line(q, hx, hy, x + 3 * s, y + 21 * s, w, c);
        } else if (id == Emotes.GRIDDY) {
            for (int side = -1; side <= 1; side += 2) {
                line(q, x, neck + 2 * s, x + side * 12 * s, neck + 2 * s + k, w, c);
                line(q, x + side * 12 * s, neck + 2 * s + k, x + side * 4 * s, neck - 7 * s, w, c);
            }
            line(q, hx, hy, x - 12 * s, y + 17 * s + k * 3, w, c);
            line(q, hx, hy, x + 6 * s, y + 21 * s, w, c);
        } else if (id == Emotes.SCUBA) {
            line(q, x, neck + 2 * s, x - 9 * s, neck + 1 * s, w, c);
            line(q, x - 9 * s, neck + 1 * s, x - 2 * s, neck - 8 * s, w, c);
            line(q, x, neck + 2 * s, x + 12 * s + k * 2, neck - 13 * s, w, c);
            for (int side = -1; side <= 1; side += 2) {
                line(q, hx, hy, x + side * 10 * s, y + 12 * s, w, c);
                line(q, x + side * 10 * s, y + 12 * s, x + side * 9 * s, y + 21 * s, w, c);
            }
        } else if (id == Emotes.ORANGE) {
            for (int side = -1; side <= 1; side += 2) {
                line(q, x, neck + 2 * s, x + side * 13 * s, neck + 7 * s + k * side, w, c);
                line(q, x + side * 13 * s, neck + 7 * s + k * side, x + side * 17 * s, neck - 2 * s + k * 2, w, c);
                line(q, hx, hy, x + side * 3 * s, y + 13 * s, w, c);
                line(q, x + side * 3 * s, y + 13 * s, x + side * 9 * s, y + 21 * s, w, c);
            }
        } else if (id == Emotes.JOINT) {
            line(q, x, neck + 2 * s, x - 9 * s, neck + 2 * s, w, c);
            line(q, x - 9 * s, neck + 2 * s, x - 3 * s, neck - 6 * s, w, c);
            line(q, x + 3 * s, neck - 5 * s, x + 14 * s, neck - 7 * s, w * 0.7f, c);
            for (int i = 0; i < 3; i++) line(q, x + (15 + i * 2) * s + k, neck - (11 + i * 5) * s, x + (18 + i * 2) * s + k, neck - (11 + i * 5) * s, (3 + i) * s, c);
            line(q, x, neck + 2 * s, x + 7 * s, y + 9 * s, w, c);
            line(q, hx, hy, x - 4 * s, y + 21 * s, w, c);
            line(q, hx, hy, x + 4 * s, y + 21 * s, w, c);
        } else {
            line(q, nx, ny + 2 * s, x + 8 * s, y + 9 * s, w, c);
            line(q, hx, hy, x + 5 * s, y + 12 * s, w, c);
            line(q, x + 5 * s, y + 12 * s, x - 1 * s, y + 21 * s, w, c);
        }
    }

    private void choose() {
        if (hover >= 0) Emotes.play(hover);
        else Emotes.stop();
        onClose();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) { choose(); return true; }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (key.matches(event) && hover >= 0) { choose(); return true; }
        return super.keyReleased(event);
    }
}
