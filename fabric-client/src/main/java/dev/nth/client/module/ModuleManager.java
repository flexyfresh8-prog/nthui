package dev.nth.client.module;
import dev.nth.client.config.Config;
import dev.nth.client.module.modules.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

public class ModuleManager {
    private final Map<String, Module> modules = new LinkedHashMap<>();
    private final Config config;
    public ModuleManager(Config config) { this.config = config; }
    public void registerAll() {
        reg(new SprintModule()); reg(new ToggleSneakModule()); reg(new FullbrightModule());
        reg(new ZoomModule()); reg(new NoHurtCamModule()); reg(new KeystrokesModule());
        reg(new CpsModule()); reg(new FpsModule()); reg(new CoordsModule());
        reg(new ArmorModule()); reg(new PotionsModule()); reg(new PingModule());
        reg(new HitboxModule()); reg(new HitRangeModule()); reg(new LookDirModule()); reg(new CapeModule());
        KeyBinding.updateKeysByCode();
        for (Module m : modules.values()) m.applyPersistedState();
    }
    private void reg(Module m) { modules.put(m.id, m); }
    public Module get(String id) { return modules.get(id); }
    public Collection<Module> all() { return modules.values(); }
    public long activeCount() { return modules.values().stream().filter(Module::isEnabled).count(); }
    public void tick(MinecraftClient client) {
        for (Module m : modules.values()) {
            if (!m.handlesOwnKey()) {
                boolean pressed = false;
                while (m.keyBinding.wasPressed()) pressed = true;
                if (pressed && client.currentScreen == null) m.toggle();
            }
            if (m.isEnabled()) m.tick(client);
        }
    }
    public void renderHud(DrawContext ctx, int sw, int sh) {
        for (Module m : modules.values()) if (m instanceof HudModule h && h.isEnabled()) h.renderHud(ctx, sw, sh);
    }
}
