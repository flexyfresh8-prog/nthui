package dev.nth.client.ui.pages;
import dev.nth.client.NthClient;
import dev.nth.client.module.Module;
import dev.nth.client.module.modules.HudModule;
import dev.nth.client.ui.*;
import net.minecraft.client.gui.DrawContext;
import java.util.ArrayList;
import java.util.List;

/** WYSIWYG HUD editor: the preview runs the exact same render code as the in-game HUD. */
public class HudPage extends Page {
    private static final int PX = 36, PY = 160, PW = 416, PH = 234;
    private final List<HudModule> huds = new ArrayList<>();
    private final List<Widgets.Toggle> toggles = new ArrayList<>();
    private final List<Widgets.Slider> sliders = new ArrayList<>();
    private final Widgets.Button reset;
    private HudModule dragging; private float grabDX, grabDY;

    public HudPage() {
        for (Module m : NthClient.get().modules().all()) {
            if (m instanceof HudModule h) {
                huds.add(h);
                toggles.add(new Widgets.Toggle(h::isEnabled, h::setEnabled));
                sliders.add(new Widgets.Slider(h.scale));
            }
        }
        reset = new Widgets.Button("Reset layout", "reset", () -> { for (HudModule h : huds) h.resetPos(); });
    }

    @Override
    public void render(DrawContext ctx, double mx, double my) {
        Render.card(ctx, 24, 148, 440, 280, Theme.R_CARD, Theme.CARD, Theme.BORDER);
        ctx.fill(PX, PY, PX + PW, PY + PH, 0xFF0A0A0C);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(PX, PY, 0);
        Render.scissorPush(ctx, PX, PY, PW, PH);
        boolean any = false;
        for (HudModule h : huds) if (h.isEnabled()) { h.renderHud(ctx, PW, PH); any = true; }
        Render.scissorPop(ctx);
        ctx.getMatrices().pop();
        if (!any) Render.textC(ctx, "Enable a HUD module to preview it", PX + PW / 2, PY + PH / 2, Theme.TEXT_FAINT);
        Render.text(ctx, "PREVIEW - drag elements to move them", 36, 400, Theme.TEXT_FAINT);
        reset.x = 24; reset.y = 440; reset.w = 210;
        reset.render(ctx, mx, my);
        Render.text(ctx, "Positions and scales save instantly.", 24, 478, Theme.TEXT_FAINT);
        Render.text(ctx, "The preview uses the real HUD renderer.", 24, 492, Theme.TEXT_FAINT);

        Render.card(ctx, 476, 148, 300, 408, Theme.R_CARD, Theme.CARD, Theme.BORDER);
        Render.text(ctx, "HUD MODULES", 492, 158, Theme.TEXT_FAINT);
        for (int i = 0; i < huds.size(); i++) {
            int y = 176 + i * 54;
            Render.text(ctx, huds.get(i).name, 492, y + 4, Theme.TEXT);
            Widgets.Toggle t = toggles.get(i);
            t.x = 728; t.y = y;
            t.render(ctx, mx, my);
            Widgets.Slider s = sliders.get(i);
            s.x = 492; s.y = y + 22; s.w = 268;
            s.render(ctx, mx, my);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return false;
        if (reset.click(mx, my, btn)) return true;
        for (Widgets.Toggle t : toggles) if (t.click(mx, my, btn)) return true;
        for (Widgets.Slider s : sliders) if (s.click(mx, my, btn)) return true;
        if (mx >= PX && mx < PX + PW && my >= PY && my < PY + PH) {
            for (int i = huds.size() - 1; i >= 0; i--) {
                HudModule h = huds.get(i);
                if (!h.isEnabled()) continue;
                float s = h.scale.get().floatValue();
                float w = h.hudW() * s, hh = h.hudH() * s;
                float px = PX + h.posX * (PW - w), py = PY + h.posY * (PH - hh);
                if (mx >= px - 6 && mx < px + w + 6 && my >= py - 6 && my < py + hh + 6) {
                    dragging = h; grabDX = (float) (mx - px); grabDY = (float) (my - py);
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn) {
        for (Widgets.Slider s : sliders) if (s.drag(mx, my, btn)) return true;
        if (dragging != null) {
            float s = dragging.scale.get().floatValue();
            float w = dragging.hudW() * s, hh = dragging.hudH() * s;
            dragging.posX = (float) Math.max(0, Math.min(1, (mx - grabDX - PX) / Math.max(1, PW - w)));
            dragging.posY = (float) Math.max(0, Math.min(1, (my - grabDY - PY) / Math.max(1, PH - hh)));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        for (Widgets.Slider s : sliders) if (s.release(mx, my, btn)) return true;
        if (dragging != null) { dragging.savePos(); dragging = null; return true; }
        return false;
    }
}
