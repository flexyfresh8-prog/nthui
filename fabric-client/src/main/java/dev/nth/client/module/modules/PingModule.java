package dev.nth.client.module.modules;
import dev.nth.client.module.Setting;
import dev.nth.client.ui.Render;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

public class PingModule extends HudModule {
    private final Setting.Color color = add(new Setting.Color("Color", 0xFFFFFFFF));
    public PingModule() { super("ping", "Ping", "Server latency from the player list.", 0.97f, 0.02f); }
    @Override public int hudW() { return 56; }
    @Override public int hudH() { return 10; }
    @Override protected void renderLocal(DrawContext ctx) {
        Integer ping = null;
        if (mc.player != null && mc.getNetworkHandler() != null) {
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (e != null) ping = e.getLatency();
        }
        Render.text(ctx, ping != null ? ping + " ms" : "-- ms", 0, 1, ping != null ? color.get() : 0x8CFFFFFF);
    }
}
