package dev.nth.client.ui;
import dev.nth.client.module.Module;
import dev.nth.client.module.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class Widgets {
    public static abstract class W {
        public int x, y, w, h;
        protected float hover = 0f;
        public boolean over(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
        protected void hover(double mx, double my) { hover = Anim.approach(hover, over(mx, my) ? 1f : 0f, 120); }
        public boolean click(double mx, double my, int btn) { return false; }
        public boolean release(double mx, double my, int btn) { return false; }
        public boolean drag(double mx, double my, int btn) { return false; }
        public abstract void render(DrawContext ctx, double mx, double my);
    }

    public static class Toggle extends W {
        private float k;
        private final Supplier<Boolean> get; private final Consumer<Boolean> set;
        public Toggle(Supplier<Boolean> get, Consumer<Boolean> set) { this.get = get; this.set = set; this.w = 34; this.h = 18; k = get.get() ? 1 : 0; }
        @Override public void render(DrawContext ctx, double mx, double my) {
            hover(mx, my);
            k = Anim.approach(k, get.get() ? 1f : 0f, 110);
            int track = Anim.lerpColor(Theme.INACTIVE, Theme.ACCENT, k);
            int border = Anim.lerpColor(Theme.BORDER, Theme.BORDER_HI, Math.max(k, hover * 0.6f));
            Render.roundRect(ctx, x, y, w, h, 9, border);
            Render.roundRect(ctx, x + 1, y + 1, w - 2, h - 2, 8, track);
            int kx = (int) (x + 9 + k * (w - 18));
            Render.circle(ctx, kx, y + h / 2, 13, 0xF2FFFFFF);
        }
        @Override public boolean click(double mx, double my, int btn) {
            if (btn == 0 && over(mx, my)) { set.accept(!get.get()); return true; }
            return false;
        }
    }

    public static class Slider extends W {
        public final Setting.Num setting;
        private boolean dragging = false;
        public Slider(Setting.Num s) { this.setting = s; this.h = 26; }
        private void update(double mx) { setting.setClamped(setting.min + Math.max(0, Math.min(1, (mx - x - 5) / (double) (w - 10))) * (setting.max - setting.min)); }
        public String fmt() { double v = setting.get(); return setting.step >= 1 ? String.valueOf((int) Math.round(v)) : String.format("%.2f", v).replaceAll("0$", ""); }
        @Override public void render(DrawContext ctx, double mx, double my) {
            hover(mx, my);
            Render.text(ctx, setting.name, x, y, Theme.TEXT_DIM);
            Render.textR(ctx, fmt(), x + w, y, Theme.TEXT);
            int ty = y + 16;
            Render.roundRect(ctx, x, ty, w, 4, 2, Theme.INACTIVE);
            int fw = (int) (5 + setting.t() * (w - 10));
            Render.roundRect(ctx, x, ty, Math.max(4, fw), 4, 2, Anim.lerpColor(Theme.ACCENT, Theme.ACCENT_HI, hover));
            Render.circle(ctx, x + fw, ty + 2, dragging ? 12 : 10, 0xF2FFFFFF);
        }
        @Override public boolean click(double mx, double my, int btn) { if (btn == 0 && over(mx, my)) { dragging = true; update(mx); return true; } return false; }
        @Override public boolean drag(double mx, double my, int btn) { if (dragging) { update(mx); return true; } return false; }
        @Override public boolean release(double mx, double my, int btn) { if (dragging) { dragging = false; return true; } return false; }
    }

    public static class Dropdown extends W {
        public final Setting.Mode setting;
        public boolean open = false;
        private float expand = 0f;
        public Dropdown(Setting.Mode s) { this.setting = s; this.h = 22; }
        @Override public void render(DrawContext ctx, double mx, double my) {
            hover(mx, my);
            expand = Anim.approach(expand, open ? 1f : 0f, 130);
            Render.text(ctx, setting.name, x, y + 6, Theme.TEXT_DIM);
            int bx = x + w - 110;
            Render.card(ctx, bx, y, 110, 22, 8, Anim.lerpColor(Theme.CARD, Theme.CARD_HI, hover), open ? Theme.BORDER_HI : Theme.BORDER);
            Render.text(ctx, Render.fit(setting.get(), 84), bx + 8, y + 7, Theme.TEXT);
            Render.icon(ctx, "chevron", bx + 100, y + 11, Theme.TEXT_DIM);
        }
        public void renderPopup(DrawContext ctx, double mx, double my) {
            if (expand <= 0.02f) return;
            int bx = x + w - 110;
            int oy = y + 24;
            int oh = (int) (setting.options.size() * 18 * expand);
            Render.card(ctx, bx, oy, 110, Math.max(4, oh + 4), 8, 0xE6140A0E, Theme.BORDER);
            Render.scissorPush(ctx, bx, oy, 110, oh + 4);
            for (int i = 0; i < setting.options.size(); i++) {
                String o = setting.options.get(i);
                int ry = oy + 2 + i * 18;
                boolean sel = o.equals(setting.get());
                boolean hov = mx >= bx && mx < bx + 110 && my >= ry && my < ry + 18;
                if (sel || hov) Render.roundRect(ctx, bx + 2, ry, 106, 18, 6, sel ? Theme.ACCENT_GLOW : Theme.CARD_HI);
                Render.text(ctx, o, bx + 8, ry + 5, sel ? Theme.TEXT : Theme.TEXT_DIM);
            }
            Render.scissorPop(ctx);
        }
        @Override public boolean click(double mx, double my, int btn) {
            if (btn != 0) return false;
            int bx = x + w - 110;
            if (open) {
                for (int i = 0; i < setting.options.size(); i++) {
                    int ry = y + 26 + i * 18;
                    if (mx >= bx && mx < bx + 110 && my >= ry && my < ry + 18) { setting.set(setting.options.get(i)); open = false; return true; }
                }
                if (mx >= bx && mx < bx + 110 && my >= y && my < y + 22) { open = false; return true; }
                open = false; return false;
            }
            if (mx >= bx && mx < bx + 110 && my >= y && my < y + 22) { open = true; return true; }
            return false;
        }
    }

    public static class Checkbox extends W {
        public final Setting.Bool setting;
        private float k;
        public Checkbox(Setting.Bool s) { this.setting = s; this.h = 18; k = s.get() ? 1 : 0; }
        @Override public void render(DrawContext ctx, double mx, double my) {
            hover(mx, my);
            k = Anim.approach(k, setting.get() ? 1f : 0f, 110);
            Render.roundRect(ctx, x, y + 1, 16, 16, 5, Anim.lerpColor(Theme.BORDER, Theme.BORDER_HI, Math.max(k, hover * 0.5f)));
            Render.roundRect(ctx, x + 1, y + 2, 14, 14, 4, Anim.lerpColor(Theme.INACTIVE, Theme.ACCENT, k));
            if (k > 0.05f) Render.icon(ctx, "check", x + 8, y + 9, Anim.alpha(0xFFFFFFFF, k));
            Render.text(ctx, setting.name, x + 24, y + 5, Theme.TEXT);
        }
        @Override public boolean click(double mx, double my, int btn) {
            if (btn == 0 && mx >= x && mx < x + 24 + Render.width(setting.name) && my >= y && my < y + 18) { setting.set(!setting.get()); return true; }
            return false;
        }
    }

    public static class ColorPicker extends W {
        public final Setting.Color setting;
        public boolean open = false;
        private static final int[] PRESETS = {0xFFFFFFFF, 0xFFE53853, 0xFFB21B30, 0xFFFF8A3D, 0xFFFFD23D, 0xFF7BE06B, 0xFF3DD6C8, 0xFF4D9FFF, 0xFF9B6BFF, 0xFFFF6BB5, 0xFF9AA0A6, 0xFF222222};
        private final float[] rgb = new float[3];
        public ColorPicker(Setting.Color s) { this.setting = s; this.w = 20; this.h = 20; sync(); }
        private void sync() { int c = setting.get(); rgb[0] = ((c >> 16) & 0xFF) / 255f; rgb[1] = ((c >> 8) & 0xFF) / 255f; rgb[2] = (c & 0xFF) / 255f; }
        private void apply() { setting.set(0xFF000000 | ((int) (rgb[0] * 255) << 16) | ((int) (rgb[1] * 255) << 8) | (int) (rgb[2] * 255)); }
        public int popupX() { return Math.min(x, Theme.W - Theme.PAD - 158); }
        public int popupY() { return y + 24; }
        @Override public void render(DrawContext ctx, double mx, double my) {
            hover(mx, my);
            Render.roundRect(ctx, x, y, 20, 20, 6, open ? Theme.BORDER_HI : Theme.BORDER);
            Render.roundRect(ctx, x + 2, y + 2, 16, 16, 4, setting.get() | 0xFF000000);
        }
        public void renderPopup(DrawContext ctx, double mx, double my) {
            if (!open) return;
            int px = popupX(), py = popupY();
            Render.card(ctx, px, py, 158, 112, 10, 0xF0140A0E, Theme.BORDER_HI);
            for (int i = 0; i < PRESETS.length; i++) {
                int cx = px + 10 + (i % 6) * 24, cy = py + 10 + (i / 6) * 24;
                Render.roundRect(ctx, cx, cy, 18, 18, 5, PRESETS[i]);
                if (PRESETS[i] == setting.get()) Render.roundRect(ctx, cx - 1, cy - 1, 20, 20, 6, 0x66FFFFFF);
            }
            String[] names = {"R", "G", "B"};
            for (int i = 0; i < 3; i++) {
                int sy = py + 62 + i * 16;
                Render.text(ctx, names[i], px + 10, sy - 3, Theme.TEXT_DIM);
                Render.roundRect(ctx, px + 24, sy, 110, 4, 2, Theme.INACTIVE);
                int fw = (int) (rgb[i] * 110);
                int col = i == 0 ? 0xFFE53853 : i == 1 ? 0xFF7BE06B : 0xFF4D9FFF;
                Render.roundRect(ctx, px + 24, sy, Math.max(4, fw), 4, 2, col);
                Render.circle(ctx, px + 24 + fw, sy + 2, 8, 0xF2FFFFFF);
            }
        }
        public boolean clickPopup(double mx, double my, int btn) {
            if (!open || btn != 0) return false;
            int px = popupX(), py = popupY();
            for (int i = 0; i < PRESETS.length; i++) {
                int cx = px + 10 + (i % 6) * 24, cy = py + 10 + (i / 6) * 24;
                if (mx >= cx && mx < cx + 18 && my >= cy && my < cy + 18) { setting.set(PRESETS[i]); sync(); return true; }
            }
            for (int i = 0; i < 3; i++) {
                int sy = py + 62 + i * 16;
                if (mx >= px + 20 && mx < px + 140 && my >= sy - 5 && my < sy + 9) { rgb[i] = (float) Math.max(0, Math.min(1, (mx - px - 24) / 110.0)); apply(); return true; }
            }
            if (mx >= px && mx < px + 158 && my >= py && my < py + 112) return true;
            open = false; return false;
        }
        public boolean dragPopup(double mx, double my) {
            if (!open) return false;
            int px = popupX(), py = popupY();
            for (int i = 0; i < 3; i++) {
                int sy = py + 62 + i * 16;
                if (mx >= px + 20 && mx < px + 140 && my >= sy - 6 && my < sy + 10) { rgb[i] = (float) Math.max(0, Math.min(1, (mx - px - 24) / 110.0)); apply(); return true; }
            }
            return false;
        }
        @Override public boolean click(double mx, double my, int btn) { if (btn == 0 && over(mx, my)) { open = !open; if (open) sync(); return true; } return false; }
    }

    public static class KeybindChip extends W {
        public final Module module;
        public boolean capturing = false;
        public KeybindChip(Module m) { this.module = m; this.h = 18; }
        public String label() {
            if (capturing) return "..";
            if (module.keyBinding.isUnbound()) return "None";
            return Text.translatable(module.keyBinding.getBoundKeyTranslationKey()).getString();
        }
        @Override public void render(DrawContext ctx, double mx, double my) {
            hover(mx, my);
            w = Render.width(label()) + 24;
            Render.roundRect(ctx, x, y, w, h, 9, capturing ? Theme.ACCENT_GLOW : Anim.lerpColor(Theme.CARD, Theme.CARD_HI, hover));
            Render.roundRect(ctx, x, y, w, h, 9, capturing ? Theme.BORDER_HI : Theme.BORDER);
            Render.icon(ctx, "key", x + 9, y + 9, Theme.TEXT_DIM);
            Render.text(ctx, label(), x + 17, y + 5, capturing ? Theme.ACCENT_HI : Theme.TEXT_DIM);
        }
        @Override public boolean click(double mx, double my, int btn) { if (btn == 0 && over(mx, my)) { capturing = true; return true; } return false; }
    }

    public static class Button extends W {
        public String label; public final String icon; private final Runnable action;
        private float press = 0f;
        public Button(String label, String icon, Runnable action) { this.label = label; this.icon = icon; this.action = action; this.h = 26; }
        @Override public void render(DrawContext ctx, double mx, double my) {
            hover(mx, my);
            press = Anim.approach(press, 0f, 90);
            int bg = Anim.lerpColor(Theme.CARD, Theme.CARD_HI, hover);
            Render.card(ctx, x, y + (int) press, w, h, 12, bg, Anim.lerpColor(Theme.BORDER, Theme.BORDER_HI, hover));
            int tx = x + 12;
            if (icon != null) { Render.icon(ctx, icon, x + 14, y + h / 2, Theme.TEXT_DIM); tx = x + 26; }
            Render.text(ctx, Render.fit(label, w - (tx - x) - 10), tx, y + 9, Theme.TEXT);
        }
        @Override public boolean click(double mx, double my, int btn) { if (btn == 0 && over(mx, my)) { press = 1f; action.run(); return true; } return false; }
    }

    public static class SearchField extends W {
        public final StringBuilder text = new StringBuilder();
        public boolean focused = false;
        public String placeholder = "Search";
        public SearchField() { this.h = 26; }
        public String get() { return text.toString(); }
        @Override public void render(DrawContext ctx, double mx, double my) {
            hover(mx, my);
            Render.card(ctx, x, y, w, h, 12, Anim.lerpColor(Theme.CARD, Theme.CARD_HI, hover), focused ? Theme.BORDER_HI : Theme.BORDER);
            Render.icon(ctx, "search", x + 14, y + 13, Theme.TEXT_FAINT);
            Render.scissorPush(ctx, x + 26, y + 4, w - 34, h - 8);
            String s = text.toString();
            if (s.isEmpty() && !focused) Render.text(ctx, placeholder, x + 26, y + 9, Theme.TEXT_FAINT);
            else Render.text(ctx, s, x + 26, y + 9, Theme.TEXT);
            if (focused && (Util.getMeasuringTimeMs() / 500) % 2 == 0) {
                int cx = x + 26 + Render.width(s) + 1;
                ctx.fill(cx, y + 7, cx + 1, y + 19, Anim.alpha(Theme.TEXT, Render.globalAlpha));
            }
            Render.scissorPop(ctx);
        }
        @Override public boolean click(double mx, double my, int btn) { focused = over(mx, my); return focused; }
        public boolean charTyped(char c) { if (focused && c >= 32 && c < 127 && text.length() < 40) { text.append(c); return true; } return false; }
        public boolean backspace() { if (focused && text.length() > 0) { text.deleteCharAt(text.length() - 1); return true; } return false; }
    }

    public static class Scroll {
        public float pos = 0, target = 0;
        public int contentH = 0, viewH = 0, vx, vy, vw;
        public void wheel(double dy) { target = (float) Math.max(0, Math.min(Math.max(0, contentH - viewH), target - dy * 26)); }
        public void begin(DrawContext ctx, int x, int y, int w, int h, int contentH) {
            this.vx = x; this.vy = y; this.vw = w; this.viewH = h; this.contentH = contentH;
            target = (float) Math.max(0, Math.min(Math.max(0, contentH - h), target));
            pos = Anim.approach(pos, target, 90);
            Render.scissorPush(ctx, x, y, w, h);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(0, -pos, 0);
        }
        public void end(DrawContext ctx) {
            ctx.getMatrices().pop();
            Render.scissorPop(ctx);
            if (contentH > viewH) {
                int trackH = viewH - 8;
                int thumbH = Math.max(18, (int) (trackH * (viewH / (float) contentH)));
                int ty = vy + 4 + (int) ((trackH - thumbH) * (pos / Math.max(1, contentH - viewH)));
                Render.roundRect(ctx, vx + vw - 4, vy + 4, 3, trackH, 2, 0x14FFFFFF);
                Render.roundRect(ctx, vx + vw - 4, ty, 3, thumbH, 2, 0x59E53853);
            }
        }
    }
    private Widgets() {}
}
