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
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class HudRenderer {
    private HudRenderer() {}

    private static final Item[] TRACKED = {
            Items.ENDER_PEARL, Items.WIND_CHARGE, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE,
            Items.CHORUS_FRUIT, Items.SHIELD, Items.FIREWORK_ROCKET, Items.TRIDENT
    };
    private static final Map<String, Integer> maxDur = new HashMap<>();
    private static float cinematic = 0f;
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");
    private static final List<String> wmParts = new ArrayList<>();
    private static long wmStamp, potionStamp, comboPunch;
    private static String coordText;
    private static long coordX, coordY, coordZ;
    private static boolean coordDec;
    private static final List<String[]> potionRows = new ArrayList<>();
    private static final List<Float> potionFracs = new ArrayList<>();
    private static final ItemStack[] cdStacks = new ItemStack[TRACKED.length];
    private static final List<Object[]> cdRows = new ArrayList<>();
    private static int lastCombo, ringStep = -1, ringR, ringTh, ringCount;
    private static int[] ringSpans = new int[1024];
    private static float thHp = -1f;
    private static String thText = "";

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        Anim.tick();
        float partial = delta.getGameTimeDeltaPartialTick(true);
        Shark.render(g, mc); // rysowany w niezeskalowanym układzie ekranu
        pl.sepaok.luckvisuals.fx.World3D.render(g, mc, partial);
        if (Modules.TARGET_HEALTH.on()) HudMore.targetHealth(g, mc, partial);
        if (Modules.LYRICS.on()) pl.sepaok.luckvisuals.fx.Lyrics.renderWorld(g, mc);
        float s = Style.scale();
        g.pose().pushMatrix();
        g.pose().scale(s, s);
        int W = (int) (g.guiWidth() / s), H = (int) (g.guiHeight() / s);
        int[] col = {6, 6}; // kolumny: lewa, prawa

        atmosphere(g, mc, W, H);
        if (Modules.COLOR_GRADING.on()) HudMore.colorGrading(g, W, H);
        if (Modules.EDGE_GLOW.on()) HudMore.edgeGlow(g, mc, W, H);
        if (Modules.SNOW.on()) HudMore.snow(g, mc, W, H);
        cinematic(g, W, H);
        if (Modules.WATERMARK.on()) { HudLayout.begin(g, "watermark"); watermark(g, mc, W, col); HudLayout.end(g); }
        if (Modules.COORDS.on()) { HudLayout.begin(g, "coords"); coords(g, mc, W, col); HudLayout.end(g); }
        if (Modules.POTIONS.on()) { HudLayout.begin(g, "potions"); potions(g, mc, W, col); HudLayout.end(g); }
        if (Modules.COOLDOWNS.on()) { HudLayout.begin(g, "cooldowns"); cooldowns(g, mc, W, H); HudLayout.end(g); }
        if (Modules.TARGET_HUD.on()) { HudLayout.begin(g, "target_hud"); targetHud(g, mc, W, H); HudLayout.end(g); }
        if (Modules.COMBO.on()) { HudLayout.begin(g, "combo"); combo(g, mc, W, H); HudLayout.end(g); }
        if (Modules.LYRICS.on()) { HudLayout.begin(g, "lyrics"); pl.sepaok.luckvisuals.fx.Lyrics.hud(g, mc, W, H); HudLayout.end(g); }
        if (Modules.KEYSTROKES.on()) { HudLayout.begin(g, "keystrokes"); HudExtras.keystrokes(g, mc, W, H); HudLayout.end(g); }
        if (Modules.ARMOR_HUD.on()) { HudLayout.begin(g, "armor"); HudExtras.armor(g, mc, W, H); HudLayout.end(g); }
        if (Modules.COMPASS.on()) { HudLayout.begin(g, "compass"); HudExtras.compass(g, mc, W, H); HudLayout.end(g); }
        if (Modules.MODULE_LIST.on()) { HudLayout.begin(g, "modlist"); HudExtras.moduleList(g, mc, W, H); HudLayout.end(g); }
        if (Modules.INFO_HUD.on()) { HudLayout.begin(g, "info"); HudExtras.info(g, mc, W, H); HudLayout.end(g); }
        if (Modules.HEALTH_HUD.on()) { HudLayout.begin(g, "health"); HudMore.health(g, mc, W, H); HudLayout.end(g); }
        if (Modules.NOTIFICATIONS.on()) { HudLayout.begin(g, "notify"); HudMore.notifications(g, mc, W, H); HudLayout.end(g); }
        if (Modules.HIT_MARKER.on()) hitMarker(g, W, H);
        if (Modules.COOLDOWN_RING.on()) cooldownRing(g, mc, W, H);
        damageNumbers(g, mc, W, H);
        if (Modules.ISLAND.on()) { HudLayout.begin(g, "island"); Island.render(g, mc, W); HudLayout.end(g); }
        g.pose().popMatrix();
    }

    /** Zastępuje wanilijny celownik, gdy moduł Crosshair jest włączony. */
    public static void crosshair(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        float s = Style.scale();
        g.pose().pushMatrix();
        g.pose().scale(s, s);
        int W = (int) (g.guiWidth() / s), H = (int) (g.guiHeight() / s);
        Module m = Modules.CROSSHAIR;
        int cx = W / 2, cy = H / 2;
        int size = m.n("size").i(), th = m.n("thick").i(), style = m.m("style").index;
        int gap = m.n("gap").i();
        if (m.b("dynamic").value) gap += (int) Math.min(6, mc.player.getDeltaMovement().horizontalDistance() * 14);
        int c = 0xFF000000 | Palette.rgb(m.m("color"));
        boolean ol = m.b("outline").value;
        int lo = th / 2, hi = th - lo;

        if (style == 3) { // Circle
            int r = size + gap;
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI * 2 / 48;
                int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
                if (ol) g.fill(x - 1, y - 1, x + th + 1, y + th + 1, 0xAA000000);
                g.fill(x, y, x + th, y + th, c);
            }
        } else if (style == 2) { // Dot
            if (ol) g.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xAA000000);
            g.fill(cx - 1, cy - 1, cx + 2, cy + 2, c);
        } else {
            int g0 = style == 1 ? 0 : gap;
            // cztery ramiona (Plus = bez przerwy)
            int[][] arms = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
            for (int[] a : arms) {
                int x1, y1, x2, y2;
                if (a[0] != 0) {
                    x1 = a[0] < 0 ? cx - g0 - size : cx + g0; x2 = x1 + size; y1 = cy - lo; y2 = cy + hi;
                } else {
                    y1 = a[1] < 0 ? cy - g0 - size : cy + g0; y2 = y1 + size; x1 = cx - lo; x2 = cx + hi;
                }
                if (ol) g.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xAA000000);
            }
            for (int[] a : arms) {
                int x1, y1, x2, y2;
                if (a[0] != 0) {
                    x1 = a[0] < 0 ? cx - g0 - size : cx + g0; x2 = x1 + size; y1 = cy - lo; y2 = cy + hi;
                } else {
                    y1 = a[1] < 0 ? cy - g0 - size : cy + g0; y2 = y1 + size; x1 = cx - lo; x2 = cx + hi;
                }
                g.fill(x1, y1, x2, y2, c);
            }
        }
        if (m.b("dot").value && style != 2) {
            if (ol) g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xAA000000);
            g.fill(cx - 1, cy - 1, cx + 1, cy + 1, c);
        }
        g.pose().popMatrix();
    }

    // ───────── pomocnicze ─────────
    private static int[] place(int[] col, boolean right, int W, int w, int h) {
        int side = right ? 1 : 0;
        int y = col[side];
        col[side] += h + 4;
        return new int[]{right ? W - w - 6 : 6, y};
    }

    private static int ping(Minecraft mc) {
        if (mc.getConnection() == null || mc.player == null) return 0;
        PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return info == null ? 0 : info.getLatency();
    }

    // ───────── elementy ─────────
    private static void atmosphere(GuiGraphics g, Minecraft mc, int W, int H) {
        Module m = Modules.ATMOSPHERE;
        if (!m.on()) return;
        float vig = m.n("vignette").f();
        float tint = m.n("tint").f();
        if (m.b("pulse").value && mc.player.getHealth() <= 6f) {
            vig = Math.min(1f, vig + 0.25f + 0.25f * (float) Math.sin(System.currentTimeMillis() / 220.0));
            tint = Math.max(tint, 0.10f);
        }
        if (tint > 0.001f) {
            int rgb = m.m("tint_color").index == 0 ? Theme.accentRgb() : Palette.rgb(m.m("tint_color"));
            g.fill(0, 0, W, H, Theme.a(rgb, (int) (tint * 255)));
        }
        if (vig > 0.001f) {
            int edge = Math.max(30, Math.min(W, H) / 3);
            int a = (int) (vig * 190);
            int c0 = a << 24, c1 = 0;
            g.fillGradient(0, 0, W, edge, c0, c1);
            g.fillGradient(0, H - edge, W, H, c1, c0);
            // boki: 12 pasów zamiast setek cienkich kolumn
            int steps = 12, sw = Math.max(1, edge / steps);
            for (int i = 0; i < steps; i++) {
                float f = 1f - i / (float) steps;
                int ca = (int) (a * f * f);
                int x = i * sw;
                g.fill(x, 0, x + sw, H, ca << 24);
                g.fill(W - x - sw, 0, W - x, H, ca << 24);
            }
        }
    }

    private static void cinematic(GuiGraphics g, int W, int H) {
        Module m = Modules.CINEMATIC;
        float target = m.on() ? m.n("size").f() : 0f;
        cinematic += (target - cinematic) * Anim.k(0.12f);
        int h = Math.round(cinematic);
        if (h <= 0) return;
        g.fill(0, 0, W, h, 0xFF000000);
        g.fill(0, H - h, W, H, 0xFF000000);
    }

    private static void watermark(GuiGraphics g, Minecraft mc, int W, int[] col) {
        Module m = Modules.WATERMARK;
        Font f = mc.font;
        int style = m.m("style").index;
        long now = System.currentTimeMillis();
        if (now - wmStamp > 250) {
            wmStamp = now;
            wmParts.clear();
            if (style == 0) {
                if (m.b("fps").value) wmParts.add(mc.getFps() + " FPS");
                if (m.b("ping").value) wmParts.add(ping(mc) + " ms");
                if (m.b("time").value) wmParts.add(LocalTime.now().format(HHMM));
                if (m.b("server").value) wmParts.add(mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "singleplayer");
            } else if (style == 1 && m.b("fps").value) wmParts.add(mc.getFps() + " FPS");
        }
        List<String> parts = wmParts;
        String brand = style == 2 ? "luck" : "Luck Visuals";
        int w = f.width(brand) + 18;
        for (String p : parts) w += f.width(p) + 12;
        int h = 18;
        int[] pos = place(col, m.m("position").index == 1, W, w, h);
        HudLayout.bounds("watermark", pos[0], pos[1], w, h);
        Draw.panel(g, pos[0], pos[1], w, h);
        int x = pos[0] + 10;
        g.drawString(f, brand, x, pos[1] + 5, Theme.accent(), true);
        x += f.width(brand) + 8;
        for (String p : parts) {
            Draw.rrect(g, x, pos[1] + 5, 1, 8, 0, Theme.accentSoft(0x55));
            x += 5;
            g.drawString(f, p, x, pos[1] + 5, Theme.TEXT_DIM, true);
            x += f.width(p) + 7;
        }
        if (Style.glow()) Draw.underline(g, pos[0] + 4, pos[1] + h - 1, w - 8);
    }

    private static void coords(GuiGraphics g, Minecraft mc, int W, int[] col) {
        Module m = Modules.COORDS;
        Font f = mc.font;
        boolean dec = m.b("decimals").value;
        double mul = dec ? 10 : 1;
        long kx = Math.round(mc.player.getX() * mul), ky = Math.round(mc.player.getY() * mul), kz = Math.round(mc.player.getZ() * mul);
        if (coordText == null || kx != coordX || ky != coordY || kz != coordZ || dec != coordDec) {
            coordX = kx; coordY = ky; coordZ = kz; coordDec = dec;
            String fmt = dec ? "%.1f / %.1f / %.1f" : "%.0f / %.0f / %.0f";
            coordText = "XYZ  " + String.format(fmt, mc.player.getX(), mc.player.getY(), mc.player.getZ());
        }
        String pos = coordText;
        String dir = m.b("direction").value ? mc.player.getDirection().getSerializedName() : null;
        int w = f.width(pos) + 18;
        if (dir != null) w = Math.max(w, f.width(dir) + 18);
        int h = dir != null ? 30 : 18;
        int[] p = place(col, m.m("position").index == 1, W, w, h);
        HudLayout.bounds("coords", p[0], p[1], w, h);
        Draw.panel(g, p[0], p[1], w, h);
        g.drawString(f, pos, p[0] + 10, p[1] + 5, Theme.TEXT, true);
        if (dir != null) g.drawString(f, dir, p[0] + 10, p[1] + 17, Theme.TEXT_DIM, true);
        if (Style.glow()) Draw.underline(g, p[0] + 4, p[1] + h - 1, w - 8);
    }

    private static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
    }

    private static void potions(GuiGraphics g, Minecraft mc, int W, int[] col) {
        Module m = Modules.POTIONS;
        Font f = mc.font;
        long now = System.currentTimeMillis();
        List<String[]> rows = potionRows;
        List<Float> fracs = potionFracs;
        if (now - potionStamp > 200) {
        potionStamp = now;
        rows.clear();
        fracs.clear();
        for (MobEffectInstance e : mc.player.getActiveEffects()) {
            String base = e.getEffect().value().getDisplayName().getString();
            String name = base + (m.b("levels").value ? " " + roman(e.getAmplifier() + 1) : "");
            String time;
            float frac = 1f;
            if (e.isInfiniteDuration()) time = "∞";
            else {
                int s = e.getDuration() / 20;
                time = (s / 60) + ":" + String.format("%02d", s % 60);
                int mx = Math.max(maxDur.getOrDefault(base, 0), e.getDuration());
                maxDur.put(base, mx);
                frac = e.getDuration() / (float) Math.max(1, mx);
            }
            rows.add(new String[]{name, time});
            fracs.add(frac);
        }
        }
        if (rows.isEmpty()) return;
        boolean bars = m.b("bars").value;
        int w = 90;
        for (String[] r : rows) w = Math.max(w, f.width(r[0]) + f.width(r[1]) + 34);
        int rh = bars ? 16 : 12;
        int h = 20 + rows.size() * rh;
        int[] p = place(col, m.m("position").index == 1, W, w, h);
        HudLayout.bounds("potions", p[0], p[1], w, h);
        Draw.panel(g, p[0], p[1], w, h);
        g.drawString(f, "Potions", p[0] + 10, p[1] + 5, Theme.accent(), true);
        int ry = p[1] + 18;
        for (int i = 0; i < rows.size(); i++) {
            g.drawString(f, rows.get(i)[0], p[0] + 10, ry, Theme.TEXT, true);
            g.drawString(f, rows.get(i)[1], p[0] + w - 10 - f.width(rows.get(i)[1]), ry, Theme.TEXT_DIM, true);
            if (bars) Draw.bar(g, p[0] + 10, ry + 10, w - 20, 2, fracs.get(i), Theme.accent());
            ry += rh;
        }
    }

    private static void cooldowns(GuiGraphics g, Minecraft mc, int W, int H) {
        Module m = Modules.COOLDOWNS;
        Font f = mc.font;
        List<Object[]> rows = cdRows;
        rows.clear();
        for (int i = 0; i < TRACKED.length; i++) {
            if (cdStacks[i] == null) cdStacks[i] = new ItemStack(TRACKED[i]);
            float pr = mc.player.getCooldowns().getCooldownPercent(cdStacks[i], 0f);
            if (pr > 0f) rows.add(new Object[]{cdStacks[i].getHoverName().getString(), pr});
        }
        if (rows.isEmpty()) return;
        int w = 112, h = 20 + rows.size() * 15;
        boolean right = m.m("position").index == 0;
        int x = right ? W - w - 6 : 6, y = H - h - 40;
        HudLayout.bounds("cooldowns", x, y, w, h);
        Draw.panel(g, x, y, w, h);
        g.drawString(f, "Cooldowns", x + 10, y + 5, Theme.accent(), true);
        int ry = y + 18;
        for (Object[] r : rows) {
            float pr = (Float) r[1];
            g.drawString(f, (String) r[0], x + 10, ry, Theme.TEXT, true);
            if (m.b("percent").value) {
                String s = Math.round(pr * 100) + "%";
                g.drawString(f, s, x + w - 10 - f.width(s), ry, Theme.TEXT_DIM, true);
            }
            Draw.bar(g, x + 10, ry + 10, w - 20, 3, 1f - pr, Theme.accent());
            ry += 15;
        }
    }

    private static void targetHud(GuiGraphics g, Minecraft mc, int W, int H) {
        LivingEntity t = CombatState.target();
        if (t == null) return;
        Module m = Modules.TARGET_HUD;
        Font f = mc.font;
        boolean compact = m.m("style").index == 1;
        int w = compact ? 104 : 138, h = compact ? 26 : 44;
        int x, y;
        switch (m.m("position").index) {
            case 1: x = W / 2 - w / 2; y = H - 90 - h; break;
            case 2: x = W - w - 6; y = H / 2 - h / 2; break;
            default: x = W / 2 + 30; y = H / 2 - h / 2;
        }
        HudLayout.bounds("target_hud", x, y, w, h);
        Draw.panel(g, x, y, w, h);
        float hp = t.getHealth(), max = Math.max(1f, t.getMaxHealth());
        float frac = hp / max;
        int hc = frac > 0.5f ? Theme.accent() : (frac > 0.25f ? Theme.YELLOW : Theme.RED);
        String name = t.getName().getString();
        g.drawString(f, name, x + 10, y + 6, Theme.TEXT, true);
        if (m.b("hp_text").value) {
            if (hp != thHp) { thHp = hp; thText = String.format("%.1f", hp); }
            String s = thText;
            g.drawString(f, s, x + w - 10 - f.width(s), y + 6, hc, true);
        }
        Draw.bar(g, x + 10, y + 18, w - 20, compact ? 4 : 6, frac, hc);
        if (!compact) {
            int ty = y + 29;
            StringBuilder sb = new StringBuilder();
            if (m.b("armor").value) sb.append("Armor ").append(t.getArmorValue());
            if (m.b("distance").value) {
                if (sb.length() > 0) sb.append("   ");
                sb.append(String.format("%.1fm", mc.player.distanceTo(t)));
            }
            int c = CombatState.combo();
            if (c > 0) { if (sb.length() > 0) sb.append("   "); sb.append(c).append("x"); }
            if (sb.length() > 0) g.drawString(f, sb.toString(), x + 10, ty, Theme.TEXT_DIM, false);
        }
    }

    private static void hitMarker(GuiGraphics g, int W, int H) {
        float s = CombatState.markerStrength();
        if (s <= 0f) return;
        Module m = Modules.HIT_MARKER;
        int color = ((int) (255 * s) << 24) | Palette.rgb(m.m("color"));
        int cx = W / 2, cy = H / 2;
        int len = m.n("size").i(), th = m.n("thick").i(), style = m.m("style").index;
        int gap = m.n("gap").i() + (int) ((1f - s) * 3);
        if (style == 2) {
            int r = 1 + (int) ((1f - s) * 3);
            Draw.rrect(g, cx - r, cy - r, r * 2 + 1, r * 2 + 1, r, color);
            return;
        }
        if (style == 1) {
            g.fill(cx - gap - len, cy, cx - gap, cy + th, color);
            g.fill(cx + gap, cy, cx + gap + len, cy + th, color);
            g.fill(cx, cy - gap - len, cx + th, cy - gap, color);
            g.fill(cx, cy + gap, cx + th, cy + gap + len, color);
            return;
        }
        for (int i = 0; i < 4; i++) {
            int sx = (i % 2 == 0) ? -1 : 1, sy = (i < 2) ? -1 : 1;
            for (int k = 0; k < len; k++) {
                int x = cx + sx * (gap + k), y = cy + sy * (gap + k);
                g.fill(x, y, x + th, y + th, color);
            }
        }
    }

    private static void combo(GuiGraphics g, Minecraft mc, int W, int H) {
        int c = CombatState.combo();
        if (c <= 0) return;
        Module m = Modules.COMBO;
        Font f = mc.font;
        String t = c + (m.m("style").index == 0 ? " COMBO" : "x");
        int y = H / 2 + 26;
        long now = System.currentTimeMillis();
        if (c != lastCombo) { lastCombo = c; comboPunch = now; }
        float left = 1f - Math.min(1f, (now - comboPunch) / 150f);
        float punch = 1f + 0.3f * left * left;
        boolean plain = m.m("style").index == 1;
        int w = f.width(t) + 22, h = m.b("bar").value ? 20 : 18;
        int x = W / 2 - w / 2;
        if (plain) HudLayout.bounds("combo", W / 2 - (int) (f.width(t) * 1.3f / 2f), y, (int) (f.width(t) * 1.3f), 12);
        else HudLayout.bounds("combo", x, y, w, h);
        float cy = y + (plain ? 6 : h / 2f);
        g.pose().pushMatrix();
        g.pose().translate(W / 2f, cy);
        g.pose().scale(punch, punch);
        g.pose().translate(-W / 2f, -cy);
        if (plain) {
            Draw.scaledText(g, f, t, W / 2f - f.width(t) * 1.3f / 2f, y, 1.3f, Theme.accent(), true);
        } else {
            Draw.panel(g, x, y, w, h);
            g.drawString(f, t, x + 11, y + 5, Theme.accent(), true);
            if (m.b("bar").value) Draw.bar(g, x + 10, y + 15, w - 20, 2, CombatState.comboTimeLeft(), Theme.accentDim());
        }
        g.pose().popMatrix();
    }

    private static void cooldownRing(GuiGraphics g, Minecraft mc, int W, int H) {
        float pr = mc.player.getCooldowns().getCooldownPercent(mc.player.getMainHandItem(), 0f);
        if (pr <= 0f) return;
        Module m = Modules.COOLDOWN_RING;
        int r = m.n("radius").i(), th = m.n("thick").i();
        int cx = W / 2, cy = H / 2;
        int c = 0xFF000000 | Palette.rgb(m.m("color"));
        float done = 1f - pr;
        int step = Math.round(done * 96);
        if (step != ringStep || r != ringR || th != ringTh) buildRing(step, r, th);
        float white = Math.max(0f, (done - 0.6f) / 0.4f);
        int lit = Theme.mix(c, 0xFFFFFFFF, white);
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(0.5f, 0.5f); // podwójna rozdzielczość = gładszy łuk
        for (int i = 0; i < ringCount; i += 4)
            g.fill(ringSpans[i], ringSpans[i + 1], ringSpans[i + 2], ringSpans[i + 1] + 1, ringSpans[i + 3] == 1 ? lit : 0x55101810);
        g.pose().popMatrix();
    }

    /** Liczy poziome odcinki pierścienia; wywoływane tylko przy zmianie postępu lub rozmiaru. */
    private static void buildRing(int step, int r, int th) {
        ringStep = step; ringR = r; ringTh = th; ringCount = 0;
        float outer = r * 2 + th, inner = r * 2 - th;
        double limit = step / 96.0 * Math.PI * 2;
        int o = (int) Math.ceil(outer);
        for (int y = -o; y < o; y++) {
            int start = 0, state = -1;
            for (int x = -o; x <= o; x++) {
                float px = x + 0.5f, py = y + 0.5f;
                float d = px * px + py * py;
                int now = -1;
                if (x < o && d <= outer * outer && d >= inner * inner) {
                    double ang = Math.atan2(px, -py);
                    if (ang < 0) ang += Math.PI * 2;
                    now = ang <= limit ? 1 : 0;
                }
                if (now != state) {
                    if (state >= 0) {
                        if (ringCount + 4 > ringSpans.length) ringSpans = java.util.Arrays.copyOf(ringSpans, ringSpans.length * 2);
                        ringSpans[ringCount++] = start; ringSpans[ringCount++] = y; ringSpans[ringCount++] = x; ringSpans[ringCount++] = state;
                    }
                    start = x; state = now;
                }
            }
        }
    }

    private static void damageNumbers(GuiGraphics g, Minecraft mc, int W, int H) {
        if (!Modules.DAMAGE_NUMBERS.on() || Effects.floats.isEmpty()) return;
        Module m = Modules.DAMAGE_NUMBERS;
        long now = System.currentTimeMillis();
        long dur = (long) m.n("duration").value;
        for (Effects.FloatText ft : Effects.floats) {
            float t = Math.min(1f, (now - ft.start) / (float) dur);
            float ease = 1f - (1f - t) * (1f - t);
            int alpha = (int) (255 * (t < 0.7f ? 1f : (1f - (t - 0.7f) / 0.3f)));
            if (alpha < 8) continue;
            int color = (alpha << 24) | (ft.color & 0xFFFFFF);
            float sz = m.n("size").f() * (t < 0.15f ? 1f + (0.15f - t) * 3f : 1f);
            float x = W / 2f + 40 + ft.ox - mc.font.width(ft.text) * sz / 2f;
            float y = H / 2f - 6 - ease * m.n("rise").f();
            Draw.scaledText(g, mc.font, ft.text, x, y, sz, color, m.b("shadow").value);
        }
    }
}
