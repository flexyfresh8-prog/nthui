package dev.nth.client;
import dev.nth.client.config.Config;
import dev.nth.client.module.ModuleManager;
import dev.nth.client.render.WorldVisualizer;
import dev.nth.client.telemetry.Telemetry;
import dev.nth.client.ui.NthScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NthClient implements ClientModInitializer {
    public static final String MOD_ID = "nthclient";
    public static final String VERSION = "1.0.0";
    public static final Logger LOG = LoggerFactory.getLogger("NTH");
    private static NthClient instance;
    private Config config;
    private ModuleManager modules;
    private Telemetry telemetry;
    private KeyBinding menuKey;
    public static NthClient get() { return instance; }
    public Config config() { return config; }
    public ModuleManager modules() { return modules; }
    public Telemetry telemetry() { return telemetry; }

    @Override
    public void onInitializeClient() {
        instance = this;
        telemetry = new Telemetry();
        config = new Config();
        modules = new ModuleManager(config);
        config.load();
        modules.registerAll();
        WorldVisualizer.init();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.nthclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.nthclient"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean pressed = false;
            while (menuKey.wasPressed()) pressed = true; // drain: one tap can never double-toggle
            if (pressed) {
                if (client.currentScreen == null) client.setScreen(new NthScreen());
                else if (client.currentScreen instanceof NthScreen nth) nth.beginClose();
            }
            modules.tick(client);
        });
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            telemetry.frame(tickCounter.getLastFrameDuration());
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.world != null && mc.player != null && mc.currentScreen == null)
                modules.renderHud(ctx, mc.getWindow().getScaledWidth(), mc.getWindow().getScaledHeight());
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> config.save());
        LOG.info("NTH Client initialized - {} modules", modules.all().size());
    }
}
