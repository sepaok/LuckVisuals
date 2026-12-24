package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Własne tekstury efektów (assets/luckvisuals/textures/fx), barwione dowolnym kolorem. */
public final class Sprites {
    private Sprites() {}

    public static final int DOT = 0, ORB = 1, STAR = 2, RING = 3, DIAMOND = 4, CLOVER = 5, SHARD = 6, FLAKE = 7, PUFF = 8, HEART = 9, STREAK = 10;
    private static final String[] NAMES = {"dot", "orb", "star", "ring", "diamond", "clover", "shard", "flake", "puff", "heart", "streak"};
    private static final Identifier[] IDS = new Identifier[NAMES.length];
    static {
        for (int i = 0; i < NAMES.length; i++)
            IDS[i] = Identifier.fromNamespaceAndPath("luckvisuals", "textures/fx/" + NAMES[i] + ".png");
    }

    /** Rysuje sprite o średnicy size (piksele GUI) ze środkiem w (x, y), obrócony o rot radianów. */
    public static void draw(GuiGraphics g, int sprite, float x, float y, float size, float rot, int argb) {
        draw(g, sprite, x, y, size, size, rot, argb);
    }

    public static void draw(GuiGraphics g, int sprite, float x, float y, float w, float h, float rot, int argb) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        if (rot != 0f) g.pose().rotate(rot);
        g.pose().scale(w / 64f, h / 64f);
        g.blit(RenderPipelines.GUI_TEXTURED, IDS[sprite], -32, -32, 0f, 0f, 64, 64, 64, 64, argb);
        g.pose().popMatrix();
    }
}
