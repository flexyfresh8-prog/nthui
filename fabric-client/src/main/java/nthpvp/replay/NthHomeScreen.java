package nthpvp.replay;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.Locale;

/** Native Minecraft UI for NTH Client. Drawn in a centered 800x600 logical space. */
public final class NthHomeScreen extends Screen {
    private static final int LOGICAL_W = 800;
    private static final int LOGICAL_H = 600;
    private static final int BG = 0xFF0B080D;
    private static final int PANEL = 0xEE171118;
    private static final int PANEL_ALT = 0xEE20141E;
    private static final int RED = 0xFFE84858;
    private static final int RED_DARK = 0xFF9E2037;
    private static final int TEXT = 0xFFF8EFF3;
    private static final int MUTED = 0xFFB7A6B0;
    private static final int FAINT = 0xFF806F79;
    private static final int LINE = 0xFF49303B;

    private static final String[] TABS = {"Overview", "Modules", "Neural Arena", "Neural Inspector", "Replay Studio", "Settings"};
    private final long openedAt = System.nanoTime();
    private long lastFrame = System.nanoTime();
    private float openProgress;
    private int selectedTab;
    private int targetTab;
    private int hoveredTab = -1;
    private boolean[] modules = {true, true, false, false, true};
    private String toast = "Ready for a private practice session";
    private boolean searchFocused;
    private String search = "";

    public NthHomeScreen() {
        super(Text.literal("NTH Client"));
    }

    @Override
    protected void init() {
        openProgress = 0f;
    }

    @Override
    public void tick() {
        float dt = Math.min(0.05f, (System.nanoTime() - lastFrame) / 1_000_000_000f);
        lastFrame = System.nanoTime();
        openProgress = Math.min(1f, openProgress + dt / 0.24f);
        if (selectedTab != targetTab && openProgress >= 0.95f) selectedTab = targetTab;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        MinecraftClient client = MinecraftClient.getInstance();
        float scale = Math.min(width / (float) LOGICAL_W, height / (float) LOGICAL_H);
        int ox = Math.round((width - LOGICAL_W * scale) / 2f);
        int oy = Math.round((height - LOGICAL_H * scale) / 2f);
        int lx = Math.round((mouseX - ox) / scale);
        int ly = Math.round((mouseY - oy) / scale);
        float eased = 1f - (float) Math.pow(1f - openProgress, 3);

        context.fill(0, 0, width, height, 0x7A000000);
        context.getMatrices().push();
        context.getMatrices().translate(ox, oy, 0);
        context.getMatrices().scale(scale, scale, 1f);
        drawWorld(context, (System.nanoTime() - openedAt) / 1_000_000_000f);
        context.getMatrices().translate(0, (1f - eased) * 10f, 0);
        drawSurface(context, client, lx, ly, (System.nanoTime() - openedAt) / 1_000_000_000f);
        context.getMatrices().pop();
        super.render(context, mouseX, mouseY, delta);
    }

    private void drawWorld(DrawContext c, float time) {
        c.fillGradient(0, 0, LOGICAL_W, LOGICAL_H, BG, 0xFF230B16);
        c.fillGradient(0, 0, LOGICAL_W, 180, 0x502E0C18, 0x000B080D);
        for (int i = 0; i < 46; i++) {
            int x = Math.floorMod(i * 149 + (int) (time * (7 + i % 4)), LOGICAL_W);
            int y = Math.floorMod(i * 71 + (int) (time * (4 + i % 3)), LOGICAL_H);
            int size = 1 + i % 3;
            c.fill(x, y, x + size, y + size, 0x2BE84858);
        }
    }

    private void drawSurface(DrawContext c, MinecraftClient client, int mouseX, int mouseY, float time) {
        roundedPanel(c, 18, 14, 764, 572, 0xE9161018, LINE);
        text(c, "NTH", 42, 47, 24, RED, true);
        text(c, "CLIENT", 87, 47, 24, TEXT, true);
        text(c, "PRIVATE COMBAT / RESEARCH", 613, 44, 9, MUTED, true);
        c.fill(40, 61, 760, 62, LINE);

        int x = 36;
        hoveredTab = -1;
        for (int i = 0; i < TABS.length; i++) {
            int w = i == 3 ? 124 : (i == 4 ? 106 : 94);
            boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= 76 && mouseY <= 105;
            if (hover) hoveredTab = i;
            boolean active = targetTab == i;
            pill(c, x, 72, w, 30, active, hover);
            text(c, TABS[i].toUpperCase(Locale.ROOT), x + 10, 91, 8, active ? TEXT : MUTED, true);
            x += w + 7;
        }

        if (selectedTab == 0) overview(c, client, time);
        else if (selectedTab == 1) modulesPage(c, mouseX, mouseY);
        else if (selectedTab == 2) arenaPage(c, mouseX, mouseY, time);
        else if (selectedTab == 3) inspectorPage(c, time);
        else if (selectedTab == 4) replayPage(c);
        else settingsPage(c, mouseX, mouseY);

        c.fill(40, 557, 760, 558, LINE);
        text(c, toast, 42, 576, 9, MUTED, false);
        text(c, "RSHIFT  toggle   /   ESC  close", 598, 576, 8, FAINT, false);
    }

