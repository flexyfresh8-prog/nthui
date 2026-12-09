package dev.nth.client.module.modules;
import dev.nth.client.module.Module;
import dev.nth.client.module.Setting;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public class ZoomModule extends Module {
    private final Setting.Num strength = add(new Setting.Num("Zoom strength", 0.25, 0.05, 0.6, 0.05));
    private final Setting.Bool smooth = add(new Setting.Bool("Smooth zoom", true));
    private boolean held = false;
    private float current = 1f;
    private long lastNs = System.nanoTime();
    public ZoomModule() { super("zoom", "Zoom", "Hold the zoom key to magnify your view.", Category.RENDER, GLFW.GLFW_KEY_C); }
    @Override public boolean handlesOwnKey() { return true; }
    @Override public void tick(MinecraftClient client) { held = keyBinding.isPressed() && client.currentScreen == null; }
    public float factor() {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNs) / 1e9f);
        lastNs = now;
        float target = held ? strength.get().floatValue() : 1f;
        if (smooth.get()) current += (target - current) * (1f - (float) Math.exp(-dt / 0.06f));
        else current = target;
        return current;
    }
}
