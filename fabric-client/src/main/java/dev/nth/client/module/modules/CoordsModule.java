package dev.nth.client.module.modules;
import dev.nth.client.module.Setting;
import dev.nth.client.ui.Render;
import net.minecraft.client.gui.DrawContext;

public class CoordsModule extends HudModule {
    private final Setting.Color color = add(new Setting.Color("Color", 0xFFFFFFFF));
    private final Setting.Bool facing = add(new Setting.Bool("Show facing", true));
    public CoordsModule() { super("coords", "Coordinates", "Position and facing, straight from the player.", 0.02f, 0.94f); }
    @Override public int hudW() { return 128; }
    @Override public int hudH() { return facing.get() ? 22 : 10; }
    @Override protected void renderLocal(DrawContext ctx) {
        if (mc.player == null) { Render.text(ctx, "-- inactive", 0, 1, 0x8CFFFFFF); return; }
        Render.text(ctx, String.format("%d, %d, %d", (int) mc.player.getX(), (int) mc.player.getY(), (int) mc.player.getZ()), 0, 1, color.get());
        if (facing.get()) Render.text(ctx, mc.player.getHorizontalFacing().getName(), 0, 13, 0xB3FFFFFF);
    }
}
