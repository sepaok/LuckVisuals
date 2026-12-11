package pl.sepaok.luckvisuals.setting;

public class ModeSetting extends Setting {
    public final String[] options;
    public int index;
    public ModeSetting(String id, String name, int def, String... options) {
        super(id, name); this.options = options; this.index = def;
    }
    public String current() { return options[index]; }
    public void cycle() { index = (index + 1) % options.length; }
}
