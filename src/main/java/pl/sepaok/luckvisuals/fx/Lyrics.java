package pl.sepaok.luckvisuals.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import pl.sepaok.luckvisuals.Draw;
import pl.sepaok.luckvisuals.HudLayout;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.Theme;
import pl.sepaok.luckvisuals.lyrics.LyricsProvider;
import pl.sepaok.luckvisuals.lyrics.MediaWatcher;
import pl.sepaok.luckvisuals.lyrics.Music;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 3D Lyrics: linijki tekstu aktualnego utworu unoszą się w przestrzeni wokół gracza. */
public final class Lyrics {
    private Lyrics() {}

    /** Jedna linijka w świecie; łamanie i szerokości liczone raz, przy utworzeniu. */
    private static final class FL {
        String[] rows; int[] widths; Component[] colored; int maxWidth;
        double x, y, z, refDist, age, life, yawOff, pitch, yaw;
    }

    private static final int WRAP = 220;
    // ogniskowa odniesienia: ekran o wysokości 360 px GUI przy FOV 70
    private static final double REF_FOCAL = 180.0 / Math.tan(Math.toRadians(35));

    private static final List<FL> floaters = new ArrayList<>();
    private static final Random R = new Random();
    private static String spawnedKey = "";
    private static int spawnedIndex = -1, seenSeek;
    private static long lastNanos;
    private static Object level;
    private static long coloredStamp;
    private static int side = 1;
    // wspólny „wózek” dla napisów: płynnie dogania obrót i pozycję kamery
    private static double followYaw, anchorX, anchorY, anchorZ;
    private static boolean turning;

    /** Uruchamia/zatrzymuje odczyt systemowy zależnie od ustawień. */
    public static void tick() {
        boolean wanted = Modules.LYRICS.on() || (Modules.ISLAND.on() && Modules.ISLAND.b("music").value);
        if (wanted) MediaWatcher.start();
        else if (!"wyłączone".equals(MediaWatcher.status())) MediaWatcher.stop();
    }

    private static List<String> wrap(Font f, String text, int width, int maxRows) {
        List<String> out = new ArrayList<>();
        String rest = text.trim();
        while (!rest.isEmpty() && out.size() < maxRows - 1 && f.width(rest) > width) {
            String head = f.plainSubstrByWidth(rest, width);
            int space = head.lastIndexOf(' ');
            if (space > 0) head = head.substring(0, space);
            if (head.isEmpty()) break;
            out.add(head);
            rest = rest.substring(head.length()).trim();
        }
        if (!rest.isEmpty()) out.add(Draw.ellipsize(f, rest, width));
        return out;
    }

    private static void fadeOutAll() {
        for (FL fl : floaters) fl.life = Math.min(fl.life, fl.age + Modules.LYRICS.n("vanish_time").value);
    }

    private static void spawn(Module m, Font f, int index) {
        LyricsProvider.Line line = Music.lines[index];
        if (line.text.isBlank()) return;
        double next = index + 1 < Music.lines.length ? Music.lines[index + 1].t : line.t + 4;
        FL fl = new FL();
        List<String> rows = wrap(f, line.text, WRAP, 3);
        fl.rows = rows.toArray(new String[0]);
        fl.widths = new int[fl.rows.length];
        for (int i = 0; i < fl.rows.length; i++) {
            fl.widths[i] = f.width(fl.rows[i]);
            fl.maxWidth = Math.max(fl.maxWidth, fl.widths[i]);
        }
        fl.life = Math.max(1.8, Math.min(9.0, next - line.t)) + 1.4;
        double[] fwd = Fx3D.fwd();
        side = -side; // na przemian po lewej i prawej, żeby linie się nie nakładały
        fl.yawOff = side * (0.15 + 0.85 * R.nextDouble()) * Math.toRadians(m.n("spread").value) * 0.45;
        boolean follow = m.b("follow").value;
        double yaw = (follow ? followYaw : Math.atan2(-fwd[0], fwd[2])) + fl.yawOff;
        double pitch = Math.toRadians(m.n("height").value + (Math.floorMod(index, 3) - 1) * 6);
        double d = m.n("distance").value;
        fl.pitch = pitch;
        fl.yaw = yaw;
        fl.x = Fx3D.camX() - Math.sin(yaw) * Math.cos(pitch) * d;
        fl.y = Fx3D.camY() + Math.sin(pitch) * d;
        fl.z = Fx3D.camZ() + Math.cos(yaw) * Math.cos(pitch) * d;
        fl.refDist = d;
        floaters.add(fl);
        coloredStamp = 0;
        int max = m.n("lines").i();
        while (floaters.size() > max) floaters.remove(0);
    }

