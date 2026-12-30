package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import pl.sepaok.luckvisuals.module.Modules;

/** Jedna wspólna kolejka rysowania 3D: wszystkie efekty sortowane razem, jedno flush na klatkę. */
public final class World3D {
    private World3D() {}

    public static void render(GuiGraphics g, Minecraft mc, float partial) {
        if (mc.player == null || mc.level == null) return;
        Fx3D.beginShared(g, mc);
        try {
            Cosmetics.renderShared(g, mc, partial);
            Cape3D.render(mc, partial);
            if (Modules.PLAYER_AURA.on() && !mc.options.getCameraType().isFirstPerson())
                TargetAura.aura(mc, mc.player, Modules.PLAYER_AURA, 1.0, partial);
            Companion.render(mc, partial);
            Boxes.render(mc, partial);
            TargetAura.render(g, mc, partial);
            Wave.render();
            Seal.render(g, mc);
            Spirit.render(g, mc);
            Slash.render(mc);
            SwordTrail.render(mc);
            PearlTrail.render(mc, partial);
            TotemGhost.render();
            Particles.render(mc);
            pl.sepaok.luckvisuals.Effects.renderWorld(mc, partial);
            Aurora.render(mc); // na końcu: najniższy priorytet w limicie kropek
        } finally {
            Fx3D.endShared(g);
        }
        pl.sepaok.luckvisuals.world.Waypoints.render(g, mc);
    }
}
