package dev.nth.client.module;
import com.google.gson.JsonObject;
import dev.nth.client.NthClient;
import dev.nth.client.config.Config;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import java.util.ArrayList;
import java.util.List;

public class Module {
    public enum Category { MOVEMENT, RENDER, HUD, VISUALS, PVP, COSMETICS, PERFORMANCE }
    public final String id, name, description;
    public final Category category;
    private boolean enabled;
    public final KeyBinding keyBinding;
    public final List<Setting<?>> settings = new ArrayList<>();
    protected final MinecraftClient mc = MinecraftClient.getInstance();
    public Module(String id, String name, String description, Category category, int defaultKey) {
        this.id = id; this.name = name; this.description = description; this.category = category;
        Config cfg = NthClient.get().config();
        int code = cfg.loadKey(id, defaultKey);
        keyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.nthclient." + id, InputUtil.Type.KEYSYM, code, "category.nthclient"));
        enabled = Config.bool(cfg.module(id), "enabled", false);
    }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean e) {
        if (enabled == e) return;
        enabled = e;
        if (e) onEnable(); else onDisable();
        NthClient.get().config().module(id).addProperty("enabled", e);
        NthClient.get().config().save();
    }
    public void toggle() { setEnabled(!enabled); }
    protected void onEnable() {}
    protected void onDisable() {}
    public void tick(MinecraftClient client) {}
    public boolean handlesOwnKey() { return false; }
    public void applyPersistedState() { if (enabled) onEnable(); }
    protected <S extends Setting<?>> S add(S s) {
        settings.add(s);
        JsonObject o = Config.obj(NthClient.get().config().module(id), "settings");
        switch (s.kind()) {
            case "bool" -> { if (o.has(s.name)) ((Setting.Bool) s).set(o.get(s.name).getAsBoolean()); }
            case "num" -> { if (o.has(s.name)) ((Setting.Num) s).setClamped(o.get(s.name).getAsDouble()); }
            case "mode" -> { if (o.has(s.name)) ((Setting.Mode) s).set(o.get(s.name).getAsString()); }
            case "color" -> { if (o.has(s.name)) ((Setting.Color) s).set(o.get(s.name).getAsInt()); }
        }
        s.onChange(v -> {
            if (v instanceof Boolean b) o.addProperty(s.name, b);
            else if (v instanceof Double d) o.addProperty(s.name, d);
            else if (v instanceof Integer i) o.addProperty(s.name, i);
            else o.addProperty(s.name, v.toString());
            NthClient.get().config().save();
        });
        return s;
    }
    public void setKey(InputUtil.Key key) {
        keyBinding.setBoundKey(key);
        KeyBinding.updateKeysByCode();
        NthClient.get().config().storeKey(id, key);
    }
}
