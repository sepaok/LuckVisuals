package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import pl.sepaok.luckvisuals.module.CombatState;
import pl.sepaok.luckvisuals.module.Modules;

/** Pigułka na środku góry: kropki w spoczynku, rozwija się przy powiadomieniu lub podczas walki. */
public final class Island {
    private Island() {}
    private static String text = null;
    private static long until = 0;
    private static float width = 44f, height = 14f;

    public static void push(String t, long ms) {
        if (!Modules.ISLAND.on()) return;
        text = t;
        until = System.currentTimeMillis() + ms;
    }

    public static void render(GuiGraphics g, Minecraft mc, int W) {
        Font f = mc.font;
        float sc = Modules.ISLAND.n("scale").f();
        int cx = Math.round(W / 2f / sc);
        int y = Math.round(Modules.ISLAND.n("y").f() / sc);

        boolean note = text != null && System.currentTimeMillis() < until;
        LivingEntity t = Modules.ISLAND.b("target").value ? CombatState.target() : null;

        float tw = 44f, th = 14f;
        if (note) tw = f.width(text) + 28;
        else if (t != null) { tw = 150f; th = 26f; }
        width += (tw - width) * 0.22f;
        height += (th - height) * 0.22f;

        g.pose().pushMatrix();
        g.pose().scale(sc, sc);
        int w = Math.round(width), h = Math.round(height);
        int x = cx - w / 2;
        HudLayout.bounds("island", Math.round(x * sc), Math.round(y * sc), Math.round(w * sc), Math.round(h * sc));
        Draw.shadow(g, x, y, w, h, h / 2);
        Draw.rrect(g, x, y, w, h, h / 2, 0xFF040706);
        Draw.outline(g, x, y, w, h, h / 2, Theme.accentSoft(0x55));

        if (note && w > f.width(text) + 16) {
            Draw.centered(g, f, text, cx, y + (h - 8) / 2, Theme.accent(), false);
        } else if (!note && t != null && w > 120) {
            String name = t.getName().getString();
            g.drawString(f, name, x + 12, y + 5, Theme.TEXT, false);
            float hp = t.getHealth(), max = Math.max(1f, t.getMaxHealth());
            String hpt = String.format("%.0f%%", hp / max * 100f);
            g.drawString(f, hpt, x + w - 12 - f.width(hpt), y + 5, Theme.TEXT_DIM, false);
            Draw.bar(g, x + 12, y + 17, w - 24, 4, hp / max, hp / max > 0.5f ? Theme.accent() : (hp / max > 0.25f ? Theme.YELLOW : Theme.RED));
        } else if (!note && t == null) {
            for (int i = -1; i <= 1; i++) Draw.rrect(g, cx + i * 7 - 2, y + h / 2 - 1, 4, 3, 1, Theme.accentDim());
        }
        g.pose().popMatrix();
    }
}
