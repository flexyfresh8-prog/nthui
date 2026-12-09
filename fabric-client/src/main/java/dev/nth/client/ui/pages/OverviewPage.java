package dev.nth.client.ui.pages;
import dev.nth.client.NthClient;
import dev.nth.client.module.Module;
import dev.nth.client.telemetry.Telemetry;
import dev.nth.client.ui.Anim;
import dev.nth.client.ui.Page;
import dev.nth.client.ui.Render;
import dev.nth.client.ui.Theme;
import dev.nth.client.ui.Widgets;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

/** Compact live overview. Every number is measured; unavailable feeds show inactive states. */
public class OverviewPage extends Page {
    private final MinecraftClient mc = MinecraftClient.getInstance();
    private final Widgets.Toggle[] quick = new Widgets.Toggle[3];
    private final String[] quickIds = {"sprint", "fullbright", "keystrokes"};

    public OverviewPage() {
        for (int i = 0; i < 3; i++) {
            Module m = NthClient.get().modules().get(quickIds[i]);
            quick[i] = new Widgets.Toggle(m::isEnabled, m::setEnabled);
        }
    }

    private void stat(DrawContext ctx, int x, int y, int w, String label, String value, String chip, boolean live) {
        Render.card(ctx, x, y, w, 84, Theme.R_CARD, Theme.CARD, Theme.BORDER);
        Render.text(ctx, label, x + 16, y + 14, Theme.TEXT_FAINT);
        Render.textScaled(ctx, value, x + 16, y + 30, 2f, live ? Theme.TEXT : Theme.TEXT_FAINT);
        int cw = Render.width(chip) + 14;
        Render.roundRect(ctx, x + 16, y + 58, cw, 15, 7, live ? 0x1AE53853 : Theme.INACTIVE);
        Render.text(ctx, chip, x + 23, y + 62, live ? 0xE6FF8CA0 : Theme.TEXT_FAINT);
    }

