package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Własne tekstury efektów (assets/luckvisuals/textures/fx), barwione dowolnym kolorem. */
public final class Sprites {
    private Sprites() {}

    public static final int DOT = 0, ORB = 1, STAR = 2, RING = 3, DIAMOND = 4, CLOVER = 5, SHARD = 6, FLAKE = 7, PUFF = 8;
    private static final String[] NAMES = {"dot", "orb", "star", "ring", "diamond", "clover", "shard", "flake", "puff"};
    private static final Identifier[] IDS = new Identifier[NAMES.length];
    static {
        for (int i = 0; i < NAMES.length; i++)
            IDS[i] = Identifier.fromNamespaceAndPath("luckvisuals", "textures/fx/" + NAMES[i] + ".png");
    }

    /** Rysuje sprite o średnicy size (piksele GUI) ze środkiem w (x, y), obrócony o rot radianów. */
    public static void draw(GuiGraphics g, int sprite, float x, float y, float size, float rot, int argb) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        if (rot != 0f) g.pose().rotate(rot);
        g.pose().scale(size / 32f, size / 32f);
        g.blit(RenderPipelines.GUI_TEXTURED, IDS[sprite], -16, -16, 0f, 0f, 32, 32, 32, 32, argb);
        g.pose().popMatrix();
    }
}
