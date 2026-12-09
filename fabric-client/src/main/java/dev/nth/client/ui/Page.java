package dev.nth.client.ui;
import net.minecraft.client.gui.DrawContext;

public abstract class Page {
    public abstract void render(DrawContext ctx, double mx, double my);
    public boolean mouseClicked(double mx, double my, int btn) { return false; }
    public boolean mouseReleased(double mx, double my, int btn) { return false; }
    public boolean mouseDragged(double mx, double my, int btn) { return false; }
    public boolean mouseScrolled(double mx, double my, double dy) { return false; }
    public boolean keyPressed(int key) { return false; }
    public boolean charTyped(char c) { return false; }
    public void onLeave() {}
}
