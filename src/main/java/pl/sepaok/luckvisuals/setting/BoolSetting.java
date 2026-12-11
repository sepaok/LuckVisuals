package pl.sepaok.luckvisuals.setting;

public class BoolSetting extends Setting {
    public boolean value;
    public BoolSetting(String id, String name, boolean def) { super(id, name); this.value = def; }
}
