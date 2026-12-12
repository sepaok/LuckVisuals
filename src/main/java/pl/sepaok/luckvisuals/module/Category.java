package pl.sepaok.luckvisuals.module;

public enum Category {
    COMBAT("Combat"), HUD("HUD"), WORLD("World"), COSMETICS("Cosmetics"), SOUND("Sound"), CLIENT("Client");
    public final String label;
    Category(String label) { this.label = label; }
}
