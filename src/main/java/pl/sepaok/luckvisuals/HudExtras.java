package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.KeyMapping;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import pl.sepaok.luckvisuals.module.Category;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Własne moduły HUD: Keystrokes, Armor HUD, Compass, Module List, Info HUD. */
public final class HudExtras {
    private HudExtras() {}

    private static final float[] keyAnim = new float[7];
    private static final String[] KEY_NAMES = {"W", "A", "S", "D", "LMB", "RMB", "━━"};
    private static KeyMapping[] keys;
    private static final List<Module> enabled = new ArrayList<>();
    private static long listStamp, infoStamp;
    private static final List<String> infoRows = new ArrayList<>();

    // ───────── Keystrokes ─────────
    public static void keystrokes(GuiGraphics g, Minecraft mc, int W, int H) {
        Module m = Modules.KEYSTROKES;
        Font f = mc.font;
        int k = m.n("size").i(), gap = 3;
        boolean mouse = m.b("mouse").value, space = m.b("space").value;
        int w = k * 3 + gap * 2, h = k * 2 + gap + (space ? k / 2 + gap : 0) + (mouse ? k + gap : 0);
        int x0 = m.m("position").index == 1 ? W - w - 6 : 6;
        int y0 = H - h - 50;
        HudLayout.bounds("keystrokes", x0, y0, w, h);
        if (keys == null) keys = new KeyMapping[]{mc.options.keyUp, mc.options.keyLeft, mc.options.keyDown, mc.options.keyRight,
                mc.options.keyAttack, mc.options.keyUse, mc.options.keyJump};
        String[] names = KEY_NAMES;
        for (int i = 0; i < keys.length; i++) {
            float tgt = keys[i].isDown() ? 1f : 0f;
            keyAnim[i] += (tgt - keyAnim[i]) * Anim.k(0.35f);
        }
        key(g, f, x0 + k + gap, y0, k, k, names[0], keyAnim[0]);
        key(g, f, x0, y0 + k + gap, k, k, names[1], keyAnim[1]);
        key(g, f, x0 + k + gap, y0 + k + gap, k, k, names[2], keyAnim[2]);
        key(g, f, x0 + 2 * (k + gap), y0 + k + gap, k, k, names[3], keyAnim[3]);
        int y = y0 + 2 * (k + gap);
        if (mouse) {
            int bw = (w - gap) / 2;
            key(g, f, x0, y, bw, k, names[4], keyAnim[4]);
            key(g, f, x0 + bw + gap, y, w - bw - gap, k, names[5], keyAnim[5]);
            y += k + gap;
        }
        if (space) key(g, f, x0, y, w, k / 2, names[6], keyAnim[6]);
    }

    private static void key(GuiGraphics g, Font f, int x, int y, int w, int h, String s, float a) {
        int r = Math.min(Style.radius(), 4);
        int fill = Theme.mix(Theme.ui(0xE0090F0B, 0.03f), 0xE0000000 | Theme.accentRgb(), a * 0.65f);
        Draw.rrect(g, x, y, w, h, r, fill);
        Draw.outline(g, x, y, w, h, r, Theme.a(Theme.accentRgb(), (int) (0x55 + 0xAA * a)));
        if (h >= 12) Draw.centered(g, f, s, x + w / 2, y + (h - 8) / 2, Theme.mix(Theme.TEXT_DIM, Theme.onAccent(), a), false);
        else Draw.fill(g, x + w / 2 - 8, y + h / 2 - 1, x + w / 2 + 8, y + h / 2 + 1, Theme.mix(Theme.TEXT_DIM, Theme.onAccent(), a));
    }

