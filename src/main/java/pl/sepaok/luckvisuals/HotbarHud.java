package pl.sepaok.luckvisuals;

import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Własny hotbar: zaokrąglony panel i płynnie przesuwane zaznaczenie. */
public final class HotbarHud {
    private HotbarHud() {}

    private static float shown = -1;
    private static long last;

    public static boolean render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.getCameraEntity() instanceof Player player)) return false;
        Module m = Modules.HOTBAR;
        int sw = g.guiWidth(), sh = g.guiHeight(), x = sw / 2 - 91, y = sh - 22;
        int radius = m.n("radius").i();
        int bg = ((int) (m.n("opacity").value * 255) << 24) | Theme.bgRgb();

        int selected = player.getInventory().getSelectedSlot();
        long now = System.currentTimeMillis();
        float dt = Math.min(100, now - last);
        last = now;
        if (shown < 0 || !m.b("smooth").value) shown = selected;
        shown += (selected - shown) * Math.min(1f, dt / 45f);

        Draw.rrect(g, x, y - 1, 182, 22, radius, bg);
        if (m.b("border").value) Draw.outline(g, x, y - 1, 182, 22, radius, Theme.accentSoft(0x90));
        int sx = x + 1 + Math.round(shown * 20);
        Draw.rrect(g, sx, y, 20, 20, Math.max(0, radius - 1), Theme.accentSoft(0x55));
        Draw.outline(g, sx, y, 20, 20, Math.max(0, radius - 1), Theme.accent());

        for (int i = 0; i < 9; i++) item(g, mc, player.getInventory().getItem(i), x + 3 + i * 20, y + 2);

        boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
        ItemStack off = player.getOffhandItem();
        if (!off.isEmpty()) {
            int ox = rightHanded ? x - 29 : x + 182 + 7;
            Draw.rrect(g, ox, y - 1, 22, 22, radius, bg);
            if (m.b("border").value) Draw.outline(g, ox, y - 1, 22, 22, radius, Theme.accentSoft(0x90));
            item(g, mc, off, ox + 3, y + 2);
        }
        if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR && mc.player != null) {
            float charge = mc.player.getAttackStrengthScale(0);
            if (charge < 1) {
                int ax = rightHanded ? x + 182 + (off.isEmpty() ? 6 : 6) : x - 10;
                g.fill(ax, y + 2, ax + 4, y + 18, bg);
                g.fill(ax, y + 18 - Math.round(16 * charge), ax + 4, y + 18, Theme.accent());
            }
        }
        return true;
    }

    private static void item(GuiGraphics g, Minecraft mc, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        g.renderItem(stack, x, y);
        g.renderItemDecorations(mc.font, stack, x, y);
    }
}
