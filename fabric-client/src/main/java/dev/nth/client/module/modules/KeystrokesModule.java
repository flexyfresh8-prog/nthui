package dev.nth.client.module.modules;
import dev.nth.client.NthClient;
import dev.nth.client.module.Setting;
import dev.nth.client.ui.Render;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;
import java.util.List;

public class KeystrokesModule extends HudModule {
    private final Setting.Color color = add(new Setting.Color("Color", 0xFFFFFFFF));
    private final Setting.Bool showMouse = add(new Setting.Bool("Show mouse", true));
    private final Setting.Mode style = add(new Setting.Mode("Style", "Classic", List.of("Classic", "Compact")));
    public KeystrokesModule() { super("keystrokes", "Keystrokes", "Live WASD, jump and click states.", 0.02f, 0.55f); }
    private boolean compact() { return style.get().equals("Compact"); }
    @Override public int hudW() { return compact() ? 52 : 62; }
    @Override public int hudH() { return (compact() ? 50 : 58) + (showMouse.get() ? 16 : 0); }
    private void key(DrawContext ctx, String label, int x, int y, int w, int h, boolean down) {
        int c = color.get();
        Render.roundRect(ctx, x, y, w, h, 5, down ? (0xCC000000 | (c & 0xFFFFFF)) : 0x66000000);
        Render.roundRect(ctx, x, y, w, h, 5, down ? 0x66FFFFFF : 0x24FFFFFF);
        Render.textC(ctx, label, x + w / 2, y + (h - 8) / 2, down ? 0xFF101010 : (0xFF000000 | (c & 0xFFFFFF)));
    }
    @Override protected void renderLocal(DrawContext ctx) {
        var o = mc.options;
        int u = compact() ? 16 : 20, g = compact() ? 18 : 21;
        key(ctx, "W", g, 0, u, u, o.forwardKey.isPressed());
        key(ctx, "A", 0, g + 1, u, u, o.leftKey.isPressed());
        key(ctx, "S", g, g + 1, u, u, o.backKey.isPressed());
        key(ctx, "D", g * 2, g + 1, u, u, o.rightKey.isPressed());
        key(ctx, "---", 0, g * 2 + 2, hudW(), compact() ? 10 : 12, o.jumpKey.isPressed());
        if (showMouse.get()) {
            long win = mc.getWindow().getHandle();
            boolean l = GLFW.glfwGetMouseButton(win, 0) == GLFW.GLFW_PRESS;
            boolean r = GLFW.glfwGetMouseButton(win, 1) == GLFW.GLFW_PRESS;
            int y = hudH() - 14, hw = (hudW() - 2) / 2;
            key(ctx, "L " + NthClient.get().telemetry().cps(0), 0, y, hw, 14, l);
            key(ctx, "R " + NthClient.get().telemetry().cps(1), hw + 2, y, hw, 14, r);
        }
    }
}
