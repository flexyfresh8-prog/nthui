package dev.nth.client.module.modules;
import dev.nth.client.module.Module;
import dev.nth.client.module.Setting;
import java.util.List;

/** Visualizes the REAL interaction range (PlayerEntity.getEntityInteractionRange). Visual only:
 *  never extends reach, alters packets or automates attacks. */
public class HitRangeModule extends Module {
    public final Setting.Mode shape = add(new Setting.Mode("Shape", "Ring", List.of("Ring", "Sphere")));
    public final Setting.Color inRange = add(new Setting.Color("In-range color", 0xFF7BE06B));
    public final Setting.Color outRange = add(new Setting.Color("Out-of-range color", 0xFFE53853));
    public final Setting.Num opacity = add(new Setting.Num("Opacity", 0.5, 0, 1, 0.05));
    public final Setting.Num thickness = add(new Setting.Num("Line thickness", 2, 1, 5, 0.5));
    public final Setting.Bool crosshair = add(new Setting.Bool("Crosshair indicator", true));
    public final Setting.Bool showDistance = add(new Setting.Bool("Show distance", true));
    public final Setting.Bool nearestPoint = add(new Setting.Bool("Nearest hitbox point", true));
    public final Setting.Bool serverCompliance = add(new Setting.Bool("Server compliance (SP only)", false));
    public HitRangeModule() { super("hitrange", "Hit Range", "Visualize your real attack reach. Visual only.", Category.PVP, -1); }
}