    // ───────── Armor HUD ─────────
    public static void armor(GuiGraphics g, Minecraft mc, int W, int H) {
        Module m = Modules.ARMOR_HUD;
        Font f = mc.font;
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        List<ItemStack> items = new ArrayList<>();
        for (EquipmentSlot s : slots) {
            if (s == EquipmentSlot.MAINHAND && !m.b("hand").value) continue;
            ItemStack st = mc.player.getItemBySlot(s);
            if (!st.isEmpty()) items.add(st);
        }
        if (items.isEmpty()) return;
        boolean horizontal = m.m("layout").index == 1;
        int mode = m.m("durability").index;
        int cell = 18;
        int tw = (mode >= 2) ? 30 : 0;
        int w = horizontal ? items.size() * (cell + 6) + 6 : cell + tw + 14;
        int h = horizontal ? cell + (mode >= 2 ? 14 : 8) + 6 : items.size() * (cell + 2) + 8;
        int x = m.m("position").index == 0 ? W - w - 6 : 6, y = horizontal ? H - h - 32 : H / 2 - h / 2;
        HudLayout.bounds("armor", x, y, w, h);
        Draw.panel(g, x, y, w, h);
        int ix = x + 8, iy = y + 6;
        for (ItemStack st : items) {
            g.renderItem(st, ix, iy);
            if (st.isDamageableItem()) {
                int max = st.getMaxDamage(), left = max - st.getDamageValue();
                float frac = left / (float) max;
                int c = frac > 0.5f ? Theme.accent() : (frac > 0.25f ? Theme.YELLOW : Theme.RED);
                if (mode == 1) Draw.bar(g, ix, iy + 17, 16, 2, frac, c);
                else if (mode >= 2) {
                    String s = mode == 2 ? Math.round(frac * 100) + "%" : String.valueOf(left);
                    if (horizontal) Draw.centered(g, f, s, ix + 8, iy + 19, c, true);
                    else Draw.str(g, f, s, ix + cell + 4, iy + 5, c, true);
                }
            }
            if (horizontal) ix += cell + 6; else iy += cell + 2;
        }
    }

    // ───────── Compass ─────────
    public static void compass(GuiGraphics g, Minecraft mc, int W, int H) {
        Module m = Modules.COMPASS;
        Font f = mc.font;
        int w = m.n("width").i(), h = 20, x = W / 2 - w / 2, y = m.n("y").i();
        HudLayout.bounds("compass", x, y, w, h);
        Draw.panel(g, x, y, w, h);
        float yaw = Mth.wrapDegrees(mc.player.getYRot()) + 180f; // 0 = północ
        double ppd = w / 150.0;                                   // pikseli na stopień (widok 150°)
        String[] dirs = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        g.enableScissor(x + 3, y, x + w - 3, y + h);
        for (int d = -90; d <= 90; d += 5) {
            double ang = Math.floor((yaw + d) / 5.0) * 5.0;
            double off = ang - yaw;
            int px = (int) Math.round(x + w / 2.0 + off * ppd);
            int idx = (int) Math.round(Mth.positiveModulo(ang, 360.0));
            double fade = 1.0 - Math.min(1.0, Math.abs(off) / 80.0);
            int a = (int) (60 + 195 * fade);
            if (idx % 45 == 0) {
                String s = dirs[idx / 45];
                int c = idx == 0 ? Theme.a(Theme.RED, a) : Theme.a(Theme.TEXT, a);
                Draw.str(g, f, s, px - f.width(s) / 2, y + 5, c, false);
            } else if (idx % 15 == 0) {
                Draw.fill(g, px, y + 8, px + 1, y + 12, Theme.a(Theme.accentRgb(), a));
                if (m.b("degrees").value && idx % 30 == 0) {
                    String s = String.valueOf(idx);
                    Draw.str(g, f, s, px - f.width(s) / 2, y + 11, Theme.a(Theme.TEXT_DIM, a), false);
                }
            } else Draw.fill(g, px, y + 9, px + 1, y + 11, Theme.a(Theme.accentRgb(), a / 2));
        }
        g.disableScissor();
        Draw.fill(g, x + w / 2, y + 2, x + w / 2 + 1, y + 5, Theme.accent());
        Draw.fill(g, x + w / 2 - 1, y + h - 3, x + w / 2 + 2, y + h - 2, Theme.accent());
    }