    private void overview(DrawContext c, MinecraftClient client, float time) {
        text(c, "COMBAT CONTROL ROOM", 42, 140, 18, TEXT, true);
        text(c, "A compact workspace for measured play and private research.", 42, 158, 9, MUTED, false);
        stat(c, 42, 180, 160, "FPS", client.getCurrentFps() > 0 ? Integer.toString(client.getCurrentFps()) : "INACTIVE", "live client value", TEXT);
        stat(c, 212, 180, 160, "FRAME TIME", client.getCurrentFps() > 0 ? String.format(Locale.ROOT, "%.1f ms", 1000f / client.getCurrentFps()) : "INACTIVE", "derived from FPS", TEXT);
        stat(c, 382, 180, 160, "COOLDOWN", cooldown(client), "combat state", RED);
        stat(c, 552, 180, 160, "CPS", "INACTIVE", "no input stream", MUTED);
        roundedPanel(c, 42, 278, 432, 242, PANEL, LINE);
        text(c, "LIVE READOUT", 62, 307, 10, MUTED, true);
        c.fill(62, 320, 454, 321, LINE);
        row(c, 62, 350, "ACTIVE MODULES", activeModuleCount() + " / 5");
        row(c, 62, 380, "CHECKPOINT", "UNAVAILABLE");
        row(c, 62, 410, "INFERENCE", "INACTIVE");
        row(c, 62, 440, "SESSION", duration());
        row(c, 62, 470, "RECENT FIGHTS", "NO MATCHES");
        roundedPanel(c, 492, 278, 266, 242, PANEL_ALT, LINE);
        text(c, "SAFETY MODE", 512, 307, 10, MUTED, true);
        text(c, "LEGIT MODE", 512, 352, 16, RED, true);
        text(c, "Automation disabled in public play.", 512, 376, 9, TEXT, false);
        text(c, "Neural combat is limited to", 512, 414, 9, MUTED, false);
        text(c, "private or consenting arenas.", 512, 430, 9, MUTED, false);
        c.fill(512, 460, 738, 464, 0xFF351A27);
        c.fill(512, 460, 672 + (int) (12 * Math.sin(time)), 464, RED_DARK);
    }

    private void modulesPage(DrawContext c, int mouseX, int mouseY) {
        text(c, "MODULES", 42, 140, 18, TEXT, true);
        text(c, "Search, toggle, and configure only real client modules.", 42, 158, 9, MUTED, false);
        roundedPanel(c, 42, 176, 716, 36, PANEL_ALT, LINE);
        text(c, search.isEmpty() ? "Search modules" : search, 58, 199, 10, search.isEmpty() ? FAINT : TEXT, false);
        String[] names = {"Keystrokes", "Attack cooldown", "Combo counter", "Aim analysis", "Knockback viz"};
        String[] desc = {"Movement inputs and clicks", "Vanilla attack timing", "Consecutive hit tracking", "Measured aim telemetry", "Private arena visualization"};
        for (int i = 0; i < names.length; i++) {
            int y = 228 + i * 52;
            roundedPanel(c, 42, y, 716, 42, i % 2 == 0 ? PANEL : PANEL_ALT, LINE);
            text(c, names[i], 58, y + 18, 10, TEXT, true);
            text(c, desc[i], 190, y + 18, 9, MUTED, false);
            toggle(c, 704, y + 9, modules[i]);
        }
    }

