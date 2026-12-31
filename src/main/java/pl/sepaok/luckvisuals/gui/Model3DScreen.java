package pl.sepaok.luckvisuals.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pl.sepaok.luckvisuals.Theme;
import pl.sepaok.luckvisuals.fx.PlayerModel3D;

/** Local full-body model selector. Does not touch GhostPlayer. */
public final class Model3DScreen extends Screen {
    public Model3DScreen() { super(Component.literal("Modele 3D")); }
    @Override public boolean isPauseScreen() { return false; }

    @Override protected void init() {
        int cx = width / 2, top = height / 2 - 62;
        addRenderableWidget(Button.builder(Component.literal("Domyślny skin"), b -> PlayerModel3D.set(0))
                .bounds(cx - 100, top, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Sweetie Fox — model 3D"), b -> PlayerModel3D.set(1))
                .bounds(cx - 100, top + 26, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("SpongeBob — model 3D"), b -> PlayerModel3D.set(2))
                .bounds(cx - 100, top + 52, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Wróć"), b -> minecraft.setScreen(new DeckScreen()))
                .bounds(cx - 100, top + 88, 200, 20).build());
    }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        super.render(g, mx, my, pt);
        g.drawCenteredString(font, "MODELE 3D — wygląd Twojej postaci", width / 2, height / 2 - 91, Theme.accent());
        g.drawCenteredString(font, "Ghost pozostaje bez zmian.", width / 2, height / 2 + 83, 0xFFB8C0CC);
    }
}