    // ───────── Module List ─────────
    public static void moduleList(GuiGraphics g, Minecraft mc, int W, int H) {
        Module ml = Modules.MODULE_LIST;
        Font f = mc.font;
        List<Module> on = enabled;
        long stamp = System.currentTimeMillis();
        if (stamp - listStamp > 250) {
            listStamp = stamp;
            on.clear();
            for (Module m : Modules.ALL) if (m.on() && !m.noToggle && m.category != Category.CLIENT) on.add(m);
            on.sort(Comparator.comparingInt((Module m) -> -f.width(m.name)));
        }
        if (on.isEmpty()) return;
        boolean right = ml.m("position").index == 0;
        boolean bar = ml.b("bar").value, bg = ml.b("background").value, rainbow = ml.b("gradient").value;
        int rowH = 12, y = ml.n("y").i(), maxW = 0;
        int boxY = y;
        for (Module m : on) maxW = Math.max(maxW, f.width(m.name) + 10);
        HudLayout.bounds("modlist", right ? W - maxW - 4 : 4, boxY, maxW, on.size() * rowH);
        int i = 0;
        for (Module m : on) {
            int w = f.width(m.name) + 10;
            int x = right ? W - w - 4 : 4;
            int c = rainbow ? (0xFF000000 | Palette.rgb(15, Palette.phase() + i * 0.06)) : Theme.accent();
            if (bg) Draw.rrect(g, x, y, w, rowH - 1, 2, Theme.ui(0xB0070C09, 0f));
            if (bar) Draw.fill(g, right ? x + w - 2 : x, y, right ? x + w : x + 2, y + rowH - 1, c);
            Draw.str(g, f, m.name, right ? x + 3 : x + 5, y + 2, c, true);
            y += rowH; i++;
        }
    }

    // ───────── Info HUD ─────────
    public static void info(GuiGraphics g, Minecraft mc, int W, int H) {
        Module m = Modules.INFO_HUD;
        Font f = mc.font;
        List<String> rows = infoRows;
        long stamp = System.currentTimeMillis();
        if (stamp - infoStamp > 100) {
        infoStamp = stamp;
        rows.clear();
        if (m.b("speed").value) {
            double dx = mc.player.getX() - mc.player.xo, dz = mc.player.getZ() - mc.player.zo;
            rows.add(String.format("Speed  %.1f b/s", Math.sqrt(dx * dx + dz * dz) * 20.0));
        }
        if (m.b("fps").value) rows.add("FPS  " + mc.getFps());
        if (m.b("ping").value && mc.getConnection() != null) {
            var pi = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            rows.add("Ping  " + (pi == null ? 0 : pi.getLatency()) + " ms");
        }
        if (m.b("nick").value) rows.add("Nick  " + mc.player.getName().getString());
        if (m.b("server").value) rows.add("IP  " + (mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "singleplayer"));
        if (m.b("angles").value) rows.add(String.format("Yaw %.0f   Pitch %.0f", Mth.wrapDegrees(mc.player.getYRot()), mc.player.getXRot()));
        if (m.b("time").value && mc.level != null) {
            long t = (mc.level.getDayTime() + 6000L) % 24000L;
            rows.add(String.format("Time  %02d:%02d", t / 1000, (t % 1000) * 60 / 1000));
        }
        if (m.b("biome").value && mc.level != null) {
            String b = mc.level.getBiome(mc.player.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("?");
            rows.add("Biome  " + b.replace('_', ' '));
        }
        }
        if (rows.isEmpty()) return;
        int w = 80;
        for (String r : rows) w = Math.max(w, f.width(r) + 18);
        w = HudLayout.width("info", w);
        int h = rows.size() * 11 + 10;
        int x = m.m("position").index == 1 ? W - w - 6 : 6, y = m.m("position").index == 1 ? 80 : 110;
        HudLayout.bounds("info", x, y, w, h);
        Draw.panel(g, x, y, w, h);
        int ry = y + 6;
        for (String r : rows) { Draw.str(g, f, r, x + 10, ry, Theme.TEXT, true); ry += 11; }
    }
}
