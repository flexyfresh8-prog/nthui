package dev.nth.client.module.modules;
import dev.nth.client.module.Setting;
import dev.nth.client.ui.Render;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ArmorModule extends HudModule {
    private final Setting.Bool durability = add(new Setting.Bool("Durability bars", true));
    public ArmorModule() { super("armor", "Armor", "Equipped armor with live durability.", 0.97f, 0.35f); }
    private List<ItemStack> pieces() {
        List<ItemStack> out = new ArrayList<>();
        if (mc.player != null) for (ItemStack s : mc.player.getArmorItems()) if (!s.isEmpty()) out.add(s);
        Collections.reverse(out);
        return out;
    }
    @Override public int hudW() { return 20; }
    @Override public int hudH() { return Math.max(10, pieces().size() * 20); }
    @Override protected void renderLocal(DrawContext ctx) {
        List<ItemStack> ps = pieces();
        if (ps.isEmpty()) { Render.text(ctx, "--", 4, 1, 0x8CFFFFFF); return; }
        int y = 0;
        for (ItemStack s : ps) {
            ctx.drawItem(s, 2, y);
            if (durability.get() && s.isDamageable() && s.getMaxDamage() > 0) {
                float t = 1f - s.getDamage() / (float) s.getMaxDamage();
                int col = t > 0.5f ? 0xFF7BE06B : t > 0.25f ? 0xFFFFD23D : 0xFFE53853;
                ctx.fill(2, y + 17, 18, y + 19, 0x66000000);
                ctx.fill(2, y + 17, 2 + (int) (16 * t), y + 19, col);
            }
            y += 20;
        }
    }
}
