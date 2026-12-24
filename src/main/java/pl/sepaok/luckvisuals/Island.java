package pl.sepaok.luckvisuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import pl.sepaok.luckvisuals.lyrics.Cover;
import pl.sepaok.luckvisuals.lyrics.Music;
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
    private static int mode = -1;
    private static long modeChanged, pausedSince;
    private static String shownTrack = "", shownLine = "", title = "", artist = "", sub1 = "", sub2 = "", old1 = "", old2 = "";
    private static int shownWidth;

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

        boolean music = false;
        if (Modules.ISLAND.b("music").value && Music.info != null) {
            if (Music.info.playing) pausedSince = 0;
            else if (pausedSince == 0) pausedSince = now;
            music = pausedSince == 0 || now - pausedSince < 8000;
        }
        int next = note ? 1 : (t != null ? 2 : (music ? 3 : 0));
        if (next != mode) { mode = next; modeChanged = now; }

        float tw = 44f, th = 14f;
        if (mode == 1) tw = Math.min(240, f.width(text) + 28);
        else if (mode == 2) { tw = 150f; th = 26f; }
        else if (mode == 3) {
            tw = 210f;
            prepareMusic(f, textWidth((int) tw));
            th = sub2.isEmpty() ? 34f : 44f;
        }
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
        if (mode == 3) Skin.use(Modules.ISLAND, "music_palette");
        int r = Math.min(h / 2, 12);
        Draw.shadow(g, x, y, w, h, r);
        if (Style.glow()) Draw.rrect(g, x - 2, y - 2, w + 4, h + 4, r + 2, Theme.accentSoft(0x16));
        Draw.rrect(g, x, y, w, h, r, 0xEC000000 | Theme.panelRgb);
        if (Style.glow()) Draw.gradient(g, x + r, y + 1, x + w - r, y + h / 2, 0x14FFFFFF, 0x00FFFFFF);
        Draw.outline(g, x, y, w, h, r, Theme.accentSoft(0x55));

        float base = Theme.alpha;
        float in = Math.min(1f, (now - modeChanged) / 200f);
        Theme.alpha = base * in;
        g.enableScissor(x + 2, y, x + w - 2, y + h); // nic nie wystaje podczas zmiany rozmiaru
        if (mode == 1) {
            Draw.centered(g, f, Draw.ellipsize(f, text, Math.max(0, w - 16)), cx, y + (h - 8) / 2, Theme.accent(), false);
        } else if (mode == 2 && t != null) {
            float hp = t.getHealth(), max = Math.max(1f, t.getMaxHealth());
            float key = hp / max;
            if (key != hpKey) { hpKey = key; hpText = String.format("%.0f%%", key * 100f); }
            Draw.str(g, f, Draw.ellipsize(f, t.getName().getString(), Math.max(0, w - 62)), x + 12, y + 5, Theme.TEXT, false);
            Draw.str(g, f, hpText, x + w - 12 - f.width(hpText), y + 5, Theme.TEXT_DIM, false);
            Draw.bar(g, x + 12, y + 17, Math.max(1, w - 24), 4, key, key > 0.5f ? Theme.accent() : (key > 0.25f ? Theme.YELLOW : Theme.RED));
        } else if (mode == 3 && Music.info != null) {
            music(g, f, x, y, w, h, now, base * in);
        } else if (mode == 0) {
            for (int i = -1; i <= 1; i++) Draw.rrect(g, cx + i * 7 - 2, y + h / 2 - 1, 4, 3, 1, Theme.accentDim());
        }
        g.disableScissor();
        Theme.alpha = base;
        g.pose().popMatrix();
    }

    private static int textWidth(int w) {
        return w - (Modules.ISLAND.b("cover").value ? 38 : 12) - 10;
    }

    /** Przelicza napisy tylko po zmianie utworu, linii albo szerokości. */
    private static void prepareMusic(Font f, int width) {
        String line = Modules.ISLAND.b("music_lyrics").value ? Music.line() : "";
        boolean newTrack = !Music.key.equals(shownTrack);
        if (!newTrack && line.equals(shownLine) && width == shownWidth) return;
        old1 = newTrack ? "" : sub1;
        old2 = newTrack ? "" : sub2;
        shownTrack = Music.key;
        shownLine = line;
        shownWidth = width;
        title = Draw.ellipsize(f, Music.info.title.isBlank() ? "Nieznany utwór" : Music.info.title, width);
        artist = Draw.ellipsize(f, Music.info.artist.isBlank() ? "Nieznany wykonawca" : Music.info.artist, width);
        String text2 = line.isBlank() ? artist : line;
        sub1 = text2;
        sub2 = "";
        if (f.width(text2) > width) { // maksymalnie dwie linie, łamane na spacji
            String head = f.plainSubstrByWidth(text2, width);
            int space = head.lastIndexOf(' ');
            if (space > 0) head = head.substring(0, space);
            sub1 = head;
            sub2 = Draw.ellipsize(f, text2.substring(head.length()).trim(), width);
        }
    }

    private static void music(GuiGraphics g, Font f, int x, int y, int w, int h, long now, float base) {
        boolean cover = Modules.ISLAND.b("cover").value;
        float track = Math.min(1f, (now - Music.trackChanged) / 300f);
        Theme.alpha = base * track;
        int tx = x + (cover ? 38 : 12);
        if (cover) {
            int cy = y + (h - 26) / 2;
            Identifier art = Cover.get(Music.key);
            if (art != null) {
                g.blit(RenderPipelines.GUI_TEXTURED, art, x + 6, cy, 0f, 0f, 26, 26, Cover.SIZE, Cover.SIZE, Cover.SIZE, Cover.SIZE, Draw.faded(0xFFFFFFFF));
            } else { // zastępcza nutka
                Draw.rrect(g, x + 6, cy, 26, 26, 6, Theme.accentSoft(0x2A));
                Draw.fill(g, x + 21, cy + 6, x + 23, cy + 18, Theme.accent());
                Draw.fill(g, x + 23, cy + 6, x + 26, cy + 9, Theme.accent());
                Draw.rrect(g, x + 15, cy + 16, 8, 6, 3, Theme.accent());
            }
        }
        Draw.str(g, f, title, tx, y + 5, Theme.TEXT, false);
        float p = Math.min(1f, (now - Music.lineChanged) / 220f);
        float e = p * p * (3f - 2f * p);
        int color = Music.line().isBlank() || !Modules.ISLAND.b("music_lyrics").value ? Theme.TEXT_DIM : Theme.accent();
        float a = Theme.alpha;
        if (p < 1f && !old1.isEmpty()) { // poprzednia linia zanika, nowa wsuwa się od dołu
            Theme.alpha = a * Math.max(0f, 1f - e * 2f);
            int off = Math.round(-e * 6f);
            Draw.str(g, f, old1, tx, y + 17 + off, color, false);
            if (!old2.isEmpty() && h >= 42) Draw.str(g, f, old2, tx, y + 27 + off, color, false);
        }
        Theme.alpha = a * e;
        int off = Math.round((1f - e) * 6f);
        Draw.str(g, f, sub1, tx, y + 17 + off, color, false);
        if (!sub2.isEmpty()) Draw.str(g, f, sub2, tx, y + 27 + off, color, false);
        Theme.alpha = a;
        if (Music.info.end > 0) {
            int bw = x + w - 10 - tx;
            float frac = (float) Math.max(0, Math.min(1, Music.position / Music.info.end));
            Draw.fill(g, tx, y + h - 4, tx + bw, y + h - 3, Theme.accentSoft(0x33));
            Draw.fill(g, tx, y + h - 4, tx + Math.round(bw * frac), y + h - 3, Theme.accent());
        }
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