    private void arenaPage(DrawContext c, int mouseX, int mouseY, float time) {
        text(c, "NEURAL ARENA", 42, 140, 18, TEXT, true);
        text(c, "Private practice only. Native combat physics and preserved GRU state.", 42, 158, 9, MUTED, false);
        roundedPanel(c, 42, 180, 300, 320, PANEL_ALT, LINE);
        text(c, "PLAYER PREVIEW", 62, 208, 10, MUTED, true);
        int cx = 192, cy = 330;
        c.fill(cx - 54, cy - 70, cx + 54, cy + 70, 0x241A0C15);
        c.fill(cx - 22, cy - 58, cx + 22, cy - 18, RED_DARK);
        c.fill(cx - 31, cy - 10, cx + 31, cy + 64, 0xFF402235);
        c.fill(cx - 49, cy + 2, cx - 32, cy + 56, 0xFF251622);
        c.fill(cx + 32, cy + 2, cx + 49, cy + 56, 0xFF251622);
        text(c, "native entity preview", 128, 450, 8, MUTED, false);
        roundedPanel(c, 362, 180, 396, 320, PANEL, LINE);
        field(c, 384, 216, "CHECKPOINT", "UNAVAILABLE");
        field(c, 384, 268, "ARCHITECTURE", "SPEED");
        field(c, 384, 320, "OPPONENT", "BALANCED");
        field(c, 384, 372, "EQUIPMENT", "DIAMOND");
        button(c, 384, 442, 172, 30, "START PRIVATE FIGHT", RED);
        button(c, 568, 442, 166, 30, "INSTANT REMATCH", 0xFF502839);
    }

    private void inspectorPage(DrawContext c, float time) {
        text(c, "NEURAL INSPECTOR", 42, 140, 18, TEXT, true);
        text(c, "Measured outputs are separated from interpreted behavior.", 42, 158, 9, MUTED, false);
        roundedPanel(c, 42, 180, 350, 320, PANEL, LINE);
        text(c, "ACTION PROBABILITIES", 62, 210, 10, MUTED, true);
        String[] labels = {"FORWARD", "STRAFE", "JUMP", "SPRINT", "ATTACK"};
        for (int i = 0; i < labels.length; i++) {
            int y = 246 + i * 40;
            text(c, labels[i], 62, y, 9, TEXT, true);
            c.fill(150, y - 8, 360, y - 4, 0xFF321A27);
            text(c, "INACTIVE", 270, y, 8, FAINT, false);
        }
        roundedPanel(c, 412, 180, 346, 320, PANEL_ALT, LINE);
        text(c, "MODEL TELEMETRY", 432, 210, 10, MUTED, true);
        row(c, 432, 250, "GRU ACTIVATIONS", "INACTIVE");
        row(c, 432, 286, "FUTURE REWARD", "INACTIVE");
        row(c, 432, 322, "OPPONENT DISTANCE", "INACTIVE");
        row(c, 432, 358, "LATENCY", "INACTIVE");
        row(c, 432, 394, "TECHNIQUES", "NONE DETECTED");
        text(c, "Telemetry appears when a real inference stream is active.", 432, 454, 8, MUTED, false);
    }

    private void replayPage(DrawContext c) {
        text(c, "REPLAY STUDIO", 42, 140, 18, TEXT, true);
        text(c, "Frame-by-frame combat review with synchronized telemetry.", 42, 158, 9, MUTED, false);
        roundedPanel(c, 42, 180, 716, 320, PANEL, LINE);
        text(c, "NO REPLAY LOADED", 72, 252, 18, TEXT, true);
        text(c, "Import an NTHPVP trace to begin inspection.", 72, 280, 10, MUTED, false);
        button(c, 72, 324, 152, 30, "LOAD TRACE", RED);
        text(c, "Camera: third person / 60 FPS export / telemetry ready", 72, 392, 9, MUTED, false);
    }

    private void settingsPage(DrawContext c, int mouseX, int mouseY) {
        text(c, "SETTINGS", 42, 140, 18, TEXT, true);
        text(c, "Performance and presentation preferences.", 42, 158, 9, MUTED, false);
        roundedPanel(c, 42, 180, 716, 320, PANEL, LINE);
        setting(c, 62, 224, "Pixel particles", "Lightweight background motion", true);
        setting(c, 62, 276, "Blur effect", "Disabled by default for Iris Xe", false);
        setting(c, 62, 328, "Performance preset", "Balanced / Intel Iris Xe", true);
        setting(c, 62, 380, "Menu scale", "800 × 600 logical pixels", true);
    }

    private void setting(DrawContext c, int x, int y, String title, String detail, boolean enabled) {
        text(c, title, x, y, 10, TEXT, true);
        text(c, detail, x, y + 18, 9, MUTED, false);
        toggle(c, 704, y - 12, enabled);
    }