    @Override
    public void render(DrawContext ctx, double mx, double my) {
        Telemetry t = NthClient.get().telemetry();
        boolean world = mc.world != null && mc.player != null;
        int cw = (752 - 36) / 4;
        stat(ctx, 24, 148, cw, "FPS", world ? String.valueOf(MinecraftClient.getCurrentFps()) : "--", world ? "LIVE" : "NO WORLD", world);
        float avg = t.avgFrameMs();
        stat(ctx, 24 + cw + 12, 148, cw, "FRAME TIME", avg > 0 ? String.format("%.1fms", avg) : "--", avg > 0 ? "LIVE" : "WAITING", avg > 0);
        int cps = t.cps(0);
        stat(ctx, 24 + 2 * (cw + 12), 148, cw, "CPS", String.valueOf(cps), cps > 0 ? "LIVE" : "IDLE", cps > 0);
        long active = NthClient.get().modules().activeCount();
        stat(ctx, 24 + 3 * (cw + 12), 148, cw, "MODULES", active + "/" + NthClient.get().modules().all().size(), "ACTIVE", true);

        Render.card(ctx, 24, 244, 360, 96, Theme.R_CARD, Theme.CARD, Theme.BORDER);
        Render.text(ctx, "SESSION", 40, 258, Theme.TEXT_FAINT);
        long s = t.sessionMs() / 1000;
        Render.textScaled(ctx, String.format("%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60), 40, 276, 1.8f, Theme.TEXT);
        Render.text(ctx, "MINECRAFT", 210, 260, Theme.TEXT_FAINT);
        Render.text(ctx, mc.getGameVersion(), 210, 274, 0xE6FFBEC8);
        Render.text(ctx, "JAVA", 210, 296, Theme.TEXT_FAINT);
        Render.text(ctx, Render.fit(System.getProperty("java.version", "?"), 150), 250, 296, Theme.TEXT_DIM);

        Render.card(ctx, 24, 352, 360, 90, Theme.R_CARD, Theme.CARD, Theme.BORDER);
        Render.text(ctx, "FRAME TIME", 40, 366, Theme.TEXT_FAINT);
        float last = t.lastFrameMs();
        Render.textScaled(ctx, last > 0 ? String.format("%.1f ms", last) : "--", 40, 384, 1.6f, Theme.TEXT);
        Render.text(ctx, "last 120 frames", 40, 414, Theme.TEXT_FAINT);
        float[] ring = t.frameRing(); int head = t.frameRingHead();
        for (int i = 0; i < 60; i++) {
            float v = ring[((head - 60 + i) % 120 + 120) % 120];
            if (v <= 0) continue;
            int bh = Math.max(2, Math.min(34, (int) (v / 33f * 34)));
            int col = v > 20 ? 0xFFE53853 : 0x99E53853;
            ctx.fill(190 + i * 3, 424 - bh, 192 + i * 3, 424, Anim.alpha(col, Render.globalAlpha));
        }
        ctx.fill(190, 425, 370, 426, 0x14FFFFFF);

        Render.card(ctx, 24, 454, 360, 102, Theme.R_CARD, Theme.CARD, Theme.BORDER);
        Render.text(ctx, "QUICK MODULES", 40, 468, Theme.TEXT_FAINT);
        for (int i = 0; i < 3; i++) {
            Module m = NthClient.get().modules().get(quickIds[i]);
            int yy = 486 + i * 22;
            Render.text(ctx, m.name, 40, yy + 5, Theme.TEXT_DIM);
            quick[i].x = 330; quick[i].y = yy;
            quick[i].render(ctx, mx, my);
        }

        Render.card(ctx, 396, 244, 380, 312, Theme.R_CARD, Theme.CARD, Theme.BORDER);
        Render.text(ctx, "LIVE STATUS", 412, 258, Theme.TEXT_FAINT);
        int y = 284;
        Render.text(ctx, "Attack cooldown", 412, y, Theme.TEXT_DIM);
        if (world) {
            float cd = mc.player.getAttackCooldownProgress(0f);
            Render.textR(ctx, String.format("%d%%", (int) (cd * 100)), 760, y, Theme.TEXT);
            Render.roundRect(ctx, 412, y + 14, 348, 5, 3, Theme.INACTIVE);
            Render.roundRect(ctx, 412, y + 14, Math.max(4, (int) (348 * cd)), 5, 3, cd >= 1f ? Theme.ACCENT_HI : Theme.ACCENT);
        } else Render.textR(ctx, "-- inactive", 760, y, Theme.TEXT_FAINT);
        y += 40;
        Render.text(ctx, "Ping", 412, y, Theme.TEXT_DIM);
        Integer ping = null;
        if (world && mc.getNetworkHandler() != null) {
            PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (e != null) ping = e.getLatency();
        }
        Render.textR(ctx, ping != null ? ping + " ms" : "-- singleplayer", 760, y, ping != null ? Theme.TEXT : Theme.TEXT_FAINT);
        y += 30;
        Runtime rt = Runtime.getRuntime();
        long used = (rt.totalMemory() - rt.freeMemory()) / 1048576, max = rt.maxMemory() / 1048576;
        Render.text(ctx, "Memory", 412, y, Theme.TEXT_DIM);
        Render.textR(ctx, used + " / " + max + " MB", 760, y, Theme.TEXT);
        Render.roundRect(ctx, 412, y + 14, 348, 5, 3, Theme.INACTIVE);
        Render.roundRect(ctx, 412, y + 14, Math.max(4, (int) (348 * (used / (float) max))), 5, 3, Theme.ACCENT);
        y += 40;
        Render.text(ctx, "Hunger", 412, y, Theme.TEXT_DIM);
        Render.textR(ctx, world ? mc.player.getHungerManager().getFoodLevel() + " / 20" : "-- inactive", 760, y, world ? Theme.TEXT : Theme.TEXT_FAINT);
        y += 30;
        Render.text(ctx, "Position", 412, y, Theme.TEXT_DIM);
        Render.textR(ctx, world ? String.format("%d, %d, %d", (int) mc.player.getX(), (int) mc.player.getY(), (int) mc.player.getZ()) : "-- inactive", 760, y, world ? Theme.TEXT : Theme.TEXT_FAINT);
        y += 30;
        Render.text(ctx, "Facing", 412, y, Theme.TEXT_DIM);
        Render.textR(ctx, world ? mc.player.getHorizontalFacing().getName() : "--", 760, y, world ? Theme.TEXT : Theme.TEXT_FAINT);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        for (Widgets.Toggle t : quick) if (t.click(mx, my, btn)) return true;
        return false;
    }
}
