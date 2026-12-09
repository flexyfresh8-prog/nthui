package dev.nth.client.module.modules;
import dev.nth.client.NthClient;
import dev.nth.client.module.Setting;
import dev.nth.client.ui.Render;
import net.minecraft.client.gui.DrawContext;
import java.util.List;

public class CpsModule extends HudModule {
    private final Setting.Color color = add(new Setting.Color("Color", 0xFFFFFFFF));
    private final Setting.Mode display = add(new Setting.Mode("Display", "Both", List.of("Both", "Left", "Right")));
    public CpsModule() { super("cps", "CPS", "Real clicks per second, measured from input.", 0.02f, 0.48f); }
    @Override public int hudW() { return display.get().equals("Both") ? 84 : 56; }
    @Override public int hudH() { return 10; }
    @Override protected void renderLocal(DrawContext ctx) {
        int l = NthClient.get().telemetry().cps(0), r = NthClient.get().telemetry().cps(1);
        String s = switch (display.get()) { case "Left" -> l + " CPS"; case "Right" -> r + " CPS"; default -> l + " | " + r + " CPS"; };
        Render.text(ctx, s, 0, 1, color.get());
    }
}
