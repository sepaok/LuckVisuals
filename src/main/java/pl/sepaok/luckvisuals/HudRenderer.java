package pl.sepaok.luckvisuals;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pl.sepaok.luckvisuals.module.CombatState;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.List;

public final class HudRenderer {
    private HudRenderer() {}

    private static final Item[] TRACKED = {
            Items.ENDER_PEARL, Items.WIND_CHARGE, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE,
            Items.CHORUS_FRUIT, Items.SHIELD, Items.FIREWORK_ROCKET
    };

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (Modules.ISLAND.on()) Island.render(g, mc);
        if (Modules.WATERMARK.on()) watermark(g, mc);
        if (Modules.COORDS.on()) coords(g, mc);
        if (Modules.POTIONS.on()) potions(g, mc);
        if (Modules.COOLDOWNS.on()) cooldowns(g, mc);
        if (Modules.TARGET_HUD.on()) targetHud(g, mc);
        if (Modules.HIT_MARKER.on()) hitMarker(g);
        if (Modules.COMBO.on()) combo(g, mc);
    }

    static void box(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, Theme.BG);
        g.fill(x, y, x + 2, y + h, Theme.GREEN);
        g.renderOutline(x, y, w, h, Theme.BORDER);
    }

    private static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int color) {
        g.fill(x, y, x + w, y + h, 0xFF16201A);
        g.fill(x, y, x + Math.round(w * Math.max(0f, Math.min(1f, frac))), y + h, color);
    }

    private static int ping(Minecraft mc) {
        if (mc.getConnection() == null || mc.player == null) return 0;
        PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return info == null ? 0 : info.getLatency();
    }

    private static void watermark(GuiGraphics g, Minecraft mc) {
        Font f = mc.font;
        String brand = "Luck Visuals";
        String info = "  " + ping(mc) + " ms  " + mc.getFps() + " FPS";
        int w = f.width(brand) + f.width(info) + 14;
        box(g, 6, 6, w, 16);
        g.drawString(f, brand, 12, 10, Theme.GREEN, true);
        g.drawString(f, info, 12 + f.width(brand), 10, Theme.TEXT_DIM, true);
    }

    private static void coords(GuiGraphics g, Minecraft mc) {
        Font f = mc.font;
        String pos = String.format("XYZ  %.0f / %.0f / %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
        String dir = "Kierunek: " + mc.player.getDirection().getSerializedName();
        int w = Math.max(f.width(pos), f.width(dir)) + 14;
        box(g, 6, 26, w, 28);
        g.drawString(f, pos, 12, 30, Theme.TEXT, true);
        g.drawString(f, dir, 12, 41, Theme.TEXT_DIM, true);
    }

    private static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
    }

    private static void potions(GuiGraphics g, Minecraft mc) {
        List<String[]> rows = new ArrayList<>();
        for (MobEffectInstance e : mc.player.getActiveEffects()) {
            String name = e.getEffect().value().getDisplayName().getString() + " " + roman(e.getAmplifier() + 1);
            String time;
            if (e.isInfiniteDuration()) time = "∞";
            else { int s = e.getDuration() / 20; time = (s / 60) + ":" + String.format("%02d", s % 60); }
            rows.add(new String[]{name, time});
        }
        if (rows.isEmpty()) return;
        Font f = mc.font;
        int w = 0;
        for (String[] r : rows) w = Math.max(w, f.width(r[0]) + f.width(r[1]) + 24);
        int h = 16 + rows.size() * 11;
        int x = 6, y = 62;
        box(g, x, y, w, h);
        g.drawString(f, "Potions", x + 7, y + 4, Theme.GREEN, true);
        int ry = y + 16;
        for (String[] r : rows) {
            g.drawString(f, r[0], x + 7, ry, Theme.TEXT, true);
            g.drawString(f, r[1], x + w - 7 - f.width(r[1]), ry, Theme.TEXT_DIM, true);
            ry += 11;
        }
    }

    private static void cooldowns(GuiGraphics g, Minecraft mc) {
        List<Object[]> rows = new ArrayList<>();
        for (Item it : TRACKED) {
            ItemStack st = new ItemStack(it);
            float p = mc.player.getCooldowns().getCooldownPercent(st, 0f);
            if (p > 0f) rows.add(new Object[]{st.getHoverName().getString(), p});
        }
        if (rows.isEmpty()) return;
        Font f = mc.font;
        int w = 110;
        int h = 16 + rows.size() * 14;
        int x = g.guiWidth() - w - 6, y = g.guiHeight() - h - 40;
        box(g, x, y, w, h);
        g.drawString(f, "Cooldowns", x + 7, y + 4, Theme.GREEN, true);
        int ry = y + 16;
        for (Object[] r : rows) {
            g.drawString(f, (String) r[0], x + 7, ry, Theme.TEXT, true);
            bar(g, x + 7, ry + 10, w - 14, 2, (Float) r[1], Theme.GREEN);
            ry += 14;
        }
    }

    private static void targetHud(GuiGraphics g, Minecraft mc) {
        LivingEntity t = CombatState.target();
        if (t == null) return;
        Font f = mc.font;
        int w = 120, h = 32;
        int x = g.guiWidth() / 2 + 30, y = g.guiHeight() / 2 - 16;
        box(g, x, y, w, h);
        g.drawString(f, t.getName().getString(), x + 8, y + 5, Theme.TEXT, true);
        float hp = t.getHealth(), max = Math.max(1f, t.getMaxHealth());
        String hpText = String.format("%.1f / %.0f", hp, max);
        g.drawString(f, hpText, x + w - 8 - f.width(hpText), y + 5, Theme.TEXT_DIM, true);
        float frac = hp / max;
        bar(g, x + 8, y + 18, w - 16, 5, frac, frac > 0.5f ? Theme.GREEN : (frac > 0.25f ? 0xFFE0B63A : Theme.RED));
        int c = CombatState.combo();
        if (c > 0) g.drawString(f, c + " combo", x + 8, y + 25 - 1, Theme.GREEN_DIM, false);
    }

    private static void hitMarker(GuiGraphics g) {
        float s = CombatState.markerStrength();
        if (s <= 0f) return;
        int color = ((int) (255 * s) << 24) | 0x39E07A;
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        int len = Modules.HIT_MARKER.n("size").i();
        int gap = 3 + (int) ((1f - s) * 3);
        for (int i = 0; i < 4; i++) {
            int sx = (i % 2 == 0) ? -1 : 1;
            int sy = (i < 2) ? -1 : 1;
            for (int k = 0; k < len; k++) {
                int x = cx + sx * (gap + k);
                int y = cy + sy * (gap + k);
                g.fill(x, y, x + 1, y + 1, color);
            }
        }
    }

    private static void combo(GuiGraphics g, Minecraft mc) {
        int c = CombatState.combo();
        if (c <= 0) return;
        Font f = mc.font;
        String t = c + " COMBO";
        int w = f.width(t) + 14;
        int x = g.guiWidth() / 2 - w / 2;
        int y = g.guiHeight() / 2 + 24;
        box(g, x, y, w, 16);
        g.drawString(f, t, x + 8, y + 4, Theme.GREEN, true);
        int b = (int) ((w - 4) * CombatState.comboTimeLeft());
        g.fill(x + 2, y + 14, x + 2 + b, y + 15, Theme.GREEN_DIM);
    }
}
