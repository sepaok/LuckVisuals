package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayDeque;

/** CPS Counter, Session Stats, Speed Graph i Kill Streak. */
public final class HudNew {
    private HudNew() {}

    private static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static boolean leftDown, rightDown, wasDead;
    private static final long start = System.currentTimeMillis();
    private static int hits, kills, deaths, streak;
    private static long streakAt;
    private static final float[] speeds = new float[60];
    private static int speedPos;
    private static long speedAt;

    public static void hit() { hits++; }

    public static void kill() {
        kills++;
        streak++;
        streakAt = System.currentTimeMillis();
    }

    /** Raz na klatkę: kliknięcia, śmierć i próbki prędkości. */
    public static void frame(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean l = mc.options.keyAttack.isDown(), r = mc.options.keyUse.isDown();
        if (l && !leftDown) left.add(now);
        if (r && !rightDown) right.add(now);
        leftDown = l;
        rightDown = r;
        while (!left.isEmpty() && now - left.peek() > 1000) left.poll();
        while (!right.isEmpty() && now - right.peek() > 1000) right.poll();
        boolean dead = mc.player.isDeadOrDying();
        if (dead && !wasDead) { deaths++; streak = 0; streakAt = 0; }
        wasDead = dead;
        if (now - speedAt >= 100) {
            speedAt = now;
            double dx = mc.player.getX() - mc.player.xo, dz = mc.player.getZ() - mc.player.zo;
            speeds[speedPos] = (float) (Math.sqrt(dx * dx + dz * dz) * 20.0);
            speedPos = (speedPos + 1) % speeds.length;
        }
    }

    public static void cps(GuiGraphics g, Minecraft mc, int W, int H) {
        Font f = mc.font;
        String s = Modules.CPS.b("right").value ? left.size() + " | " + right.size() + " CPS" : left.size() + " CPS";
        int w = HudLayout.width("cps", f.width(s) + 18), h = 18, x = 78, y = H - 68;
        HudLayout.bounds("cps", x, y, w, h);
        Draw.panel(g, x, y, w, h);
        Draw.str(g, f, s, x + 10, y + 5, Theme.TEXT, true);
    }

    public static void session(GuiGraphics g, Minecraft mc, int W, int H) {
        Font f = mc.font;
        long t = (System.currentTimeMillis() - start) / 1000;
        String time = String.format("%d:%02d:%02d", t / 3600, t / 60 % 60, t % 60);
        String[][] rows = {{"Czas gry", time}, {"Trafienia", String.valueOf(hits)}, {"Zabójstwa", String.valueOf(kills)},
                {"Śmierci", String.valueOf(deaths)}, {"K/D", String.format("%.2f", kills / (double) Math.max(1, deaths))}};
        int w = 118, h = 22 + rows.length * 10, x = 6, y = 160;
        HudLayout.bounds("session", x, y, w, h);
        Draw.panel(g, x, y, w, h);
        Draw.header(g, f, "Sesja", x, y, w);
        for (int i = 0; i < rows.length; i++) {
            Draw.str(g, f, rows[i][0], x + 10, y + 21 + i * 10, Theme.TEXT_DIM, false);
            Draw.str(g, f, rows[i][1], x + w - 8 - f.width(rows[i][1]), y + 21 + i * 10, Theme.TEXT, false);
        }
    }

    public static void graph(GuiGraphics g, Minecraft mc, int W, int H) {
        Font f = mc.font;
        int w = speeds.length * 2 + 20, h = 52, x = W - w - 6, y = 40;
        HudLayout.bounds("graph", x, y, w, h);
        Draw.panel(g, x, y, w, h);
        float max = 8f;
        for (float v : speeds) max = Math.max(max, v);
        String now = String.format("%.1f b/s", speeds[(speedPos + speeds.length - 1) % speeds.length]);
        Draw.str(g, f, "Prędkość", x + 10, y + 5, Theme.TEXT_DIM, false);
        Draw.str(g, f, now, x + w - 10 - f.width(now), y + 5, Theme.TEXT, false);
        int base = y + h - 6;
        for (int i = 0; i < speeds.length; i++) {
            int bar = Math.max(1, Math.round(speeds[(speedPos + i) % speeds.length] / max * 30f));
            Draw.fill(g, x + 10 + i * 2, base - bar, x + 11 + i * 2, base, Theme.accent());
        }
    }

    /** Baner z serią zabójstw pod wyspą. */
    public static void streak(GuiGraphics g, Minecraft mc, int W) {
        Module m = Modules.KILL_STREAK;
        long age = System.currentTimeMillis() - streakAt;
        if (streakAt == 0 || streak < m.n("from").i() || age > 2500 + pl.sepaok.luckvisuals.fx.TextFx.duration()) return;
        Font f = mc.font;
        String[] names = {"", "PIERWSZA KREW", "DOUBLE KILL", "TRIPLE KILL", "QUADRA KILL", "PENTA KILL"};
        String s = (streak < names.length ? names[streak] : "NIE DO ZATRZYMANIA") + "  x" + streak;
        float pop = Math.max(0f, 1f - age / 200f);
        g.pose().pushMatrix();
        g.pose().translate(W / 2f, 62f);
        float sc = m.n("size").f() * (1f + 0.5f * pop * pop);
        g.pose().scale(sc, sc);
        int rgb = Palette.rgb(m.m("color").index, Palette.phase());
        pl.sepaok.luckvisuals.fx.TextFx.draw(g, f, s, -f.width(s) / 2, -4, i -> rgb, 1f, true, (age - 2500) / (float) pl.sepaok.luckvisuals.fx.TextFx.duration());
        g.pose().popMatrix();
    }
}
