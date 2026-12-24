package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import pl.sepaok.luckvisuals.module.CombatState;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.HashSet;
import java.util.Set;

/** Pigułka na środku góry: kropki w spoczynku, rozwija się przy powiadomieniu lub podczas walki. */
public final class Island {
    private Island() {}
    private static String text = null;
    private static long until = 0;
    private static float width = 44f, height = 14f;
    private static float fromW = 44f, fromH = 14f, toW = 44f, toH = 14f;
    private static long tweenStart, popStart;
    private static float hpKey = -1f;
    private static String hpText = "";
    private static final Set<Object> effects = new HashSet<>();
    private static Object effectsOwner;

    public static void push(String t, long ms) {
        if (!Modules.ISLAND.on()) return;
        text = t;
        until = System.currentTimeMillis() + ms;
        popStart = System.currentTimeMillis();
    }

    public static void render(GuiGraphics g, Minecraft mc, int W) {
        Font f = mc.font;
        float sc = Modules.ISLAND.n("scale").f();
        int cx = Math.round(W / 2f / sc);
        int y = Math.round(Modules.ISLAND.n("y").f() / sc);

        watchEffects(mc);
        long now = System.currentTimeMillis();
        boolean note = text != null && now < until;
        LivingEntity t = Modules.ISLAND.b("target").value ? CombatState.target() : null;

        float tw = 44f, th = 14f;
        if (note) tw = f.width(text) + 28;
        else if (t != null) { tw = 150f; th = 26f; }
        if (tw != toW || th != toH) {
            fromW = width; fromH = height; toW = tw; toH = th; tweenStart = now;
        }
        float e = Anim.easeOutBack(Math.min(1f, (now - tweenStart) / 280f));
        width = fromW + (toW - fromW) * e;
        height = fromH + (toH - fromH) * e;

        g.pose().pushMatrix();
        g.pose().scale(sc, sc);
        int w = Math.round(width), h = Math.round(height);
        int x = cx - w / 2;
        HudLayout.bounds("island", Math.round(x * sc), Math.round(y * sc), Math.round(w * sc), Math.round(h * sc));
        float left = 1f - Math.min(1f, (now - popStart) / 180f);
        if (left > 0f && Modules.ISLAND.b("pop").value) {
            float pop = 1f + 0.12f * left * left;
            g.pose().translate(cx, y + h / 2f);
            g.pose().scale(pop, pop);
            g.pose().translate(-cx, -(y + h / 2f));
        }
        Draw.shadow(g, x, y, w, h, h / 2);
        if (Style.glow()) Draw.rrect(g, x - 2, y - 2, w + 4, h + 4, h / 2 + 2, Theme.accentSoft(0x16));
        Draw.rrect(g, x, y, w, h, h / 2, 0xE8040706);
        if (Style.glow()) g.fillGradient(x + h / 2, y + 1, x + w - h / 2, y + h / 2, 0x187CFFB0, 0x007CFFB0);
        Draw.outline(g, x, y, w, h, h / 2, Theme.accentSoft(0x55));

        if (note && w > f.width(text) + 16) {
            Draw.centered(g, f, text, cx, y + (h - 8) / 2, Theme.accent(), false);
        } else if (!note && t != null && w > 120) {
            String name = t.getName().getString();
            g.drawString(f, name, x + 12, y + 5, Theme.TEXT, false);
            float hp = t.getHealth(), max = Math.max(1f, t.getMaxHealth());
            float key = hp / max;
            if (key != hpKey) { hpKey = key; hpText = String.format("%.0f%%", key * 100f); }
            String hpt = hpText;
            g.drawString(f, hpt, x + w - 12 - f.width(hpt), y + 5, Theme.TEXT_DIM, false);
            Draw.bar(g, x + 12, y + 17, w - 24, 4, hp / max, hp / max > 0.5f ? Theme.accent() : (hp / max > 0.25f ? Theme.YELLOW : Theme.RED));
        } else if (!note && t == null) {
            for (int i = -1; i <= 1; i++) Draw.rrect(g, cx + i * 7 - 2, y + h / 2 - 1, 4, 3, 1, Theme.accentDim());
        }
        g.pose().popMatrix();
    }

    /** Powiadomienie o nowym efekcie mikstury. */
    private static void watchEffects(Minecraft mc) {
        boolean first = effectsOwner != mc.player; // nowy świat/respawn: nie zgłaszaj starych efektów
        if (first) { effectsOwner = mc.player; effects.clear(); }
        for (MobEffectInstance fx : mc.player.getActiveEffects()) {
            if (effects.add(fx.getEffect()) && !first && Modules.ISLAND.b("potions").value)
                push("+ " + fx.getEffect().value().getDisplayName().getString(), 1800);
        }
        if (effects.size() > mc.player.getActiveEffects().size()) {
            effects.clear();
            for (MobEffectInstance fx : mc.player.getActiveEffects()) effects.add(fx.getEffect());
        }
    }
}
