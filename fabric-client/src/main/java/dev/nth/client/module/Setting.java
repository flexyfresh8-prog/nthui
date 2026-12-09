package dev.nth.client.module;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public abstract class Setting<T> {
    public final String name;
    protected T value;
    public final T def;
    private final List<Consumer<T>> listeners = new ArrayList<>();
    protected Setting(String name, T def) { this.name = name; this.def = def; this.value = def; }
    public T get() { return value; }
    public void set(T v) { this.value = v; for (Consumer<T> c : listeners) c.accept(v); }
    public Setting<T> onChange(Consumer<T> c) { listeners.add(c); return this; }
    public abstract String kind();
    public static class Bool extends Setting<Boolean> {
        public Bool(String name, boolean def) { super(name, def); }
        public String kind() { return "bool"; }
    }
    public static class Num extends Setting<Double> {
        public final double min, max, step;
        public Num(String name, double def, double min, double max, double step) { super(name, def); this.min = min; this.max = max; this.step = step; }
        public void setClamped(double v) { v = Math.max(min, Math.min(max, v)); if (step > 0) v = Math.round(v / step) * step; set(v); }
        public double t() { return (get() - min) / (max - min); }
        public String kind() { return "num"; }
    }
    public static class Mode extends Setting<String> {
        public final List<String> options;
        public Mode(String name, String def, List<String> options) { super(name, def); this.options = options; }
        public String kind() { return "mode"; }
    }
    public static class Color extends Setting<Integer> {
        public Color(String name, int argb) { super(name, argb); }
        public String kind() { return "color"; }
    }
}
