package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import pl.sepaok.luckvisuals.Palette;
import pl.sepaok.luckvisuals.module.Module;
import pl.sepaok.luckvisuals.module.Modules;

/** Kosmetyki 3D: czapki, skrzydła i orbitale rysowane jako okrągłe, świecące bryły. */
public final class Cosmetics {
    private Cosmetics() {}

    private static Meshes.Mesh[] hats;
    private static Meshes.Mesh angel, demon, orb;

    private static void init() {
        if (hats != null) return;
        hats = new Meshes.Mesh[]{Meshes.chinaHat(), Meshes.halo(), Meshes.crown(), Meshes.horns(), Meshes.wizardHat(), Meshes.dominus(0), Meshes.dominus(1), Meshes.dominus(2), Meshes.dominus(3), Meshes.dominus(4)};
        angel = Meshes.wingAngel(1.0);
        demon = Meshes.wingDemon();
        orb = Meshes.sphere(60);
    }

    private static int role(int role, int main, double shade) {
        int c;
        switch (role) {
            case 1: c = Fx3D.blend(main, 0xFFFFFF, 0.55); break;
            case 2: c = Fx3D.shade(main, 0.4); break;
            case 3: c = 0xFFD54A; break;
            case 4: c = 0xFF3A5C; break;
            default: c = main;
        }
        return Fx3D.shade(c, 0.55 + 0.6 * shade);
    }

    public static void render(GuiGraphics g, Minecraft mc, float partial) { renderShared(g, mc, partial); }

    public static void renderShared(GuiGraphics g, Minecraft mc, float partial) {
        Player p = mc.player;
        if (p == null || mc.level == null) return;
        Module hat = Modules.HAT, wings = Modules.WINGS, orbs = Modules.ORBITALS;
        if (!hat.on() && !wings.on() && !orbs.on()) return;
        if (mc.options.getCameraType().isFirstPerson()) return;
        init();
        Fx3D.begin(g, mc);
        if (!Fx3D.near(p.getX(), p.getY(), p.getZ())) return;

        double px = Mth.lerp(partial, p.xo, p.getX()), py = Mth.lerp(partial, p.yo, p.getY()), pz = Mth.lerp(partial, p.zo, p.getZ());
        double now = System.currentTimeMillis() / 1000.0;
        double phase = Palette.phase();
        boolean sneak = p.isShiftKeyDown();

        if (hat.on()) drawHat(hat, p, px, py, pz, partial, now, phase, sneak);
        if (wings.on()) drawWings(wings, p, px, py, pz, partial, now, phase, sneak);
        if (orbs.on()) drawOrbitals(orbs, p, px, py, pz, now, phase);
        Fx3D.flush(g);
    }