    /** Tekst z gradientem między znakami; wynik jest cache'owany. */
    private static Component gradient(String text, int a, int b, double shift) {
        MutableComponent out = Component.empty();
        int n = Math.max(1, text.length() - 1);
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            double t = (double) i / n;
            t = shift > 0 ? 0.5 + 0.5 * Math.sin((t + shift) * Math.PI * 2) : t;
            out.append(Component.literal(new String(Character.toChars(cp))).withColor(Fx3D.blend(a, b, t)));
            i += Character.charCount(cp);
        }
        return out;
    }

    private static void recolor(Module m, long now) {
        int fill = m.m("fill").index;
        // animowany gradient i palety zmienne w czasie: odświeżanie 20 razy na sekundę
        if (coloredStamp != 0 && now - coloredStamp < 50) return;
        coloredStamp = now;
        int a = Palette.rgb(m.m("color").index, Palette.phase()), b = Palette.rgb(m.m("color2").index, Palette.phase());
        double shift = fill == 2 ? (now % 3000L) / 3000.0 : 0.0;
        for (FL fl : floaters) {
            fl.colored = new Component[fl.rows.length];
            for (int i = 0; i < fl.rows.length; i++)
                fl.colored[i] = fill == 0 ? Component.literal(fl.rows[i]).withColor(a) : gradient(fl.rows[i], a, b, shift);
        }
    }

    /** Tryb 3D: tekst zakotwiczony w świecie, rzutowany na ekran (bez skali HUD). */
    public static void renderWorld(GuiGraphics g, Minecraft mc) {
        Module m = Modules.LYRICS;
        Music.update();
        long nanos = System.nanoTime();
        double dt = Math.min(0.1, (nanos - lastNanos) / 1e9);
        lastNanos = nanos;
        if (m.m("mode").index != 0 || mc.level != level) {
            level = mc.level;
            floaters.clear();
            spawnedIndex = -1;
            if (m.m("mode").index != 0) return;
        }
        Fx3D.begin(g, mc);
        Font f = mc.font;

        if (!Music.key.equals(spawnedKey)) { spawnedKey = Music.key; spawnedIndex = -1; fadeOutAll(); }
        if (Music.seekCount != seenSeek) { seenSeek = Music.seekCount; spawnedIndex = -1; fadeOutAll(); }
        boolean paused = Music.info == null || !Music.info.playing;
        boolean follow = m.b("follow").value;
        if (follow) follow(m, dt);
        if (!paused && Music.lines != null && Music.index >= 0 && Music.index < Music.lines.length && Music.index > spawnedIndex) {
            spawnedIndex = Music.index;
            spawn(m, f, spawnedIndex);
        }
        if (floaters.isEmpty()) return;
        if (m.b("deep").value) { // rysowane w świecie przez renderDeep
            recolor(m, System.currentTimeMillis());
            for (int i = floaters.size() - 1; i >= 0; i--) {
                FL fl = floaters.get(i);
                if (!paused) fl.age += dt;
                place(fl, follow);
                if (fl.age >= fl.life) floaters.remove(i);
            }
            return;
        }

        long now = System.currentTimeMillis();
        recolor(m, now);
        boolean outline = m.b("outline").value;
        float gui = (float) mc.getWindow().getGuiScale(); // do przyciągania tekstu do pikseli ekranu
        double size = m.n("size").value;
        int W = Fx3D.screenW(), H = Fx3D.screenH();
        double focal = Fx3D.screenFocal();

        for (int i = floaters.size() - 1; i >= 0; i--) {
            FL fl = floaters.get(i);
            if (!paused) fl.age += dt; // w pauzie napisy stoją
            if (follow) {
                double yaw = followYaw + fl.yawOff;
                fl.x = anchorX - Math.sin(yaw) * Math.cos(fl.pitch) * fl.refDist;
                fl.y = anchorY + Math.sin(fl.pitch) * fl.refDist;
                fl.z = anchorZ + Math.cos(yaw) * Math.cos(fl.pitch) * fl.refDist;
            }
            double dx = fl.x - Fx3D.camX(), dy = fl.y - Fx3D.camY(), dz = fl.z - Fx3D.camZ();
            if (fl.age >= fl.life || dx * dx + dy * dy + dz * dz > sq(fl.refDist * 3 + 8)) floaters.remove(i); // też po teleportacji
        }
        int n = floaters.size();
        for (int i = 0; i < n; i++) {
            FL fl = floaters.get(i);
            if (fl.colored == null || !Fx3D.projectFree(fl.x, fl.y, fl.z)) continue;
            double depth = Fx3D.lastDepth();
            if (depth < 1.0) continue;
            float sc = (float) (size * focal * fl.refDist / (REF_FOCAL * depth));
            sc = (float) Math.min(sc, 0.9 * W / Math.max(1, fl.maxWidth));
            // cała liczba pikseli ekranu na piksel czcionki i start w równym pikselu = ostre litery
            sc = Math.max(1, Math.round(sc * gui)) / gui;
            float px = Math.round((float) Fx3D.lastX() * gui) / gui, py = Math.round((float) Fx3D.lastY() * gui) / gui;
            float halfW = fl.maxWidth * sc / 2f, halfH = fl.rows.length * 5 * sc + 2;
            if (px + halfW < 0 || px - halfW > W || py + halfH < 0 || py - halfH > H) continue;
            g.pose().pushMatrix();
            g.pose().translate(px, py);
            g.pose().scale(sc, sc);
            int top = -fl.rows.length * 5 + 1;
            double fadeFor = m.n("vanish_time").value;
            float gone = (float) ((fl.age - (fl.life - fadeFor)) / fadeFor);
            int style = m.m("vanish").index;
            int appear = m.m("appear").index;
            if (gone <= 0 && appear > 0 && fl.age < 0.7) { gone = (float) (1 - fl.age / 0.7); style = appear - 1; }
            if (gone > 0) { // znikanie albo pojawianie: animacja liter
                int anim = style;
                float progress = gone;
                int fill = m.m("fill").index;
                int a = Palette.rgb(m.m("color").index, Palette.phase()), b = Palette.rgb(m.m("color2").index, Palette.phase());
                for (int row = 0; row < fl.rows.length; row++) {
                    double len = Math.max(1, fl.rows[row].length() - 1);
                    TextFx.draw(g, f, fl.rows[row], -fl.widths[row] / 2, top + row * 10,
                            k -> fill == 0 ? a : Fx3D.blend(a, b, k / len), 1f, true, progress, anim);
                }
                g.pose().popMatrix();
                continue;
            }
            for (int row = 0; row < fl.rows.length; row++) {
                int x = -fl.widths[row] / 2, y = top + row * 10;
                if (outline) {
                    g.drawString(f, fl.rows[row], x - 1, y, 0xFF000000, false);
                    g.drawString(f, fl.rows[row], x + 1, y, 0xFF000000, false);
                    g.drawString(f, fl.rows[row], x, y - 1, 0xFF000000, false);
                    g.drawString(f, fl.rows[row], x, y + 1, 0xFF000000, false);
                }
                g.drawString(f, fl.colored[row], x, y, 0xFFFFFFFF, !outline);
            }
            g.pose().popMatrix();
        }
    }

    private static void place(FL fl, boolean follow) {
        if (!follow) return;
        double yaw = followYaw + fl.yawOff;
        fl.x = anchorX - Math.sin(yaw) * Math.cos(fl.pitch) * fl.refDist;
        fl.y = anchorY + Math.sin(fl.pitch) * fl.refDist;
        fl.z = anchorZ + Math.cos(yaw) * Math.cos(fl.pitch) * fl.refDist;
        fl.yaw = yaw;
    }

    /** Napisy jako bryły w świecie: warstwy liter jedna za drugą dają grubość i perspektywę. */
    public static void renderDeep(WorldRenderContext context) {
        Module m = Modules.LYRICS;
        Minecraft mc = Minecraft.getInstance();
        if (!m.on() || !m.b("deep").value || m.m("mode").index != 0 || mc.level == null || floaters.isEmpty()) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Font f = mc.font;
        PoseStack pose = context.matrices() != null ? context.matrices() : new PoseStack();
        SubmitNodeCollector nodes = context.commandQueue();
        double size = m.n("size").value, depth = m.n("depth").value, fadeFor = m.n("vanish_time").value;
        int a = Palette.rgb(m.m("color").index, Palette.phase()), b = Palette.rgb(m.m("color2").index, Palette.phase());
        boolean one = m.m("fill").index == 0;
        for (FL fl : floaters) {
            if (fl.colored == null) continue;
            double gone = (fl.age - (fl.life - fadeFor)) / fadeFor;
            int style = m.m("vanish").index;
            boolean appearing = gone <= 0 && m.m("appear").index > 0 && fl.age < 0.7;
            if (appearing) { gone = 1 - fl.age / 0.7; style = m.m("appear").index - 1; }
            gone = Math.max(0, Math.min(1, gone));
            float unit = (float) (size * fl.refDist / REF_FOCAL);
            pose.pushPose();
            pose.translate(fl.x - cam.x, fl.y - cam.y, fl.z - cam.z);
            // przodem do gracza, lekko z ukosa, żeby było widać boki liter
            pose.mulPose(Axis.YP.rotation((float) (Math.PI - fl.yaw + (fl.yawOff > 0 ? 0.28 : -0.28))));
            pose.mulPose(Axis.XP.rotation((float) fl.pitch));
            pose.scale(unit, -unit, unit);
            int top = -fl.rows.length * 5 + 1;
            for (int row = 0; row < fl.rows.length; row++) {
                String text = fl.rows[row];
                float x = -fl.widths[row] / 2f, y = top + row * 11;
                if (gone <= 0) {
                    solid(nodes, pose, f, fl.colored[row].getVisualOrderText(), Component.literal(text), x, y, depth, a, b, 1);
                    continue;
                }
                int n = text.length();
                for (int i = 0; i < n; i++) { // każda litera osobno
                    String ch = text.substring(i, i + 1);
                    float cx = x + f.width(text.substring(0, i));
                    double k = Math.max(0, Math.min(1, gone * 1.6 - 0.6 * i / Math.max(1, n)));
                    double alpha = 1 - k;
                    if (alpha < 0.05 || ch.isBlank()) continue;
                    pose.pushPose();
                    pose.translate(cx + f.width(ch) / 2f, y + 4f, 0f);
                    switch (style) {
                        case 1 -> { pose.translate(0f, (float) (k * k * 40), 0f); pose.mulPose(Axis.ZP.rotation((float) (k * (i % 2 == 0 ? 1.4 : -1.4)))); }
                        case 2, 3 -> pose.translate((float) (Math.sin(i * 12.9) * k * 25), (float) (Math.cos(i * 7.3) * k * 25), (float) (Math.sin(i * 3.1) * k * 20));
                        case 6 -> pose.mulPose(Axis.YP.rotation((float) (k * 6)));
                        case 7 -> pose.translate(0f, (float) (Math.sin(k * 9 + i) * 6 * k), 0f);
                        default -> pose.translate(0f, 0f, (float) (-k * 18));
                    }
                    pose.translate(-f.width(ch) / 2f, -4f, 0f);
                    int col = one ? a : Fx3D.blend(a, b, i / (double) Math.max(1, n - 1));
                    solid(nodes, pose, f, Component.literal(ch).withColor(col).getVisualOrderText(), Component.literal(ch), 0, 0, depth, a, b, alpha);
                    pose.popPose();
                }
            }
            pose.popPose();
        }
    }

    private static void solid(SubmitNodeCollector nodes, PoseStack pose, Font f, FormattedCharSequence front, Component plain,
                              float x, float y, double depth, int a, int b, double alpha) {
        int layers = 8, al = Math.max(8, (int) (alpha * 255)) << 24;
        FormattedCharSequence back = plain.getVisualOrderText();
        int side = Fx3D.blend(a, b, 0.5);
        for (int i = layers; i >= 1; i--) { // od najdalszej do najbliższej
            int col = al | Fx3D.shade(side, 0.18 + 0.34 * (1 - i / (double) layers));
            pose.pushPose();
            pose.translate(0f, 0f, (float) (-i * 0.5 * depth));
            nodes.order(layers - i).submitText(pose, x, y, back, false, Font.DisplayMode.SEE_THROUGH, 0xF000F0, col, 0, 0);
            pose.popPose();
        }
        nodes.order(layers + 1).submitText(pose, x, y, front, false, Font.DisplayMode.SEE_THROUGH, 0xF000F0, al | 0xFFFFFF, 0, 0);
    }

    /** Martwa strefa, potem łagodne dogonienie z ograniczoną prędkością: napisy płyną, nie przeskakują. */
    private static void follow(Module m, double dt) {
        double[] fwd = Fx3D.fwd();
        double camYaw = Math.atan2(-fwd[0], fwd[2]);
        double cx = Fx3D.camX(), cy = Fx3D.camY(), cz = Fx3D.camZ();
        boolean far = sq(cx - anchorX) + sq(cy - anchorY) + sq(cz - anchorZ) > 40 * 40;
        if (floaters.isEmpty() || far) {
            followYaw = camYaw; anchorX = cx; anchorY = cy; anchorZ = cz; turning = false;
            if (far) for (FL fl : floaters) fl.age = 0; // po teleportacji pojawiają się od nowa, miękko
            return;
        }
        double diff = Math.atan2(Math.sin(camYaw - followYaw), Math.cos(camYaw - followYaw));
        if (Math.abs(diff) > Math.toRadians(22)) turning = true;
        else if (Math.abs(diff) < Math.toRadians(3)) turning = false;
        if (turning) {
            double max = Math.toRadians(220) * dt;
            followYaw += Math.max(-max, Math.min(max, diff * (1 - Math.exp(-dt * 3.0))));
        }
        // pozycja: swobodne podejście do napisów w granicach „smyczy”, potem płyną za graczem
        double dx = cx - anchorX, dz = cz - anchorZ, dist = Math.sqrt(dx * dx + dz * dz);
        double leash = m.n("distance").value * 0.3;
        if (dist > leash) {
            double pull = (dist - leash) / dist * (1 - Math.exp(-dt * 4.0));
            anchorX += dx * pull; anchorZ += dz * pull;
        }
        anchorY += (cy - anchorY) * (1 - Math.exp(-dt * 2.0));
    }

    private static double sq(double v) { return v * v; }

    // ───────── tryb ekranowy i karta ─────────
    private static String screenKey = "";
    private static final String[] screenRows = {"", "", ""};

    /** Karta „now playing” + (w trybie Ekran) bieżące linijki; rysowana w zeskalowanym przebiegu HUD. */
    public static void hud(GuiGraphics g, Minecraft mc, int W, int H) {
        Module m = Modules.LYRICS;
        Font f = mc.font;
        MediaWatcher.Info in = Music.info;

        if (m.m("mode").index == 1 && in != null && Music.lines != null && in.playing) {
            float scale = (float) (1.6 * m.n("size").value);
            int curWidth = (int) (W * 0.7f / scale), sideWidth = (int) (W * 0.7f);
            String key = Music.key + Music.index + ":" + W + ":" + scale;
            if (!key.equals(screenKey)) {
                screenKey = key;
                for (int d = -1; d <= 1; d++) {
                    int k = Music.index + d;
                    String s = k >= 0 && k < Music.lines.length ? Music.lines[k].text : "";
                    screenRows[d + 1] = Draw.ellipsize(f, s, d == 0 ? curWidth : sideWidth);
                }
            }
            float p = Math.min(1f, (System.currentTimeMillis() - Music.lineChanged) / 250f);
            float slide = (1f - p * p * (3f - 2f * p)) * 8f;
            int base = H - 78;
            int gap = Math.round(5 * scale) + 9;
            Draw.str(g, f, screenRows[0], W / 2 - f.width(screenRows[0]) / 2, Math.round(base - gap + slide), 0xFFFFFFFF, true);
            Draw.str(g, f, screenRows[2], W / 2 - f.width(screenRows[2]) / 2, Math.round(base + gap - 8 + slide), 0xFFFFFFFF, true);
            String cur = screenRows[1];
            g.pose().pushMatrix();
            g.pose().translate(W / 2f, base + slide);
            g.pose().scale(scale, scale);
            Draw.str(g, f, cur, -f.width(cur) / 2, -4, 0xFF000000 | Palette.rgb(m.m("color").index, Palette.phase()), true);
            g.pose().popMatrix();
        }

        boolean card = m.b("card").value, dbg = m.b("debug").value;
        if (!card && !dbg) return;
        String l1 = in != null ? in.title : "3D Lyrics", l2 = in != null ? in.artist : MediaWatcher.status();
        int w = HudLayout.width("lyrics", Math.min(220, Math.max(130, Math.max(f.width(l1), f.width(l2)) + 22)));
        int h = dbg ? 42 : 32;
        int x = W / 2 - w / 2, y = H - 150;
        HudLayout.bounds("lyrics", x, y, w, h);
        Draw.panel(g, x, y, w, h);
        Draw.str(g, f, Draw.ellipsize(f, l1, w - 20), x + 10, y + 5, Theme.TEXT, true);
        Draw.str(g, f, Draw.ellipsize(f, l2, w - 20), x + 10, y + 15, Theme.TEXT_DIM, false);
        if (in != null && in.end > 0) Draw.bar(g, x + 10, y + 26, w - 20, 2, (float) (Music.position / in.end), Theme.accent());
        if (dbg) {
            String st = in == null ? MediaWatcher.status() : LyricsProvider.state(in.key());
            Draw.str(g, f, Draw.ellipsize(f, st, w - 20), x + 10, y + 31, Theme.accentDim(), false);
        }
    }
}
