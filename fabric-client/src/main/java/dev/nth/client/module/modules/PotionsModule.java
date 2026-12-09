package dev.nth.client.module.modules;
import dev.nth.client.module.Setting;
import dev.nth.client.ui.Render;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import java.util.ArrayList;
import java.util.List;

public class PotionsModule extends HudModule {
    private final Setting.Num maxRows = add(new Setting.Num("Max rows", 5, 1, 8, 1));
    public PotionsModule() { super("potions", "Potions", "Active effects with real remaining time.", 0.97f, 0.05f); }
    private List<StatusEffectInstance> effects() {
        List<StatusEffectInstance> out = new ArrayList<>();
        if (mc.player != null) out.addAll(mc.player.getActiveStatusEffects().values());
        return out;
    }
    @Override public int hudW() { return 116; }
    @Override public int hudH() { return Math.max(10, Math.min(effects().size(), (int) (double) maxRows.get()) * 14); }
    @Override protected void renderLocal(DrawContext ctx) {
        List<StatusEffectInstance> es = effects();
        if (es.isEmpty()) { Render.text(ctx, "-- no effects", 0, 1, 0x8CFFFFFF); return; }
        int y = 0;
        for (int i = 0; i < es.size() && i < (int) (double) maxRows.get(); i++) {
            StatusEffectInstance inst = es.get(i);
            StatusEffect eff = inst.getEffectType().value();
            Render.circle(ctx, 4, y + 5, 7, 0xFF000000 | eff.getColor());
            String dur = inst.isInfinite() ? "**:**" : String.format("%d:%02d", inst.getDuration() / 1200, (inst.getDuration() / 20) % 60);
            Render.text(ctx, Render.fit(eff.getName().getString(), 70), 12, y + 1, 0xEBFFFFFF);
            Render.textR(ctx, dur, 116, y + 1, 0xB3FFFFFF);
            y += 14;
        }
    }
}
