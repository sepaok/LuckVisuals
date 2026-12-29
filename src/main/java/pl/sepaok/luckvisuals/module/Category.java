package pl.sepaok.luckvisuals.module;

public enum Category {
    COMBAT("Entities"), HUD("HUD"), CAMERA("Camera"), WORLD("World"), AMBIENCE("Ambience"), COSMETICS("Cosmetics"), KNIVES("Noże"), SOUND("Sound"), CLIENT("Client");
    public final String label;
    Category(String label) { this.label = label; }
}
