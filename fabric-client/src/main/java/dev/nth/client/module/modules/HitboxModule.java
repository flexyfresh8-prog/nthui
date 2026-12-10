package dev.nth.client.module.modules;
import dev.nth.client.module.Module;
import dev.nth.client.module.Setting;
import java.util.List;

/** Renders REAL entity bounding boxes, depth-tested (never through walls). Read-only. */
public class HitboxModule extends Module {
    public final Setting.Num thickness = add(new Setting.Num("Outline thickness", 2, 1, 5, 0.5));
    public final Setting.Color outlineColor = add(new Setting.Color("Outline color", 0xFFE53853));
    public final Setting.Color fillColor = add(new Setting.Color("Fill color", 0xFFE53853));
    public final Setting.Num fillOpacity = add(new Setting.Num("Fill opacity", 0.15, 0, 1, 0.05));
    public final Setting.Mode filter = add(new Setting.Mode("Entity filter", "All", List.of("All", "Players", "Hostile", "Passive")));
    public final Setting.Bool playerOnly = add(new Setting.Bool("Players only", false));
    public final Setting.Num maxDistance = add(new Setting.Num("Max distance", 64, 8, 128, 4));
    public final Setting.Bool showEye = add(new Setting.Bool("Show eye position", true));
    public final Setting.Bool showDimensions = add(new Setting.Bool("Show dimensions", false));
    public final Setting.Bool showDistance = add(new Setting.Bool("Distance labels", false));
    public final Setting.Bool serverCompliance = add(new Setting.Bool("Server compliance (SP only)", false));
    public HitboxModule() { super("hitbox", "Hitboxes", "Render real entity bounding boxes, depth-tested.", Category.PVP, -1); }
}