    private void stat(DrawContext c, int x, int y, int w, String label, String value, String detail, int color) {
        roundedPanel(c, x, y, w, 76, PANEL_ALT, LINE);
        text(c, label, x + 14, y + 21, 8, MUTED, true);
        text(c, value, x + 14, y + 48, 16, color, true);
        text(c, detail, x + 14, y + 65, 8, FAINT, false);
    }

    private void field(DrawContext c, int x, int y, String label, String value) {
        text(c, label, x, y, 8, MUTED, true);
        text(c, value, x + 180, y, 10, value.equals("UNAVAILABLE") ? FAINT : TEXT, true);
        c.fill(x, y + 14, x + 348, y + 15, LINE);
    }

    private void row(DrawContext c, int x, int y, String label, String value) {
        text(c, label, x, y, 9, MUTED, true);
        text(c, value, x + 190, y, 9, value.startsWith("INACTIVE") || value.equals("UNAVAILABLE") ? FAINT : TEXT, true);
    }

    private void toggle(DrawContext c, int x, int y, boolean enabled) {
        roundedPanel(c, x, y, 36, 18, enabled ? 0xFF8C2035 : 0xFF30222C, enabled ? RED : LINE);
        c.fill(enabled ? x + 20 : x + 4, y + 4, enabled ? x + 32 : x + 16, y + 14, enabled ? TEXT : MUTED);
    }

    private void button(DrawContext c, int x, int y, int w, int h, String label, int color) {
        roundedPanel(c, x, y, w, h, color, 0x66FFFFFF);
        text(c, label, x + 12, y + 20, 8, TEXT, true);
    }

    private void pill(DrawContext c, int x, int y, int w, int h, boolean active, boolean hover) {
        int fill = active ? 0xFF7E2035 : (hover ? 0xFF34202D : 0x66261A24);
        roundedPanel(c, x, y, w, h, fill, active ? RED : (hover ? 0xFF89516A : 0x0030202D));
    }

    private void roundedPanel(DrawContext c, int x, int y, int w, int h, int fill, int border) {
        c.fill(x + 6, y, x + w - 6, y + h, fill);
        c.fill(x, y + 6, x + w, y + h - 6, fill);
        if ((border >>> 24) != 0) {
            c.fill(x + 6, y, x + w - 6, y + 1, border);
            c.fill(x + 6, y + h - 1, x + w - 6, y + h, border);
            c.fill(x, y + 6, x + 1, y + h - 6, border);
            c.fill(x + w - 1, y + 6, x + w, y + h - 6, border);
        }
    }

    private void text(DrawContext c, String value, int x, int y, int size, int color, boolean bold) {
        c.drawTextWithShadow(textRenderer, Text.literal(value), x, y, color);
    }

    private String cooldown(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        return player == null ? "INACTIVE" : String.format(Locale.ROOT, "%.0f%%", player.getAttackCooldownProgress(0f) * 100f);
    }

    private String duration() {
        long seconds = (System.nanoTime() - openedAt) / 1_000_000_000L;
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    private int activeModuleCount() {
        int count = 0;
        for (boolean enabled : modules) if (enabled) count++;
        return count;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float scale = Math.min(width / (float) LOGICAL_W, height / (float) LOGICAL_H);
        int ox = Math.round((width - LOGICAL_W * scale) / 2f);
        int oy = Math.round((height - LOGICAL_H * scale) / 2f);
        int x = Math.round((float) (mouseX - ox) / scale);
        int y = Math.round((float) (mouseY - oy) / scale);
        if (y >= 72 && y <= 105) {
            int tabX = 36;
            for (int i = 0; i < TABS.length; i++) {
                int w = i == 3 ? 124 : (i == 4 ? 106 : 94);
                if (x >= tabX && x <= tabX + w) { targetTab = i; toast = TABS[i] + " selected"; return true; }
                tabX += w + 7;
            }
        }
        if (selectedTab == 1 && y >= 228 && y < 488 && (y - 228) % 52 < 42) {
            int index = (y - 228) / 52;
            if (index >= 0 && index < modules.length) { modules[index] = !modules[index]; toast = modules[index] ? "Module enabled" : "Module disabled"; return true; }
        }
        if (selectedTab == 2 && y >= 442 && y <= 486) { toast = "Private arena is ready when a checkpoint is available"; return true; }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused && !Character.isISOControl(chr)) { search += chr; return true; }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 259 && searchFocused && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        if (keyCode == 256) { close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() { return false; }
}
