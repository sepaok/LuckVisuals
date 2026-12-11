package pl.sepaok.luckvisuals.setting;

public abstract class Setting {
    public final String id;
    public final String name;
    protected Setting(String id, String name) { this.id = id; this.name = name; }
}
