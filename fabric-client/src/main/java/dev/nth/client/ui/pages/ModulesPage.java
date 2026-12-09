package dev.nth.client.ui.pages;
import dev.nth.client.NthClient;
import dev.nth.client.module.Module;
import dev.nth.client.module.Setting;
import dev.nth.client.ui.*;
import net.minecraft.client.gui.DrawContext;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Searchable module cards with real toggles, keybinds and persisted settings. */
public class ModulesPage extends Page {
    private static class Card {
        final Module m; final Widgets.Toggle toggle; final Widgets.KeybindChip chip;
        final List<Widgets.W> widgets = new ArrayList<>();
        final List<Setting<?>> settings = new ArrayList<>();
        boolean expanded = false; float hover = 0f;
        int x, y, h;
        Card(Module m) {
            this.m = m;
            toggle = new Widgets.Toggle(m::isEnabled, m::setEnabled);
            chip = new Widgets.KeybindChip(m);
            for (Setting<?> s : m.settings) {
                settings.add(s);
                if (s instanceof Setting.Bool b) widgets.add(new Widgets.Checkbox(b));
                else if (s instanceof Setting.Num n) widgets.add(new Widgets.Slider(n));
                else if (s instanceof Setting.Mode mo) widgets.add(new Widgets.Dropdown(mo));
                else if (s instanceof Setting.Color c) widgets.add(new Widgets.ColorPicker(c));
            }
        }
        int settingsH() {
            int hh = 0;
            for (Widgets.W wd : widgets) hh += (wd instanceof Widgets.ColorPicker ? 20 : wd.h) + 8;
            return hh;
        }
    }
    private final Map<String, Card> cards = new LinkedHashMap<>();
    private final Widgets.SearchField search = new Widgets.SearchField();
    private final Widgets.Scroll scroll = new Widgets.Scroll();
    private final String[] cats = {"All", "Movement", "Render", "HUD"};
    private int cat = 0;
    private Widgets.Dropdown openDropdown;
    private Widgets.ColorPicker openColor;

    public ModulesPage() {
        search.placeholder = "Search modules";
        for (Module m : NthClient.get().modules().all()) cards.put(m.id, new Card(m));
    }

    private List<Card> visible() {
        List<Card> out = new ArrayList<>();
        String q = search.get().toLowerCase();
        for (Card c : cards.values()) {
            if (cat == 1 && c.m.category != Module.Category.MOVEMENT) continue;
            if (cat == 2 && c.m.category != Module.Category.RENDER) continue;
            if (cat == 3 && c.m.category != Module.Category.HUD) continue;
            if (!q.isEmpty() && !c.m.name.toLowerCase().contains(q) && !c.m.description.toLowerCase().contains(q)) continue;
            out.add(c);
        }
        return out;
    }

