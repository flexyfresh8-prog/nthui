package dev.nth.client.module.modules;
import com.google.gson.JsonObject;
import dev.nth.client.NthClient;
import dev.nth.client.config.Config;
import dev.nth.client.module.Module;
import dev.nth.client.module.Setting;
import dev.nth.client.ui.Render;
import net.minecraft.client.gui.DrawContext;

/** Base for draggable, scalable HUD elements. Positions are normalized and persisted. */
public abstract class HudModule extends Module {
    public float posX, posY;
    private final float defX, defY;
    public final Setting.Num scale = add(new Setting.Num("Scale", 1.0, 0.5, 2.0, 0.1));
    protected HudModule(String id, String name, String desc, float defX, float defY) {
        super(id, name, desc, Category.HUD, -1);
        this.defX = defX; this.defY = defY;
        JsonObject pos = Config.obj(NthClient.get().config().module(id), "pos");
        posX = (float) Config.num(pos, "x", defX);
        posY = (float) Config.num(pos, "y", defY);
    }
    public abstract int hudW();
    public abstract int hudH();
    protected abstract void renderLocal(DrawContext ctx);
    public void savePos() {
        JsonObject pos = Config.obj(NthClient.get().config().module(id), "pos");
        pos.addProperty("x", posX); pos.addProperty("y", posY);
        NthClient.get().config().save();
    }
    public void resetPos() { posX = defX; posY = defY; savePos(); }
    public void renderHud(DrawContext ctx, int sw, int sh) {
        float s = scale.get().floatValue();
        float w = hudW() * s, h = hudH() * s;
        float px = posX * Math.max(0, sw - w), py = posY * Math.max(0, sh - h);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(px, py, 0);
        ctx.getMatrices().scale(s, s, 1f);
        Render.roundRect(ctx, -5, -5, hudW() + 10, hudH() + 10, 8, 0x66000000);
        renderLocal(ctx);
        ctx.getMatrices().pop();
    }
}
