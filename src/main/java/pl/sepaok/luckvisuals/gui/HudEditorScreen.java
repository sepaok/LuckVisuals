package pl.sepaok.luckvisuals.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.sepaok.luckvisuals.*;

/** Edytor HUD: przeciągaj elementy myszką, PPM – reset elementu, ESC – zapis. */
public class HudEditorScreen extends Screen {
    private HudLayout.El drag;
    private double grabX, grabY;
    private int snapX = -1, snapY = -1;

    public HudEditorScreen() { super(Component.literal("Luck HUD")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0x66000000);
    }

    @Override
    public void removed() { Config.save(); }

    private float s() { return Style.scale(); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        float sc = s();
        int W = (int) (width / sc), H = (int) (height / sc);
        HudLayout.defaults(W, H);
        double hx = mx / sc, hy = my / sc;

        if (drag != null) {
            int nx = (int) Math.round(hx - grabX), ny = (int) Math.round(hy - grabY);
            // przyciąganie do środka i krawędzi
            snapX = -1; snapY = -1;
            int cxw = nx + drag.w / 2;
            if (Math.abs(cxw - W / 2) < 5) { nx = W / 2 - drag.w / 2; snapX = W / 2; }
            if (Math.abs(nx - 6) < 5) nx = 6;
            if (Math.abs(nx + drag.w - (W - 6)) < 5) nx = W - 6 - drag.w;
            int cyh = ny + drag.h / 2;
            if (Math.abs(cyh - H / 2) < 5) { ny = H / 2 - drag.h / 2; snapY = H / 2; }
            if (Math.abs(ny - 6) < 5) ny = 6;
            if (Math.abs(ny + drag.h - (H - 6)) < 5) ny = H - 6 - drag.h;
            nx = Math.max(0, Math.min(W - drag.w, nx)); ny = Math.max(0, Math.min(H - drag.h, ny));
            drag.dx = nx - drag.x; drag.dy = ny - drag.y;
        }

        g.pose().pushMatrix();
        g.pose().scale(sc, sc);
        if (drag != null) {
            if (snapX >= 0) g.fill(snapX, 0, snapX + 1, H, Theme.accentSoft(0x99));
            if (snapY >= 0) g.fill(0, snapY, W, snapY + 1, Theme.accentSoft(0x99));
        }
        for (HudLayout.El e : HudLayout.ELEMENTS.values()) {
            int x = e.x + e.dx, y = e.y + e.dy;
            boolean hot = e == drag || (hx >= x && hx < x + e.w && hy >= y && hy < y + e.h);
            Draw.rrect(g, x, y, e.w, e.h, 4, hot ? Theme.accentSoft(0x55) : 0x55000000);
            Draw.outline(g, x, y, e.w, e.h, 4, hot ? Theme.accent() : Theme.accentSoft(0x88));
            Draw.centered(g, font, e.label, x + e.w / 2, y + e.h / 2 - 4, hot ? Theme.TEXT : Theme.TEXT_DIM, true);
        }
        g.pose().popMatrix();

        Draw.centered(g, font, "Luck HUD – przeciągnij elementy  |  PPM: reset elementu  |  R: reset wszystkiego  |  ESC: zapisz",
                width / 2, height - 16, Theme.TEXT, true);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        float sc = s();
        double hx = event.x() / sc, hy = event.y() / sc;
        HudLayout.El hit = null;
        for (HudLayout.El e : HudLayout.ELEMENTS.values()) {
            int x = e.x + e.dx, y = e.y + e.dy;
            if (hx >= x && hx < x + e.w && hy >= y && hy < y + e.h) hit = e;
        }
        if (hit != null) {
            if (event.button() == 1) { hit.dx = 0; hit.dy = 0; }
            else { drag = hit; grabX = hx - (hit.x + hit.dx); grabY = hy - (hit.y + hit.dy); }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        drag = null; snapX = snapY = -1;
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 82) { HudLayout.resetAll(); return true; } // R
        return super.keyPressed(event);
    }
}
