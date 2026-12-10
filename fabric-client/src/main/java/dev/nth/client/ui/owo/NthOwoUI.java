package dev.nth.client.ui.owo;
import dev.nth.client.NthClient;
import dev.nth.client.module.Module;
import dev.nth.client.module.Setting;
import dev.nth.client.module.modules.HudModule;
import dev.nth.client.telemetry.Telemetry;
import dev.nth.client.ui.Anim;
import dev.nth.client.ui.Render;
import dev.nth.client.ui.Theme;
import io.wispforest.owo.ui.component.*;
import io.wispforest.owo.ui.container.Containers;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.ScrollContainer;
import io.wispforest.owo.ui.core.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Interface content as owo-ui components; static-per-tab trees keep layout deterministic. */
public class NthOwoUI {
    public int tab = 0;
    public String search = "";
    public int category = 0;
    public Module captureModule;
    public Consumer<Integer> onTabChange = t -> {};
    private final MinecraftClient mc = MinecraftClient.getInstance();
    private final Map<String, Float> knobs = new HashMap<>();
    private final Map<String, Boolean> expanded = new HashMap<>();
    private FlowLayout moduleList;

    private static LabelComponent lbl(String s, int color) {
        LabelComponent l = Components.label(Text.of(s));
        l.color(Color.ofArgb(color)); l.shadow(false);
        return l;
    }
    private static FlowLayout row() {
        FlowLayout f = Containers.horizontalFlow(Sizing.fill(), Sizing.content());
        f.gap(8); f.verticalAlignment(VerticalAlignment.CENTER);
        return f;
    }
    private static FlowLayout col() {
        FlowLayout f = Containers.verticalFlow(Sizing.fill(), Sizing.content());
        f.gap(8);
        return f;
    }
    private static FlowLayout card(FlowLayout inner) {
        FlowLayout wrap = Containers.verticalFlow(Sizing.fill(), Sizing.content());
        wrap.surface(NthSurface.card()); wrap.padding(Insets.of(12, 12, 14, 14));
        wrap.child(inner);
        return wrap;
    }
    private ButtonComponent toggle(Module m) {
        ButtonComponent b = Components.button(Text.empty(), btn -> m.toggle());
        b.sizing(Sizing.fixed(34), Sizing.fixed(18));
        b.renderer((ctx, btn, delta) -> {
            float k = knobs.getOrDefault(m.id, m.isEnabled() ? 1f : 0f);
            k = Anim.approach(k, m.isEnabled() ? 1f : 0f, 110);
            knobs.put(m.id, k);
            int x = btn.x(), y = btn.y(), w = btn.width(), h = btn.height();
            Render.roundRect(ctx, x, y, w, h, 9, Anim.lerpColor(Theme.BORDER, Theme.BORDER_HI, Math.max(k, btn.isHovered() ? 0.6f : 0f)));
            Render.roundRect(ctx, x + 1, y + 1, w - 2, h - 2, 8, Anim.lerpColor(Theme.INACTIVE, Theme.ACCENT, k));
            Render.circle(ctx, (int) (x + 9 + k * (w - 18)), y + h / 2, 13, 0xF2FFFFFF);
        });
        return b;
    }
    private ButtonComponent navButton(String name, int index) {
        ButtonComponent b = Components.button(Text.of(name), btn -> { tab = index; onTabChange.accept(index); });
        b.sizing(Sizing.content(), Sizing.fixed(30));
        b.renderer((ctx, btn, delta) -> {
            boolean active = tab == index;
            int x = btn.x(), y = btn.y(), w = btn.width(), h = btn.height();
            if (active) {
                Render.roundRect(ctx, x - 2, y - 2, w + 4, h + 4, 17, 0x26E53853);
                Render.roundRect(ctx, x, y, w, h, 15, Theme.ACCENT);
                Render.roundRect(ctx, x, y, w, h, 15, 0x59FF788C);
            } else if (btn.isHovered()) {
                Render.roundRect(ctx, x, y, w, h, 15, Theme.CARD_HI);
            }
            int col = active ? 0xFFFFFFFF : (btn.isHovered() ? Theme.TEXT : Theme.TEXT_DIM);
            Render.textC(ctx, name, x + w / 2, y + (h - 8) / 2, col);
        });
        return b;
    }
    public FlowLayout buildRoot() {
        FlowLayout panel = Containers.verticalFlow(Sizing.fixed(Theme.W), Sizing.fixed(Theme.H));
        panel.surface(NthSurface.panel());
        panel.padding(Insets.of(20, 18, 24, 24));
        panel.gap(10);
        FlowLayout header = row();
        FlowLayout logo = Containers.verticalFlow(Sizing.fixed(36), Sizing.fixed(36));
        logo.surface((ctx, c) -> { Render.roundRect(ctx, c.x(), c.y(), c.width(), c.height(), 12, Theme.ACCENT); Render.textScaled(ctx, "N", c.x() + 12, c.y() + 9, 2f, 0xFFFFFFFF); });
        header.child(logo);
        FlowLayout titles = col(); titles.gap(2);
        titles.child(lbl("NTH CLIENT", Theme.TEXT));
        titles.child(lbl("premium client - fabric " + mc.getGameVersion(), Theme.TEXT_FAINT));
        header.child(titles);
        header.child(Components.spacer());
        long sess = NthClient.get().telemetry().sessionMs() / 1000;
        header.child(lbl(String.format("SESSION %02d:%02d", sess / 60, sess % 60), 0xE6FFA0AC));
        panel.child(header);
        FlowLayout tabs = Containers.horizontalFlow(Sizing.fill(), Sizing.content());
        tabs.gap(6);
        tabs.child(navButton("Overview", 0));
        tabs.child(navButton("Modules", 1));
        tabs.child(navButton("HUD", 2));
        tabs.child(navButton("Settings", 3));
        panel.child(tabs);
        FlowLayout content = Containers.verticalFlow(Sizing.fill(), Sizing.fill());
        content.gap(10);
        switch (tab) {
            case 0 -> overview(content);
            case 1 -> modules(content);
            case 2 -> hud(content);
            case 3 -> settings(content);
        }
        panel.child(content);
        panel.child(lbl("RSHIFT toggle  -  ESC close", Theme.TEXT_FAINT));
        return panel;
    }
    private void stat(FlowLayout parent, String label, String value, String chip, boolean live) {
        FlowLayout c = col(); c.gap(4);
        c.child(lbl(label, Theme.TEXT_FAINT));
        c.child(lbl(value, live ? Theme.TEXT : Theme.TEXT_FAINT));
        c.child(lbl(chip, live ? 0xE6FF8CA0 : Theme.TEXT_FAINT));
        FlowLayout wrap = Containers.verticalFlow(Sizing.fill(25), Sizing.content());
        wrap.surface(NthSurface.card()); wrap.padding(Insets.of(12, 12, 14, 14));
        wrap.child(c);
        parent.child(wrap);
    }
    private void overview(FlowLayout content) {
        Telemetry t = NthClient.get().telemetry();
        boolean world = mc.world != null && mc.player != null;
        FlowLayout stats = Containers.horizontalFlow(Sizing.fill(), Sizing.content());
        stats.gap(10);
        stat(stats, "FPS", world ? String.valueOf(MinecraftClient.getCurrentFps()) : "--", world ? "LIVE" : "NO WORLD", world);
        float avg = t.avgFrameMs();
        stat(stats, "FRAME TIME", avg > 0 ? String.format("%.1fms", avg) : "--", avg > 0 ? "LIVE" : "WAITING", avg > 0);
        int cps = t.cps(0);
        stat(stats, "CPS", String.valueOf(cps), cps > 0 ? "LIVE" : "IDLE", cps > 0);
        stat(stats, "MODULES", NthClient.get().modules().activeCount() + "/" + NthClient.get().modules().all().size(), "ACTIVE", true);
        content.child(stats);
        FlowLayout body = Containers.horizontalFlow(Sizing.fill(), Sizing.fill());
        body.gap(10);
        FlowLayout left = col();
        FlowLayout session = col(); session.gap(4);
        long s = t.sessionMs() / 1000;
        session.child(lbl("SESSION", Theme.TEXT_FAINT));
        session.child(lbl(String.format("%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60), Theme.TEXT));
        session.child(lbl("Minecraft " + mc.getGameVersion() + "  -  Java " + System.getProperty("java.version", "?"), Theme.TEXT_DIM));
        left.child(card(session));
        FlowLayout quick = col(); quick.child(lbl("QUICK MODULES", Theme.TEXT_FAINT));
        for (String id : new String[]{"sprint", "fullbright", "keystrokes"}) {
            Module m = NthClient.get().modules().get(id);
            FlowLayout r = row(); r.child(lbl(m.name, Theme.TEXT_DIM)); r.child(Components.spacer()); r.child(toggle(m));
            quick.child(r);
        }
        left.child(card(quick));
        body.child(left);
        FlowLayout status = col(); status.child(lbl("LIVE STATUS", Theme.TEXT_FAINT));
        status.child(lbl("Attack cooldown: " + (world ? (int) (mc.player.getAttackCooldownProgress(0f) * 100) + "%" : "-- inactive"), Theme.TEXT_DIM));
        Integer ping = null;
        if (world && mc.getNetworkHandler() != null) {
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (e != null) ping = e.getLatency();
        }
        status.child(lbl("Ping: " + (ping != null ? ping + " ms" : "-- singleplayer"), Theme.TEXT_DIM));
        Runtime rt = Runtime.getRuntime();
        status.child(lbl("Memory: " + (rt.totalMemory() - rt.freeMemory()) / 1048576 + " / " + rt.maxMemory() / 1048576 + " MB", Theme.TEXT_DIM));
        status.child(lbl("Hunger: " + (world ? mc.player.getHungerManager().getFoodLevel() + " / 20" : "-- inactive"), Theme.TEXT_DIM));
        status.child(lbl("Position: " + (world ? String.format("%d, %d, %d", (int) mc.player.getX(), (int) mc.player.getY(), (int) mc.player.getZ()) : "-- inactive"), Theme.TEXT_DIM));
        FlowLayout right = Containers.verticalFlow(Sizing.fill(), Sizing.fill());
        right.surface(NthSurface.card()); right.padding(Insets.of(12, 12, 14, 14)); right.child(status);
        body.child(right);
        content.child(body);
    }

    private void modules(FlowLayout content) {
        FlowLayout controls = row();
        TextBoxComponent searchBox = Components.textBox(Sizing.fill(), search);
        searchBox.placeholder(Text.of("Search modules"));
        searchBox.onChanged().subscribe(str -> { search = str; refillModules(); });
        controls.child(searchBox);
        String[] cats = {"All", "Movement", "Render", "HUD"};
        for (int i = 0; i < cats.length; i++) {
            final int idx = i;
            ButtonComponent cb = Components.button(Text.of(cats[i]), btn -> { category = idx; refillModules(); });
            cb.sizing(Sizing.content(), Sizing.fixed(24));
            cb.renderer((ctx, btn, d) -> {
                boolean on = category == idx;
                Render.roundRect(ctx, btn.x(), btn.y(), btn.width(), btn.height(), 12, on ? Theme.ACCENT : Theme.CARD);
                Render.roundRect(ctx, btn.x(), btn.y(), btn.width(), btn.height(), 12, on ? 0x59FF788C : Theme.BORDER);
                Render.textC(ctx, cats[idx], btn.x() + btn.width() / 2, btn.y() + (btn.height() - 8) / 2, on ? 0xFFFFFFFF : Theme.TEXT_DIM);
            });
            controls.child(cb);
        }
        content.child(controls);
        moduleList = col();
        ScrollContainer<FlowLayout> scroll = Containers.verticalScroll(Sizing.fill(), Sizing.fill(), moduleList);
        scroll.scrollbarThiccness(3); scroll.scrollStep(24);
        content.child(scroll);
        refillModules();
    }
    private void refillModules() {
        if (moduleList == null) return;
        for (Component c : new java.util.ArrayList<>(moduleList.children())) moduleList.removeChild(c);
        String q = search.toLowerCase();
        for (Module m : NthClient.get().modules().all()) {
            if (category == 1 && m.category != Module.Category.MOVEMENT) continue;
            if (category == 2 && m.category != Module.Category.RENDER) continue;
            if (category == 3 && m.category != Module.Category.HUD) continue;
            if (!q.isEmpty() && !m.name.toLowerCase().contains(q) && !m.description.toLowerCase().contains(q)) continue;
            moduleList.child(moduleCard(m));
        }
    }
    private FlowLayout moduleCard(Module m) {
        FlowLayout inner = col(); inner.gap(6);
        FlowLayout head = row();
        FlowLayout names = col(); names.gap(1);
        names.child(lbl(m.name, Theme.TEXT));
        names.child(lbl(Render.fit(m.description, 240), Theme.TEXT_FAINT));
        head.child(names); head.child(Components.spacer()); head.child(toggle(m));
        inner.child(head);
        FlowLayout keys = row();
        ButtonComponent kb = Components.button(Text.of(keyName(m)), btn -> captureModule = m);
        kb.sizing(Sizing.content(), Sizing.fixed(20));
        kb.renderer((ctx, btn, d) -> {
            Render.roundRect(ctx, btn.x(), btn.y(), btn.width(), btn.height(), 9, captureModule == m ? Theme.ACCENT_GLOW : Theme.CARD);
            Render.roundRect(ctx, btn.x(), btn.y(), btn.width(), btn.height(), 9, captureModule == m ? Theme.BORDER_HI : Theme.BORDER);
            Render.textC(ctx, captureModule == m ? "press key.." : keyName(m), btn.x() + btn.width() / 2, btn.y() + 6, Theme.TEXT_DIM);
        });
        keys.child(kb);
        boolean exp = expanded.getOrDefault(m.id, false);
        ButtonComponent ex = Components.button(Text.of(exp ? "hide settings" : "settings"), btn -> { expanded.put(m.id, !exp); refillModules(); });
        ex.sizing(Sizing.content(), Sizing.fixed(20));
        ex.renderer(ButtonComponent.Renderer.flat(Theme.CARD, Theme.CARD_HI, Theme.INACTIVE));
        keys.child(ex);
        inner.child(keys);
        if (exp) for (Setting<?> st : m.settings) inner.child(settingRow(m, st));
        FlowLayout wrap = Containers.verticalFlow(Sizing.fill(), Sizing.content());
        wrap.surface(m.isEnabled() ? NthSurface.cardHi() : NthSurface.card());
        wrap.padding(Insets.of(10, 10, 12, 12)); wrap.child(inner);
        return wrap;
    }
    private String keyName(Module m) { return m.keyBinding.isUnbound() ? "None" : Text.translatable(m.keyBinding.getBoundKeyTranslationKey()).getString(); }
    private Component settingRow(Module m, Setting<?> st) {
        if (st instanceof Setting.Bool b) {
            CheckboxComponent cb = Components.checkbox(Text.of(b.name));
            cb.checked(b.get()); cb.onChanged(v -> b.set(v));
            return cb;
        }
        if (st instanceof Setting.Num n) {
            FlowLayout r = col(); r.gap(2);
            r.child(lbl(n.name, Theme.TEXT_DIM));
            SliderComponent sl = Components.slider(Sizing.fill());
            sl.value(n.t()); sl.scrollStep(0.02);
            sl.message(v -> Text.of(n.name + ": " + String.format("%.2f", n.min + v * (n.max - n.min))));
            sl.onChanged().subscribe(v -> n.setClamped(n.min + v * (n.max - n.min)));
            r.child(sl);
            return r;
        }
        if (st instanceof Setting.Mode mo) {
            FlowLayout r = row();
            r.child(lbl(mo.name, Theme.TEXT_DIM)); r.child(Components.spacer());
            ButtonComponent cyc = Components.button(Text.of(mo.get()), btn -> {
                int i = mo.options.indexOf(mo.get());
                mo.set(mo.options.get((i + 1) % mo.options.size()));
                btn.setMessage(Text.of(mo.get()));
            });
            cyc.sizing(Sizing.content(), Sizing.fixed(22));
            cyc.renderer(ButtonComponent.Renderer.flat(Theme.CARD, Theme.CARD_HI, Theme.INACTIVE));
            r.child(cyc);
            return r;
        }
        if (st instanceof Setting.Color co) {
            FlowLayout r = row();
            r.child(lbl(co.name, Theme.TEXT_DIM)); r.child(Components.spacer());
            int[] presets = {0xFFFFFFFF, 0xFFE53853, 0xFFB21B30, 0xFFFF8A3D, 0xFFFFD23D, 0xFF7BE06B, 0xFF3DD6C8, 0xFF4D9FFF, 0xFF9B6BFF, 0xFFFF6BB5};
            ButtonComponent sw = Components.button(Text.of(String.format("#%06X", co.get() & 0xFFFFFF)), btn -> {
                int idx = 0; for (int i = 0; i < presets.length; i++) if (presets[i] == co.get()) idx = i;
                int nc = presets[(idx + 1) % presets.length];
                co.set(nc); btn.setMessage(Text.of(String.format("#%06X", nc & 0xFFFFFF)));
            });
            sw.sizing(Sizing.content(), Sizing.fixed(22));
            sw.renderer((ctx, btn, d) -> {
                Render.roundRect(ctx, btn.x(), btn.y(), btn.width(), btn.height(), 8, Theme.BORDER);
                Render.roundRect(ctx, btn.x() + 2, btn.y() + 2, btn.width() - 4, btn.height() - 4, 6, co.get() | 0xFF000000);
            });
            r.child(sw);
            return r;
        }
        return lbl(st.name, Theme.TEXT_FAINT);
    }
    private void hud(FlowLayout content) {
        content.child(lbl("HUD MODULES - enable and scale. Drag positions in-game; they persist.", Theme.TEXT_FAINT));
        FlowLayout list = col();
        for (Module m : NthClient.get().modules().all()) {
            if (!(m instanceof HudModule h)) continue;
            FlowLayout inner = col(); inner.gap(4);
            FlowLayout head = row();
            head.child(lbl(h.name, Theme.TEXT)); head.child(Components.spacer()); head.child(toggle(h));
            inner.child(head);
            SliderComponent sl = Components.slider(Sizing.fill());
            sl.value((h.scale.get() - 0.5) / 1.5); sl.scrollStep(0.02);
            sl.message(v -> Text.of("Scale: " + String.format("%.1f", 0.5 + v * 1.5)));
            sl.onChanged().subscribe(v -> h.scale.setClamped(0.5 + v * 1.5));
            inner.child(sl);
            FlowLayout wrap = Containers.verticalFlow(Sizing.fill(), Sizing.content());
            wrap.surface(NthSurface.card()); wrap.padding(Insets.of(10, 10, 12, 12)); wrap.child(inner);
            list.child(wrap);
        }
        ScrollContainer<FlowLayout> scroll = Containers.verticalScroll(Sizing.fill(), Sizing.fill(), list);
        scroll.scrollbarThiccness(3); scroll.scrollStep(24);
        content.child(scroll);
    }
    private void settings(FlowLayout content) {
        var cfg = NthClient.get().config();
        FlowLayout ui = col(); ui.child(lbl("INTERFACE", Theme.TEXT_FAINT));
        CheckboxComponent particles = Components.checkbox(Text.of("Pixel particles"));
        particles.checked(cfg.particles); particles.onChanged(v -> { cfg.particles = v; cfg.applyUi(); });
        ui.child(particles);
        CheckboxComponent blur = Components.checkbox(Text.of("Menu blur (vanilla blur strength; off by default for Iris Xe)"));
        blur.checked(cfg.blur); blur.onChanged(v -> { cfg.blur = v; cfg.applyUi(); });
        ui.child(blur);
        SliderComponent dim = Components.slider(Sizing.fill());
        dim.value((cfg.dim - 0.2) / 0.65); dim.message(v -> Text.of("Background dim: " + String.format("%.2f", 0.2 + v * 0.65)));
        dim.onChanged().subscribe(v -> { cfg.dim = (float) (0.2 + v * 0.65); cfg.applyUi(); });
        ui.child(dim);
        SliderComponent speed = Components.slider(Sizing.fill());
        speed.value((cfg.animSpeed - 0.5) / 1.0); speed.message(v -> Text.of("Animation speed: " + String.format("%.1f", 0.5 + v * 1.0)));
        speed.onChanged().subscribe(v -> { cfg.animSpeed = (float) (0.5 + v * 1.0); cfg.applyUi(); });
        ui.child(speed);
        content.child(card(ui));
        FlowLayout client = col(); client.child(lbl("CLIENT", Theme.TEXT_FAINT));
        ButtonComponent folder = Components.button(Text.of("Open config folder"), btn -> net.minecraft.util.Util.getOperatingSystem().open(cfg.file.getParent().toFile()));
        folder.renderer(ButtonComponent.Renderer.flat(Theme.CARD, Theme.CARD_HI, Theme.INACTIVE));
        folder.sizing(Sizing.content(), Sizing.fixed(26));
        client.child(folder);
        client.child(lbl("Config: nthclient.json - modules, keybinds, HUD layout and UI settings persist.", Theme.TEXT_FAINT));
        content.child(card(client));
        FlowLayout about = col(); about.child(lbl("ABOUT", Theme.TEXT_FAINT));
        about.child(lbl("NTH Client v" + NthClient.VERSION + "  -  Fabric 1.21.1  -  owo-ui framework", Theme.TEXT));
        about.child(lbl("12 modules - RSHIFT menu - ESC closes - game keeps running behind the menu.", Theme.TEXT_DIM));
        about.child(lbl("All telemetry is measured live - nothing is simulated.", Theme.TEXT_DIM));
        content.child(card(about));
    }
}
