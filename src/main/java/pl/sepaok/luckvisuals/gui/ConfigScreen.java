package pl.sepaok.luckvisuals.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pl.sepaok.luckvisuals.Config;
import pl.sepaok.luckvisuals.Theme;

import java.util.List;

/** Zapisywanie i wczytywanie własnych configów. */
public class ConfigScreen extends Screen {
    private static final int PER_PAGE = 6;
    private EditBox name;
    private String typed = "", status = "";
    private int page;

    public ConfigScreen() { super(Component.literal("Configi")); }

    @Override public boolean isPauseScreen() { return false; }

    private void button(String label, int x, int y, int w, Runnable run) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> run.run()).bounds(x, y, w, 18).build());
    }

    @Override
    protected void init() {
        int x = width / 2 - 150, y = height / 2 - 100;
        name = new EditBox(font, x, y + 22, 210, 18, Component.literal("nazwa"));
        name.setMaxLength(32);
        name.setHint(Component.literal("Nazwa configa…"));
        name.setValue(typed);
        name.setResponder(s -> typed = s);
        addRenderableWidget(name);
        button("Zapisz", x + 216, y + 22, 84, () -> {
            status = Config.saveAs(typed) ? "Zapisano: " + Config.clean(typed) : "Wpisz poprawną nazwę";
            rebuildWidgets();
        });
        List<String> all = Config.list();
        int pages = Math.max(1, (all.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < all.size(); i++) {
            String n = all.get(page * PER_PAGE + i);
            int yy = y + 48 + i * 21;
            button(n, x, yy, 150, () -> { typed = n; name.setValue(n); });
            button("Wczytaj", x + 154, yy, 56, () -> status = Config.loadFrom(n) ? "Wczytano: " + n : "Nie udało się wczytać");
            button("Nadpisz", x + 214, yy, 56, () -> status = Config.saveAs(n) ? "Nadpisano: " + n : "Nie udało się zapisać");
            button("X", x + 274, yy, 26, () -> { Config.delete(n); status = "Usunięto: " + n; rebuildWidgets(); });
        }
        int by = y + 48 + PER_PAGE * 21 + 4;
        if (pages > 1) {
            button("<", x, by, 26, () -> { page = Math.max(0, page - 1); rebuildWidgets(); });
            button(">", x + 30, by, 26, () -> { page++; rebuildWidgets(); });
        }
        button("Wróć", x + 216, by, 84, () -> minecraft.setScreen(new DeckScreen()));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = width / 2 - 150, y = height / 2 - 100;
        g.drawString(font, "Luck Visuals – configi", x, y + 6, Theme.accent(), true);
        g.drawString(font, status, x, y + 48 + PER_PAGE * 21 + 28, 0xFFFFFFFF, true);
    }
}
