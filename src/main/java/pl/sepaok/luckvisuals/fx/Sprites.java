package pl.sepaok.luckvisuals.fx;

import net.minecraft.client.gui.GuiGraphics;
import pl.sepaok.luckvisuals.gfx.Quads;

/** Własne tekstury efektów (komórki atlasu), barwione dowolnym kolorem. */
public final class Sprites {
    private Sprites() {}

    public static final int DOT = 0, ORB = 1, STAR = 2, RING = 3, DIAMOND = 4, CLOVER = 5, SHARD = 6, FLAKE = 7, PUFF = 8, HEART = 9, STREAK = 10;

    private static Quads batch;

    /** Między begin() a end() wszystkie draw() trafiają do jednej partii. */
    public static void begin() { batch = new Quads(); }

    public static void end(GuiGraphics g) {
        if (batch != null) batch.submit(g);
        batch = null;
    }

    /** Rysuje sprite o średnicy size (piksele GUI) ze środkiem w (x, y), obrócony o rot radianów. */
    public static void draw(GuiGraphics g, int sprite, float x, float y, float size, float rot, int argb) {
        if (batch != null) { batch.sprite(sprite, x, y, size, size, rot, argb); return; }
        Quads q = new Quads();
        q.sprite(sprite, x, y, size, size, rot, argb);
        q.submit(g);
    }
}