    private static void drawHat(Module m, Player p, double px, double py, double pz, float partial, double now, double phase, boolean sneak) {
        Meshes.Mesh mesh = hats[m.m("style").index % hats.length];
        double sc = m.n("scale").value, glow = m.n("glow").value;
        double headYaw = Math.toRadians(Mth.rotLerp(partial, p.yHeadRotO, p.yHeadRot));
        double spin = m.b("spin").value ? now * m.n("spin_speed").value : 0;
        double bob = m.n("bob").value * Math.sin(now * 2.2);
        boolean followHead = m.b("follow_head").value;
        double yaw = followHead ? headYaw : Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot));
        double top = py + p.getBbHeight() * (sneak ? 0.96 : 1.0) + m.n("height").value + bob;
        int main = Palette.rgb(m.m("color").index, phase);
        double cs = Math.cos(yaw + spin), sn = Math.sin(yaw + spin);
        int st = Fx3D.stride();
        double size = 0.05 * sc * 0.9 * (1 + 0.25 * (st - 1));
        for (int i = 0; i < mesh.n; i += st) {
            double lx = mesh.x[i] * sc, ly = mesh.y[i] * sc, lz = mesh.z[i] * sc;
            // obrót wokół osi Y (kierunek patrzenia)
            double wx = lx * cs - lz * sn, wz = lx * sn + lz * cs;
            Fx3D.dot(px + wx, top + ly, pz + wz, size, role(mesh.role[i], main, mesh.shade[i]), glow);
        }
    }

    private static void drawWings(Module m, Player p, double px, double py, double pz, float partial, double now, double phase, boolean sneak) {
        int style = m.m("style").index;
        double sc = m.n("scale").value, glow = m.n("glow").value, span = m.n("span").value;
        double bodyYaw = Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot));
        boolean air = !p.onGround() && !p.isInWater();
        double flapSpeed = m.n("flap").value * (air ? 2.4 : 1.0);
        double flap = Math.sin(now * flapSpeed * 3.0) * (air ? 0.55 : 0.22);
        double fold = m.b("fold_sneak").value && sneak ? 0.6 : 0.0;
        int main = Palette.rgb(m.m("color").index, phase);
        double ox = 0, oy = py + p.getBbHeight() * 0.78 - (sneak ? 0.2 : 0), oz = 0;
        // lokalny układ: right=(-cos,0,-sin), forward=(-sin,0,cos); skrzydła za plecami (-forward)
        double fwx = -Math.sin(bodyYaw), fwz = Math.cos(bodyYaw);
        double rtx = -Math.cos(bodyYaw), rtz = -Math.sin(bodyYaw);
        double bx = px - fwx * 0.18, bz = pz - fwz * 0.18;
        int stp = Fx3D.stride();
        double size = 0.05 * sc * (1 + 0.25 * (stp - 1));

        for (int side = -1; side <= 1; side += 2) {
            if (style == 0 || style == 1) {
                Meshes.Mesh w = style == 0 ? angel : demon;
                double ang = (flap - fold) * side;
                double ca = Math.cos(ang), sa = Math.sin(ang);
                double tilt = 0.35 + fold * 0.8; // skrzydła lekko odchylone do tyłu
                double ct = Math.cos(tilt), st = Math.sin(tilt);
                for (int i = 0; i < w.n; i += stp) {
                    double lx = w.x[i] * sc * span, ly = w.y[i] * sc, lz = w.z[i] * sc;
                    if (w.part[i] == 1 || true) {
                        double rx = lx * ca - ly * sa, ry = lx * sa + ly * ca;
                        lx = rx; ly = ry;
                    }
                    // odchylenie do tyłu (obrót wokół osi X lokalnej)
                    double ly2 = ly * ct, lz2 = lz - ly * st * 0.0 - Math.abs(lx) * st * 0.35;
                    double wx = bx + rtx * lx * side + fwx * lz2;
                    double wz = bz + rtz * lx * side + fwz * lz2;
                    Fx3D.dot(wx, oy + ly2, wz, size, role(w.role[i], main, w.shade[i]), glow);
                }
            } else {
                // Energy: łuki z kropek wychodzące z pleców
                int blades = 5;
                for (int b = 0; b < blades; b++) {
                    double base = 0.25 + b * 0.28 + flap * 0.4;
                    double len = (0.7 + 0.25 * Math.sin(b * 1.7)) * sc * span;
                    for (double t = 0; t <= 1.0; t += 0.045) {
                        double lx = Math.cos(base) * len * t * 1.2 + 0.1;
                        double ly = Math.sin(base) * len * t * 1.1 - 0.2 * t * t;
                        double lz = -Math.abs(lx) * 0.25;
                        double wx = bx + rtx * lx * side + fwx * lz;
                        double wz = bz + rtz * lx * side + fwz * lz;
                        int c = Fx3D.blend(main, 0xFFFFFF, t * 0.6);
                        Fx3D.dot(wx, oy + ly, wz, size * (1.4 - t * 0.7), Fx3D.shade(c, 0.8 + 0.3 * t), glow + 0.6);
                    }
                }
            }
        }
    }

    private static void drawOrbitals(Module m, Player p, double px, double py, double pz, double now, double phase) {
        int cnt = m.n("count").i();
        double r = m.n("radius").value, speed = m.n("speed").value, size = m.n("size").value * 0.06, glow = m.n("glow").value;
        double h = py + p.getBbHeight() * m.n("height").value;
        boolean trail = m.b("trail").value;
        int ci = m.m("color").index;
        for (int i = 0; i < cnt; i++) {
            for (int tr = 0; tr < (trail ? 9 : 1); tr++) {
                double a = now * speed * 2.0 + i * Math.PI * 2 / cnt - tr * 0.09;
                double yy = h + Math.sin(a * 1.5 + i) * 0.25;
                int c = Palette.rgb(ci, phase + i * 0.1 + tr * 0.01);
                double s = size * (1.0 - tr * 0.09);
                Fx3D.dot(px + Math.cos(a) * r, yy, pz + Math.sin(a) * r, s, Fx3D.shade(c, 1.0 - tr * 0.08), tr == 0 ? glow + 0.5 : 0.0);
            }
        }
    }
}
