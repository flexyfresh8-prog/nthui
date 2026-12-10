package dev.nth.client.module.modules;
import dev.nth.client.module.Module;
import dev.nth.client.module.Setting;

/** Custom cape (local-only cosmetic). Import/manage via the Cosmetics tab; the active cape is
 *  applied to the local player client-side. Other players need NTH + consent to see shared capes. */
public class CapeModule extends Module {
    public final Setting.Num intensity = add(new Setting.Num("Cloth intensity", 1.0, 0, 2, 0.1));
    public CapeModule() { super("cape", "Custom Cape", "Render your imported cape on your player (local only).", Category.COSMETICS, -1); }
}
