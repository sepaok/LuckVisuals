package pl.sepaok.luckvisuals.setting;

public class NumSetting extends Setting {
    public double value;
    public final double min, max, step;
    public NumSetting(String id, String name, double def, double min, double max, double step) {
        super(id, name); this.value = def; this.min = min; this.max = max; this.step = step;
    }
    public void set(double v) {
        v = Math.max(min, Math.min(max, v));
        if (step > 0) v = Math.round((v - min) / step) * step + min;
        value = Math.max(min, Math.min(max, v));
    }
    public float f() { return (float) value; }
    public int i() { return (int) Math.round(value); }
    public String display() {
        return step >= 1 ? String.valueOf(i()) : String.format("%.2f", value);
    }
}
