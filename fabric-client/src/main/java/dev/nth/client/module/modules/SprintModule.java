package dev.nth.client.module.modules;
import dev.nth.client.module.Module;
import dev.nth.client.module.Setting;
import net.minecraft.client.MinecraftClient;

public class SprintModule extends Module {
    private final Setting.Bool forwardOnly = add(new Setting.Bool("Forward only", true));
    public SprintModule() { super("sprint", "Sprint", "Automatically sprints while you move.", Category.MOVEMENT, -1); }
    @Override public void tick(MinecraftClient client) {
        if (client.player == null || client.currentScreen != null) return;
        var in = client.player.input;
        boolean moving = forwardOnly.get() ? in.pressingForward : (in.pressingForward || in.pressingBack || in.pressingLeft || in.pressingRight);
        if (moving && !client.player.isSneaking() && client.player.getHungerManager().getFoodLevel() > 6) client.player.setSprinting(true);
    }
}
