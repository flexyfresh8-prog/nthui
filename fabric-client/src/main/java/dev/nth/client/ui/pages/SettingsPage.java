package dev.nth.client.ui.pages;
import com.google.gson.JsonObject;
import dev.nth.client.NthClient;
import dev.nth.client.config.Config;
import dev.nth.client.module.Module;
import dev.nth.client.module.Setting;
import dev.nth.client.module.modules.HudModule;
import dev.nth.client.ui.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

/** Every control here writes through to the persisted config immediately. */
public class SettingsPage extends Page {
    private final Config cfg = NthClient.get().config();
    private final Widgets.Toggle particles = new Widgets.Toggle(() -> cfg.particles, v -> { cfg.particles = v; cfg.applyUi(); });
    private final Widgets.Toggle blur = new Widgets.Toggle(() -> cfg.blur, v -> { cfg.blur = v; cfg.applyUi(); });
    private final Widgets.Slider dim;
    private final Widgets.Slider speed;
    private final Widgets.Button openFolder;
    private final Widgets.Button resetBtn;
    private long armedAt = 0;

    public SettingsPage() {
        Setting.Num dimS = new Setting.Num("Background dim", cfg.dim, 0.2, 0.85, 0.05);
        dimS.onChange(v -> { cfg.dim = v.floatValue(); cfg.applyUi(); });
        dim = new Widgets.Slider(dimS);
        Setting.Num speedS = new Setting.Num("Animation speed", cfg.animSpeed, 0.5, 1.5, 0.1);
        speedS.onChange(v -> { cfg.animSpeed = v.floatValue(); cfg.applyUi(); });
        speed = new Widgets.Slider(speedS);
        openFolder = new Widgets.Button("Open config folder", "folder",
                () -> Util.getOperatingSystem().open(cfg.file.getParent().toFile()));
        resetBtn = new Widgets.Button("Reset all settings", "reset", this::resetClicked);
    }

    private void resetClicked() {
        long now = Util.getMeasuringTimeMs();
        if (now - armedAt > 3000) { armedAt = now; resetBtn.label = "Click again to confirm"; return; }
        armedAt = 0;
        resetBtn.label = "Reset all settings";
        cfg.root = new JsonObject();
        cfg.particles = true; cfg.blur = false; cfg.dim = 0.55f; cfg.animSpeed = 1.0f;
        cfg.applyUi();
        dim.setting.setClamped(0.55);
        speed.setting.setClamped(1.0);
        for (Module m : NthClient.get().modules().all()) {
            m.setEnabled(false);
            for (Setting<?> s : m.settings) resetSetting(s);
            if (m instanceof HudModule h) h.resetPos();
        }
        cfg.save();
    }
    private <T> void resetSetting(Setting<T> s) { s.set(s.def); }

    @Override
    public void render(DrawContext ctx, double mx, double my) {
        if (resetBtn.label.startsWith("Click") && Util.getMeasuringTimeMs() - armedAt > 3000)
            resetBtn.label = "Reset all settings";
        Render.card(ctx, 24, 148, 752, 150, Theme.R_CARD, Theme.CARD, Theme.BORDER);
        Render.text(ctx, "INTERFACE", 40, 162, Theme.TEXT_FAINT);
        Render.text(ctx, "Pixel particles", 40, 190, Theme.TEXT);
        particles.x = 300; particles.y = 186; particles.render(ctx, mx, my);
        Render.text(ctx, "Menu blur", 40, 222, Theme.TEXT);
        blur.x = 300; blur.y = 218; blur.render(ctx, mx, my);
        Render.text(ctx, "Blur uses vanilla Menu Background Blurriness.", 40, 248, Theme.TEXT_FAINT);
        Render.text(ctx, "Off by default - friendly to Iris Xe.", 40, 262, Theme.TEXT_FAINT);
        dim.x = 400; dim.y = 184; dim.w = 340; dim.render(ctx, mx, my);
        speed.x = 400; speed.y = 224; speed.w = 340; speed.render(ctx, mx, my);

        Render.card(ctx, 24, 310, 752, 110, Theme.R_CARD, Theme.CARD, Theme.BORDER);
        Render.text(ctx, "CLIENT", 40, 324, Theme.TEXT_FAINT);
        openFolder.x = 40; openFolder.y = 352; openFolder.w = 220; openFolder.render(ctx, mx, my);
        resetBtn.x = 280; resetBtn.y = 352; resetBtn.w = 240; resetBtn.render(ctx, mx, my);
        Render.text(ctx, "Config: nthclient.json - modules, keybinds, HUD layout and UI settings persist.", 40, 392, Theme.TEXT_FAINT);

        Render.card(ctx, 24, 432, 752, 124, Theme.R_CARD, Theme.CARD, Theme.BORDER);
        Render.text(ctx, "ABOUT", 40, 446, Theme.TEXT_FAINT);
        Render.text(ctx, "NTH Client v" + NthClient.VERSION + "  -  Fabric, Minecraft 1.21.1, Yarn mappings", 40, 466, Theme.TEXT);
        Render.text(ctx, "12 modules - RSHIFT menu - ESC closes - game keeps running behind the menu", 40, 482, Theme.TEXT_DIM);
        Render.text(ctx, "Menu key rebindable in vanilla Controls > NTH Client.", 40, 498, Theme.TEXT_DIM);
        Render.text(ctx, "Rendering: cached geometry, batched quads, no full-screen shaders by default.", 40, 514, Theme.TEXT_DIM);
        Render.text(ctx, "All telemetry is measured live - nothing is simulated.", 40, 530, Theme.TEXT_DIM);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (particles.click(mx, my, btn)) return true;
        if (blur.click(mx, my, btn)) return true;
        if (dim.click(mx, my, btn)) return true;
        if (speed.click(mx, my, btn)) return true;
        if (openFolder.click(mx, my, btn)) return true;
        return resetBtn.click(mx, my, btn);
    }
    @Override public boolean mouseDragged(double mx, double my, int btn) { return dim.drag(mx, my, btn) || speed.drag(mx, my, btn); }
    @Override public boolean mouseReleased(double mx, double my, int btn) { return dim.release(mx, my, btn) || speed.release(mx, my, btn); }
}
