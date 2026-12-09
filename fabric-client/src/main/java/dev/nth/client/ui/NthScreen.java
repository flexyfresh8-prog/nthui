package dev.nth.client.ui;
import dev.nth.client.NthClient;
import dev.nth.client.ui.pages.HudPage;
import dev.nth.client.ui.pages.ModulesPage;
import dev.nth.client.ui.pages.OverviewPage;
import dev.nth.client.ui.pages.SettingsPage;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

/**
 * Centered 800x600 logical interface. Scales down on small resolutions, keeps the world
 * visible behind a dim layer, releases/recaptures the mouse via the vanilla screen
 * lifecycle, and never pauses the game. RSHIFT is drained in the client tick handler.
 */
public class NthScreen extends Screen {
    public static NthScreen active;
    private static final String[] TABS = {"Overview", "Modules", "HUD", "Settings"};
    private static final String[] TAB_ICONS = {"overview", "modules", "hud", "settings"};
    private Page[] pages;
    private int tab = 0, prevTab = 0;
    private long tabChangeMs = 0;
    private final long openMs = Util.getMeasuringTimeMs();
    private boolean closing = false;
    private long closeMs = 0;
    private float indX = 24, indW = 80;
    public Widgets.KeybindChip captureTarget;
    private float es = 1f, eox = 0f, eoy = 0f;

    public NthScreen() { super(Text.literal("NTH Client")); }

    @Override
    protected void init() {
        active = this;
        pages = new Page[]{new OverviewPage(), new ModulesPage(), new HudPage(), new SettingsPage()};
    }

    @Override
    public boolean shouldPause() { return false; }

    public void beginClose() { if (!closing) { closing = true; closeMs = Util.getMeasuringTimeMs(); } }