    @Override
    public void render(DrawContext ctx, double mx, double my) {
        search.x = 24; search.y = 148; search.w = 300;
        search.render(ctx, mx, my);
        int cx = 336;
        for (int i = 0; i < cats.length; i++) {
            int cw = Render.width(cats[i]) + 22;
            boolean on = cat == i;
            boolean hov = mx >= cx && mx < cx + cw && my >= 148 && my < 174;
            Render.roundRect(ctx, cx, 148, cw, 26, 13, on ? Theme.ACCENT : Anim.lerpColor(Theme.CARD, Theme.CARD_HI, hov ? 1 : 0));
            Render.roundRect(ctx, cx, 148, cw, 26, 13, on ? 0x59FF788C : Theme.BORDER);
            Render.text(ctx, cats[i], cx + 11, 157, on ? 0xFFFFFFFF : Theme.TEXT_DIM);
            cx += cw + 6;
        }
        List<Card> vis = visible();
        int[] colY = {0, 0};
        double myC = my + scroll.pos;
        for (int i = 0; i < vis.size(); i++) {
            Card c = vis.get(i);
            int col = i % 2;
            c.x = 24 + col * 382; c.y = colY[col];
            c.h = 64 + (c.expanded ? c.settingsH() + 12 : 0);
            colY[col] += c.h + 12;
        }
        int contentH = Math.max(colY[0], colY[1]);
        scroll.begin(ctx, 24, 186, 752, 370, contentH);
        for (Card c : vis) {
            c.hover = Anim.approach(c.hover, (mx >= c.x && mx < c.x + 370 && myC >= c.y && myC < c.y + c.h) ? 1f : 0f, 120);
            Render.card(ctx, c.x, c.y, 370, c.h, Theme.R_CARD, Anim.lerpColor(Theme.CARD, Theme.CARD_HI, c.hover * 0.6f),
                    c.m.isEnabled() ? Anim.lerpColor(Theme.BORDER, Theme.BORDER_HI, 0.7f) : Theme.BORDER);
            Render.roundRect(ctx, c.x + 12, c.y + 12, 32, 32, 10, Theme.CARD_HI);
            Render.icon(ctx, c.m.id, c.x + 28, c.y + 28, c.m.isEnabled() ? Theme.ACCENT_HI : Theme.TEXT_DIM);
            Render.text(ctx, c.m.name, c.x + 52, c.y + 15, Theme.TEXT);
            Render.text(ctx, Render.fit(c.m.description, 220), c.x + 52, c.y + 33, Theme.TEXT_FAINT);
            c.toggle.x = c.x + 324; c.toggle.y = c.y + 12;
            c.toggle.render(ctx, mx, myC);
            c.chip.x = c.x + 292; c.chip.y = c.y + 38;
            c.chip.render(ctx, mx, myC);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(c.x + 278, c.y + 47, 0);
            if (c.expanded) ctx.getMatrices().scale(1, -1, 1);
            Render.icon(ctx, "chevron", 0, 0, Theme.TEXT_FAINT);
            ctx.getMatrices().pop();
            if (c.expanded) {
                ctx.fill(c.x + 12, c.y + 66, c.x + 358, c.y + 67, 0x14FFFFFF);
                int sy = c.y + 74;
                for (int k = 0; k < c.widgets.size(); k++) {
                    Widgets.W wd = c.widgets.get(k);
                    Setting<?> st = c.settings.get(k);
                    if (wd instanceof Widgets.ColorPicker cp) {
                        Render.text(ctx, st.name, c.x + 14, sy + 6, Theme.TEXT_DIM);
                        cp.x = c.x + 336; cp.y = sy;
                        cp.render(ctx, mx, myC);
                        sy += 28;
                    } else {
                        wd.x = c.x + 14; wd.y = sy; wd.w = 342;
                        wd.render(ctx, mx, myC);
                        sy += wd.h + 8;
                    }
                }
            }
        }
        if (openDropdown != null) openDropdown.renderPopup(ctx, mx, myC);
        if (openColor != null) openColor.renderPopup(ctx, mx, myC);
        scroll.end(ctx);
        if (vis.isEmpty()) Render.textC(ctx, "No modules match your search", 400, 300, Theme.TEXT_FAINT);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (search.click(mx, my, btn)) return true;
        int cx = 336;
        for (int i = 0; i < cats.length; i++) {
            int cw = Render.width(cats[i]) + 22;
            if (mx >= cx && mx < cx + cw && my >= 148 && my < 174) { cat = i; scroll.target = 0; return true; }
            cx += cw + 6;
        }
        if (my < 186 || my > 556) return false;
        double myC = my + scroll.pos;
        if (openColor != null && openColor.clickPopup(mx, myC, btn)) return true;
        if (openDropdown != null && openDropdown.click(mx, myC, btn)) { if (!openDropdown.open) openDropdown = null; return true; }
        for (Card c : visible()) {
            if (mx < c.x || mx >= c.x + 370 || myC < c.y || myC >= c.y + c.h) continue;
            if (c.toggle.click(mx, myC, btn)) return true;
            if (c.chip.click(mx, myC, btn)) { if (NthScreen.active != null) NthScreen.active.captureTarget = c.chip; return true; }
            if (c.expanded) {
                for (Widgets.W wd : c.widgets) {
                    if (wd instanceof Widgets.Dropdown d) {
                        if (d.click(mx, myC, btn)) {
                            if (openDropdown != null && openDropdown != d) openDropdown.open = false;
                            openDropdown = d.open ? d : null;
                            return true;
                        }
                    } else if (wd instanceof Widgets.ColorPicker cp) {
                        if (cp.click(mx, myC, btn)) {
                            if (openColor != null && openColor != cp) openColor.open = false;
                            openColor = cp.open ? cp : null;
                            return true;
                        }
                    } else if (wd.click(mx, myC, btn)) return true;
                }
            }
            c.expanded = !c.expanded;
            if (!c.expanded) { openDropdown = null; openColor = null; }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn) {
        double myC = my + scroll.pos;
        if (openColor != null && openColor.dragPopup(mx, myC)) return true;
        for (Card c : visible()) if (c.expanded) for (Widgets.W wd : c.widgets) if (wd.drag(mx, myC, btn)) return true;
        return false;
    }
    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        double myC = my + scroll.pos;
        for (Card c : visible()) for (Widgets.W wd : c.widgets) if (wd.release(mx, myC, btn)) return true;
        return false;
    }
    @Override public boolean mouseScrolled(double mx, double my, double dy) { scroll.wheel(dy); return true; }
    @Override public boolean keyPressed(int key) { if (key == 259) return search.backspace(); return false; }
    @Override public boolean charTyped(char c) { return search.charTyped(c); }
    @Override public void onLeave() {
        search.focused = false;
        if (openDropdown != null) openDropdown.open = false;
        if (openColor != null) openColor.open = false;
        openDropdown = null; openColor = null;
    }
}
