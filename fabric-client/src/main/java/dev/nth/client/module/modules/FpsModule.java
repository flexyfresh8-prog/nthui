package dev.nth.client.module.modules;
import dev.nth.client.module.Setting;
import dev.nth.client.ui.Render;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class FpsModule extends HudModule {
    private final Setting.Color color = add(new Setting.Color("Color", 0xFFFFFFFF));
    public FpsModule() { super("fps", "FPS", "The client's real frame counter.", 0.02f, 0.02f); }
    @Override public int hudW() { return 64; }
    @Override public int hudH() { return 10; }
    @Override protected void renderLocal(DrawContext ctx) { Render.text(ctx, MinecraftClient.getCurrentFps() + " fps", 0, 1, color.get()); }
}