    @Override
    public void removed() {
        if (active == this) active = null;
        NthClient.get().config().save();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Anim.tick();
        var cfg = NthClient.get().config();
        long now = Util.getMeasuringTimeMs();
        float base = Math.max(0.1f, Math.min(1f, Math.min((width - 40) / (float) Theme.W, (height - 40) / (float) Theme.H)));
        float openP = Anim.easeOutCubic(Math.min(1f, (now - openMs) / 250f));
        float sa = 0.96f + 0.04f * openP;
        float alpha = openP;
        if (closing) {
            float q = Anim.easeOutCubic(Math.min(1f, (now - closeMs) / 170f));
            alpha = 1f - q;
            sa = 1f - 0.04f * q;
            if (q >= 1f) { client.setScreen(null); return; }
        }
        ctx.fill(0, 0, width, height, ((int) (cfg.dim * 255) << 24));
        if (cfg.blur && client.world != null) applyBlur(delta);

        es = base * sa;
        eox = (width - Theme.W * es) / 2f;
        eoy = (height - Theme.H * es) / 2f;
        Render.viewScale = es; Render.viewOffX = eox; Render.viewOffY = eoy;
        Render.globalAlpha = alpha;

        ctx.getMatrices().push();
        ctx.getMatrices().translate(eox, eoy, 0);
        ctx.getMatrices().scale(es, es, 1f);

        Render.roundRect(ctx, -3, 1, Theme.W + 6, Theme.H + 6, 20, Theme.SHADOW);
        Render.roundRect(ctx, 0, 0, Theme.W, Theme.H, Theme.R_PANEL, Theme.PANEL_BORDER);
        Render.panel(ctx);
        if (cfg.particles) {
            Render.scissorPush(ctx, 1, 1, Theme.W - 2, Theme.H - 2);
            Render.particles(ctx);
            Render.scissorPop(ctx);
        }

        Render.roundRect(ctx, 24, 22, 40, 40, 12, Theme.ACCENT);
        Render.textScaled(ctx, "N", 38, 33, 2f, 0xFFFFFFFF);
        Render.textScaled(ctx, "NTH CLIENT", 76, 26, 1.5f, Theme.TEXT);
        Render.text(ctx, "premium client - fabric " + client.getGameVersion(), 76, 47, Theme.TEXT_FAINT);
        Render.roundRect(ctx, 596, 30, 122, 24, 12, 0x1AE53853);
        Render.roundRect(ctx, 596, 30, 122, 24, 12, 0x4DE53853);
        Render.circle(ctx, 610, 42, 6, 0xFFFF5064);
        long sess = NthClient.get().telemetry().sessionMs() / 1000;
        Render.text(ctx, String.format("SESSION %02d:%02d", sess / 60, sess % 60), 620, 38, 0xE6FFA0AC);
        Render.roundRect(ctx, 726, 30, 50, 24, 12, Theme.CARD);
        Render.textC(ctx, "v" + NthClient.VERSION, 751, 38, Theme.TEXT_DIM);

        int[] xs = new int[TABS.length]; int[] ws = new int[TABS.length];
        int nx = 24;
        for (int i = 0; i < TABS.length; i++) { xs[i] = nx; ws[i] = Render.width(TABS[i]) + 42; nx += ws[i] + 6; }
        indX = Anim.approach(indX, xs[tab], 140);
        indW = Anim.approach(indW, ws[tab], 140);
        Render.roundRect(ctx, (int) indX - 2, 84, (int) indW + 4, 38, 19, 0x26E53853);
        Render.roundRect(ctx, (int) indX, 86, (int) indW, 34, Theme.R_PILL, Theme.ACCENT);
        Render.roundRect(ctx, (int) indX, 86, (int) indW, 34, Theme.R_PILL, 0x59FF788C);
        double lx = (mouseX - eox) / es, ly = (mouseY - eoy) / es;
        for (int i = 0; i < TABS.length; i++) {
            boolean hov = lx >= xs[i] && lx < xs[i] + ws[i] && ly >= 86 && ly < 120;
            int col = tab == i ? 0xFFFFFFFF : Anim.lerpColor(Theme.TEXT_DIM, Theme.TEXT, hov ? 1f : 0f);
            Render.icon(ctx, TAB_ICONS[i], xs[i] + 16, 103, col);
            Render.text(ctx, TABS[i], xs[i] + 30, 99, col);
        }
        ctx.fill(24, 134, 776, 135, 0x14FFFFFF);

        float t = Anim.easeOutCubic(Math.min(1f, (now - tabChangeMs) / 200f));
        float slide = (tab >= prevTab ? 1 : -1) * 12f * (1f - t);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(slide, 0, 0);
        Render.globalAlpha = alpha * (0.25f + 0.75f * t);
        pages[tab].render(ctx, lx, ly);
        ctx.getMatrices().pop();
        Render.globalAlpha = alpha;

        Render.text(ctx, "RSHIFT toggle  -  ESC close", 24, 574, Theme.TEXT_FAINT);
        Render.textR(ctx, "NTH Client", 776, 574, Theme.TEXT_FAINT);

        ctx.getMatrices().pop();
        Render.globalAlpha = 1f;
        Render.scissorClear(ctx);
    }

    private double lx(double mx) { return (mx - eox) / es; }
    private double ly(double my) { return (my - eoy) / es; }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (closing || pages == null) return false;
        double x = lx(mouseX), y = ly(mouseY);
        if (captureTarget != null) { captureTarget.capturing = false; captureTarget = null; return true; }
        if (y >= 86 && y < 120) {
            int nx = 24;
            for (int i = 0; i < TABS.length; i++) {
                int w = Render.width(TABS[i]) + 42;
                if (x >= nx && x < nx + w) {
                    if (i != tab) { pages[tab].onLeave(); prevTab = tab; tab = i; tabChangeMs = Util.getMeasuringTimeMs(); }
                    return true;
                }
                nx += w + 6;
            }
        }
        return pages[tab].mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return pages != null && pages[tab].mouseReleased(lx(mouseX), ly(mouseY), button);
    }
    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        return pages != null && pages[tab].mouseDragged(lx(mouseX), ly(mouseY), button);
    }
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double hAmount, double vAmount) {
        return pages != null && pages[tab].mouseScrolled(lx(mouseX), ly(mouseY), vAmount);
    }
    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (captureTarget != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) captureTarget.capturing = false;
            else if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
                captureTarget.module.setKey(InputUtil.UNKNOWN_KEY); captureTarget.capturing = false;
            } else {
                captureTarget.module.setKey(InputUtil.fromKeyCode(key, scanCode)); captureTarget.capturing = false;
            }
            captureTarget = null;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) { beginClose(); return true; }
        return pages != null && pages[tab].keyPressed(key);
    }
    @Override
    public boolean charTyped(char chr, int modifiers) { return pages != null && pages[tab].charTyped(chr); }
}
