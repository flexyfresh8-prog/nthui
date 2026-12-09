package dev.nth.client.module.modules;
import dev.nth.client.module.Module;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

public class ToggleSneakModule extends Module {
    private boolean sneaking = false;
    public ToggleSneakModule() { super("togglesneak", "Toggle Sneak", "Press once to sneak, again to stand.", Category.MOVEMENT, GLFW.GLFW_KEY_V); }
    @Override public boolean handlesOwnKey() { return true; }
    @Override public void tick(MinecraftClient client) {
        boolean pressed = false;
        while (keyBinding.wasPressed()) pressed = true;
        if (pressed && client.currentScreen == null) sneaking = !sneaking;
        KeyBinding.setKeyPressed(KeyBindingHelper.getBoundKeyOf(client.options.sneakKey), sneaking);
    }
    @Override protected void onDisable() {
        sneaking = false;
        KeyBinding.setKeyPressed(KeyBindingHelper.getBoundKeyOf(mc.options.sneakKey), false);
    }
}
