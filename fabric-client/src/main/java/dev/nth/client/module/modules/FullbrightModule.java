package dev.nth.client.module.modules;
import dev.nth.client.module.Module;
import dev.nth.client.module.Setting;

public class FullbrightModule extends Module {
    private double prevGamma = 0.5;
    private final Setting.Num brightness = add(new Setting.Num("Brightness", 10, 1, 15, 0.5));
    public FullbrightModule() {
        super("fullbright", "Fullbright", "Raises world brightness without a resource pack.", Category.RENDER, -1);
        brightness.onChange(v -> { if (isEnabled()) mc.options.getGamma().setValue(v); });
    }
    @Override protected void onEnable() { prevGamma = (Double) mc.options.getGamma().getValue(); mc.options.getGamma().setValue(brightness.get()); }
    @Override protected void onDisable() { mc.options.getGamma().setValue(prevGamma); }
}
