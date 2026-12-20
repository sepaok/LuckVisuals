package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import pl.sepaok.luckvisuals.Draw;
import pl.sepaok.luckvisuals.HudLayout;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.Theme;
import pl.sepaok.luckvisuals.lyrics.LyricsProvider;
import pl.sepaok.luckvisuals.lyrics.MediaWatcher;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** 3D Lyrics: linijki tekstu aktualnego utworu (Spotify) unoszą się w przestrzeni wokół gracza. */
public final class Lyrics {
    private Lyrics() {}

    private static final class FL { String text; double x, y, z, refDist; long born; long life; }
    private static final List<FL> floaters = new ArrayList<>();
    private static final Random R = new Random();
    private static String trackKey = "";
    private static LyricsProvider.Line[] lines;
    private static int lastIdx = -2;
    private static long lastFrame;

    /** Uruchamia/zatrzymuje odczyt systemowy zależnie od stanu modułu. */
    public static void tick() {
        if (Modules.LYRICS.on()) MediaWatcher.start(); else if (MediaWatcher.get() != null || !"wyłączone".equals(MediaWatcher.status())) MediaWatcher.stop();
    }

    private static int idxFor(double pos) {
        if (lines == null || lines.length == 0) return -1;
        int lo = 0, hi = lines.length - 1, ans = -1;
        while (lo <= hi) { int mid = (lo + hi) >>> 1; if (lines[mid].t <= pos) { ans = mid; lo = mid + 1; } else hi = mid - 1; }
        return ans;
    }

    /** Aktualizuje stan (utwór, indeks linii); zwraca aktualną pozycję lub -1. */
    private static double update(Module m) {
        MediaWatcher.Info in = MediaWatcher.get();
        if (in == null) { lines = null; trackKey = ""; floaters.clear(); lastIdx = -2; return -1; }
        String key = in.key();
        if (!key.equals(trackKey)) { trackKey = key; lines = null; floaters.clear(); lastIdx = -2; }
        if (lines == null) lines = LyricsProvider.get(in.artist, in.title, in.end, m.b("online").value);
        double pos = in.position() + m.n("offset").value / 1000.0;
        if (!in.playing || lines == null || lines.length == 0) return pos;
        int idx = idxFor(pos);
        if (idx != lastIdx) {
            boolean jump = lastIdx < 0 || Math.abs(idx - lastIdx) > 1;
            lastIdx = idx;
            if (jump) floaters.clear();
            if (idx >= 0 && !lines[idx].text.isEmpty() && m.m("mode").index == 0) spawn(m, lines[idx], idx);
        }
        return pos;
    }

    private static void spawn(Module m, LyricsProvider.Line line, int idx) {
        double next = idx + 1 < lines.length ? lines[idx + 1].t : line.t + 4;
        double dur = Math.max(1.8, Math.min(9.0, next - line.t)) + 1.4;
        double[] f = Fx3D.fwd();
        double yaw = Math.atan2(-f[0], f[2]);
        double spread = Math.toRadians(m.n("spread").value);
        double a = yaw + (R.nextDouble() * 2 - 1) * spread, p = Math.toRadians(m.n("height").value) + (R.nextDouble() - 0.3) * 0.25;
        double d = m.n("distance").value;
        FL fl = new FL();
        fl.text = line.text;
        fl.x = Fx3D.camX() - Math.sin(a) * Math.cos(p) * d;
        fl.y = Fx3D.camY() + Math.sin(p) * d;
        fl.z = Fx3D.camZ() + Math.cos(a) * Math.cos(p) * d;
        fl.refDist = d;
        fl.born = System.currentTimeMillis(); fl.life = (long) (dur * 1000);
        floaters.add(fl);
        int max = m.n("lines").i();
        while (floaters.size() > max) floaters.remove(0);
    }

    /** Tekst z gradientem kolorów między znakami (opcjonalnie przesuwany w czasie). */
    private static net.minecraft.network.chat.Component gradient(String text, int a, int b, double shift) {
        net.minecraft.network.chat.MutableComponent out = net.minecraft.network.chat.Component.empty();
        int n = Math.max(1, text.length() - 1);
        for (int i = 0; i < text.length(); i++) {
            double t = (double) i / n;
            t = shift > 0 ? 0.5 + 0.5 * Math.sin((t + shift) * Math.PI * 2) : t;
            out.append(net.minecraft.network.chat.Component.literal(String.valueOf(text.charAt(i))).withColor(Fx3D.blend(a, b, t)));
        }
        return out;
    }

    private static int argb(int rgb, double alpha) { return (Math.max(8, Math.min(255, (int) (alpha * 255))) << 24) | (rgb & 0xFFFFFF); }

