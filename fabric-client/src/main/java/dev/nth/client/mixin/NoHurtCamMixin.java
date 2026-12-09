package dev.nth.client.mixin;
import dev.nth.client.NthClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class NoHurtCamMixin {
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void nth$noHurtCam(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (NthClient.get() != null && NthClient.get().modules().get("nohurtcam") != null
                && NthClient.get().modules().get("nohurtcam").isEnabled()) ci.cancel();
    }
}
