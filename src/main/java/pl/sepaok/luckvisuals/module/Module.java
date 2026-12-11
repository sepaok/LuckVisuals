package pl.sepaok.luckvisuals.module;

public class Module {
    public final String name;
    public final String description;
    private boolean enabled;

    public Module(String name, String description, boolean enabledByDefault) {
        this.name = name;
        this.description = description;
        this.enabled = enabledByDefault;
    }

    public boolean isEnabled() { return enabled; }
    public void toggle() { enabled = !enabled; }
    public void setEnabled(boolean v) { enabled = v; }
}
