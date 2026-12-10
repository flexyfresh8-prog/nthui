package dev.nth.client.module.modules;
import dev.nth.client.module.Module;
import dev.nth.client.module.Setting;

/** Renders the observable look direction of opponents from client-side orientation data.
 *  No hidden server-side information is claimed or used. */
public class LookDirModule extends Module {
    public final Setting.Num length = add(new Setting.Num("Length", 5, 1, 16, 0.5));
    public final Setting.Num width = add(new Setting.Num("Width", 2, 1, 5, 0.5));
    public final Setting.Color color = add(new Setting.Color("Color", 0xFF4D9FFF));
    public final Setting.Num opacity = add(new Setting.Num("Opacity", 0.8, 0, 1, 0.05));
    public final Setting.Bool arrowhead = add(new Setting.Bool("Arrowhead", true));
    public final Setting.Bool cone = add(new Setting.Bool("View cone", false));
    public final Setting.Num coneAngle = add(new Setting.Num("Cone angle", 30, 10, 90, 5));
    public final Setting.Bool playerOnly = add(new Setting.Bool("Players only", true));
    public final Setting.Bool showYawPitch = add(new Setting.Bool("Yaw/pitch readout", false));
    public final Setting.Bool serverCompliance = add(new Setting.Bool("Server compliance (SP only)", false));
    public LookDirModule() { super("lookdir", "Look Direction", "Show where opponents are looking (observable data).", Category.PVP, -1); }
}
