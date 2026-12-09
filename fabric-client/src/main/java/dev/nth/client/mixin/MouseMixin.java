package dev.nth.client.mixin;
import dev.nth.client.NthClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void nth$countClicks(long window, int button, int action, int mods, CallbackInfo ci) {
        if (action == GLFW.GLFW_PRESS && (button == 0 || button == 1)) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.currentScreen == null && NthClient.get() != null) NthClient.get().telemetry().click(button);
        }
    }
}
