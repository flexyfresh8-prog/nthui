package dev.nth.client.mixin;
import dev.nth.client.NthClient;
import dev.nth.client.module.modules.ZoomModule;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public class ZoomMixin {
    @Inject(method = "getFovMultiplier", at = @At("RETURN"), cancellable = true)
    private void nth$zoom(CallbackInfoReturnable<Float> cir) {
        if (NthClient.get() == null) return;
        if (NthClient.get().modules().get("zoom") instanceof ZoomModule z && z.isEnabled())
            cir.setReturnValue(cir.getReturnValueF() * z.factor());
    }
}
