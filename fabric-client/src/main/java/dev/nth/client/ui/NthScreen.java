package dev.nth.client.ui;
import dev.nth.client.NthClient;
import dev.nth.client.ui.owo.NthOwoUI;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

/** NTH shell (centered 800x600, auto-scale, dim/blur, open/close anim, RSHIFT/ESC, mouse capture)
 *  hosting an owo-ui component tree via OwoUIAdapter. owo owns layout/widgets/scroll/clipping;
 *  NTH's cached renderer owns the crimson visuals through custom surfaces. */
public class NthScreen extends Screen {
    public static NthScreen active;
    private final NthOwoUI ui = new NthOwoUI();
    private OwoUIAdapter<FlowLayout> adapter;
    private boolean needsRebuild = true;
    private final long openMs = Util.getMeasuringTimeMs();
    private boolean closing = false;
    private long closeMs = 0;
    private float es = 1f, eox = 0f, eoy = 0f;

    public NthScreen() { super(Text.literal("NTH Client")); }

    @Override protected void init() {
        active = this;
        ui.onTabChange = t -> needsRebuild = true;
        needsRebuild = true;
    }
    private void rebuildOwo() {
        if (adapter != null) adapter.dispose();
        adapter = OwoUIAdapter.createWithoutScreen(0, 0, Theme.W, Theme.H, (h, v) -> ui.buildRoot());
        adapter.inflateAndMount();
        needsRebuild = false;
    }
    @Override public boolean shouldPause() { return false; }
    public void beginClose() { if (!closing) { closing = true; closeMs = Util.getMeasuringTimeMs(); } }
    @Override public void removed() {
        if (active == this) active = null;
        if (adapter != null) adapter.dispose();
        NthClient.get().config().save();
    }
    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Anim.tick();
        var cfg = NthClient.get().config();
        long now = Util.getMeasuringTimeMs();
        float base = Math.max(0.1f, Math.min(1f, Math.min((width - 40) / (float) Theme.W, (height - 40) / (float) Theme.H)));
        float openP = Anim.easeOutCubic(Math.min(1f, (now - openMs) / 250f));
        float sa = 0.96f + 0.04f * openP, alpha = openP;
        if (closing) {
            float q = Anim.easeOutCubic(Math.min(1f, (now - closeMs) / 170f));
            alpha = 1f - q; sa = 1f - 0.04f * q;
            if (q >= 1f) { client.setScreen(null); return; }
        }
        ctx.fill(0, 0, width, height, ((int) (cfg.dim * 255) << 24));
        if (cfg.blur && client.world != null) applyBlur(delta);
        es = base * sa; eox = (width - Theme.W * es) / 2f; eoy = (height - Theme.H * es) / 2f;
        Render.viewScale = es; Render.viewOffX = eox; Render.viewOffY = eoy; Render.globalAlpha = alpha;
        if (needsRebuild) rebuildOwo();
        ctx.getMatrices().push();
        ctx.getMatrices().translate(eox, eoy, 0);
        ctx.getMatrices().scale(es, es, 1f);
        adapter.render(ctx, (int) ((mouseX - eox) / es), (int) ((mouseY - eoy) / es), delta);
        ctx.getMatrices().pop();
        Render.globalAlpha = 1f; Render.scissorClear(ctx);
    }
    private double lx(double mx) { return (mx - eox) / es; }
    private double ly(double my) { return (my - eoy) / es; }
    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (closing || adapter == null) return false;
        if (ui.captureModule != null) { ui.captureModule = null; needsRebuild = true; return true; }
        return adapter.mouseClicked(lx(mouseX), ly(mouseY), button);
    }
    @Override public boolean mouseReleased(double mx, double my, int b) { return adapter != null && adapter.mouseReleased(lx(mx), ly(my), b); }
    @Override public boolean mouseDragged(double mx, double my, int b, double dx, double dy) { return adapter != null && adapter.mouseDragged(lx(mx), ly(my), b, dx, dy); }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { return adapter != null && adapter.mouseScrolled(lx(mx), ly(my), h, v); }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (ui.captureModule != null) {
            if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) ui.captureModule.setKey(InputUtil.UNKNOWN_KEY);
            else if (key != GLFW.GLFW_KEY_ESCAPE) ui.captureModule.setKey(InputUtil.fromKeyCode(key, scan));
            ui.captureModule = null; needsRebuild = true; return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) { beginClose(); return true; }
        return adapter != null && adapter.keyPressed(key, scan, mods);
    }
    @Override public boolean charTyped(char c, int mods) { return adapter != null && adapter.charTyped(c, mods); }
}
