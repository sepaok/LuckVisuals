package pl.sepaok.luckvisuals.module;

import pl.sepaok.luckvisuals.setting.*;
import java.util.ArrayList;
import java.util.List;

public class Module {
    public final String id, name, description;
    public final Category category;
    public final List<Setting> settings = new ArrayList<>();
    public boolean expanded;
    public boolean favorite;
    private boolean enabled;
    public boolean noToggle;

    public Module(String id, String name, Category category, String description, boolean def) {
        this.id = id; this.name = name; this.category = category; this.description = description; this.enabled = def;
    }

    public Module bool(String id, String name, boolean def) { settings.add(new BoolSetting(id, name, def)); return this; }
    public Module num(String id, String name, double def, double min, double max, double step) {
        settings.add(new NumSetting(id, name, def, min, max, step)); return this;
    }
    public Module mode(String id, String name, int def, String... opts) { settings.add(new ModeSetting(id, name, def, opts)); return this; }

    public Module rgb(String id, String name, int def) { settings.add(new ColorSetting(id, name, def)); return this; }
    public ColorSetting c(String id) { return (ColorSetting) find(id); }

    public boolean on() { return noToggle || enabled; }
    public Module always() { noToggle = true; return this; }
    public Module color(String id, String name, int def) { return mode(id, name, def, pl.sepaok.luckvisuals.Palette.NAMES); }
    public void setEnabled(boolean v) { enabled = v; }
    public void toggle() { enabled = !enabled; }

    public BoolSetting b(String id) { return (BoolSetting) find(id); }
    public NumSetting n(String id) { return (NumSetting) find(id); }
    public ModeSetting m(String id) { return (ModeSetting) find(id); }
    private final java.util.HashMap<String, Setting> byId = new java.util.HashMap<>();

    private Setting find(String id) {
        Setting c = byId.get(id);
        if (c != null) return c;
        for (Setting s : settings) if (s.id.equals(id)) { byId.put(id, s); return s; }
        throw new IllegalArgumentException(id);
    }
}