    /** Tryb 3D: tekst zakotwiczony w świecie, rzutowany na ekran (pełny układ ekranu, bez skali HUD). */
    public static void renderWorld(GuiGraphics g, Minecraft mc) {
        Module m = Modules.LYRICS;
        if (m.m("mode").index != 0) { update(m); return; }
        Fx3D.begin(g, mc);
        update(m);
        if (floaters.isEmpty()) return;
        Font f = mc.font;
        long now = System.currentTimeMillis();
        double dt = Math.min(0.1, (now - lastFrame) / 1000.0); lastFrame = now;
        int cA = Palette.rgb(m.m("color").index, Palette.phase()), cB = Palette.rgb(m.m("color2").index, Palette.phase());
        int fill = m.m("fill").index;
        int glowC = Palette.rgb(m.m("color3").index, Palette.phase());
        double shift = fill == 2 ? (System.currentTimeMillis() % 3000L) / 3000.0 : 0.0;
        boolean glow = m.b("glow").value;
        double size = m.n("size").value;
        Iterator<FL> it = floaters.iterator();
        int i = 0, n = floaters.size();
        while (it.hasNext()) {
            FL fl = it.next();
            double age = (now - fl.born) / 1000.0, life = fl.life / 1000.0;
            if (age > life) { it.remove(); continue; }
            double alpha = Math.min(1.0, Math.min(age / 0.35, (life - age) / 0.7));
            double rank = n <= 1 ? 1.0 : 0.45 + 0.55 * (++i) / n;      // starsze linie są ciemniejsze
            if (!Fx3D.project(fl.x, fl.y, fl.z)) continue;
            double depth = Fx3D.lastDepth();
            float sc = (float) Math.max(0.25, Math.min(12.0, size * fl.refDist / depth));
            sc = Math.round(sc * 16f) / 16f;                 // kwantyzacja: mniej migotania liter
            float px = Math.round(Fx3D.lastX() * 4.0) / 4f, py = Math.round(Fx3D.lastY() * 4.0) / 4f;
            int w = f.width(fl.text);
            g.pose().pushMatrix();
            g.pose().translate(px, py);
            g.pose().scale(sc, sc);
            if (glow) {
                int gc = argb(glowC, alpha * rank * 0.35);
                g.drawString(f, fl.text, -w / 2 - 1, -4, gc, false);
                g.drawString(f, fl.text, -w / 2 + 1, -4, gc, false);
                g.drawString(f, fl.text, -w / 2, -5, gc, false);
                g.drawString(f, fl.text, -w / 2, -3, gc, false);
            }
            if (fill == 0) g.drawString(f, fl.text, -w / 2, -4, argb(cA, alpha * rank), true);
            else g.drawString(f, gradient(fl.text, cA, cB, shift), -w / 2, -4, argb(0xFFFFFF, alpha * rank), true);
            g.pose().popMatrix();
        }
    }

    /** Karta „now playing” + (w trybie Ekran) bieżące linijki; rysowana w zeskalowanym przebiegu HUD. */
    public static void hud(GuiGraphics g, Minecraft mc, int W, int H) {
        Module m = Modules.LYRICS;
        Font f = mc.font;
        MediaWatcher.Info in = MediaWatcher.get();
        double pos = in == null ? 0 : in.position() + m.n("offset").value / 1000.0;

        if (m.m("mode").index == 1 && in != null && lines != null && lines.length > 0 && in.playing) {
            int idx = idxFor(pos);
            int base = H - 78;
            for (int d = -1; d <= 1; d++) {
                int k = idx + d;
                if (k < 0 || k >= lines.length || lines[k].text.isEmpty()) continue;
                boolean cur = d == 0;
                int c = cur ? (0xFF000000 | Palette.rgb(m.m("color").index, Palette.phase())) : Theme.a(0xFFFFFF, 110);
                boolean grad = cur && m.m("fill").index > 0;
                String s = lines[k].text;
                float sc = (float) (cur ? 1.6 * m.n("size").value : 1.0);
                g.pose().pushMatrix();
                g.pose().translate(W / 2f, base + d * 16);
                g.pose().scale(sc, sc);
                if (grad) g.drawString(f, gradient(s, Palette.rgb(m.m("color").index, Palette.phase()), Palette.rgb(m.m("color2").index, Palette.phase()), m.m("fill").index == 2 ? (System.currentTimeMillis() % 3000L) / 3000.0 : 0.0), -f.width(s) / 2, -4, 0xFFFFFFFF, true);
                else g.drawString(f, s, -f.width(s) / 2, -4, c, true);
                g.pose().popMatrix();
            }
        }

        boolean card = m.b("card").value, dbg = m.b("debug").value;
        if (!card && !dbg) return;
        String l1 = in != null ? in.title : "3D Lyrics", l2 = in != null ? in.artist : MediaWatcher.status();
        int w = Math.max(130, Math.max(f.width(l1), f.width(l2)) + 22), h = dbg ? 40 : 32;
        int x = W / 2 - w / 2, y = H - 150;
        HudLayout.bounds("lyrics", x, y, w, h);
        Draw.panel(g, x, y, w, h);
        g.drawString(f, l1, x + 10, y + 5, Theme.TEXT, true);
        g.drawString(f, l2, x + 10, y + 15, Theme.TEXT_DIM, false);
        if (in != null && in.end > 0) Draw.bar(g, x + 10, y + 26, w - 20, 2, (float) (in.position() / in.end), Theme.accent());
        if (dbg) {
            String st = in == null ? MediaWatcher.status() : LyricsProvider.state(in.key());
            g.drawString(f, st, x + 10, y + 30, Theme.accentDim(), false);
        }
    }
}
