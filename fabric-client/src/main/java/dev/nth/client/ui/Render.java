package dev.nth.client.ui;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public final class Render {
    private static final MinecraftClient MC = MinecraftClient.getInstance();
    public static float globalAlpha = 1f;
    public static float viewScale = 1f, viewOffX = 0f, viewOffY = 0f;
    private static final Map<Long, Identifier> ROUND_CACHE = new HashMap<>();
    private static Identifier gradA, gradB;
    private static final Deque<int[]> SCISSORS = new ArrayDeque<>();

    private static Identifier roundTex(int w, int h, int r) {
        long key = ((long) w << 40) | ((long) h << 20) | r;
        Identifier id = ROUND_CACHE.get(key);
        if (id != null) return id;
        if (ROUND_CACHE.size() > 400) {
            for (Identifier old : ROUND_CACHE.values()) MC.getTextureManager().destroyTexture(old);
            ROUND_CACHE.clear();
        }
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, w, h, true);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            float cx = -1, cy = -1;
            if (x < r && y < r) { cx = r; cy = r; }
            else if (x >= w - r && y < r) { cx = w - r - 1; cy = r; }
            else if (x < r && y >= h - r) { cx = r; cy = h - r - 1; }
            else if (x >= w - r && y >= h - r) { cx = w - r - 1; cy = h - r - 1; }
            int a = 255;
            if (cx >= 0) {
                float d = (float) Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy));
                a = (int) (Math.max(0, Math.min(1, r - d + 0.5f)) * 255);
            }
            img.setColor(x, y, (a << 24) | 0xFFFFFF);
        }
        NativeImageBackedTexture tex = new NativeImageBackedTexture(img);
        tex.setFilter(true, false);
        id = MC.getTextureManager().registerDynamicTexture("nth_round_" + key, tex);
        ROUND_CACHE.put(key, id);
        return id;
    }
    public static void roundRect(DrawContext ctx, int x, int y, int w, int h, int r, int argb) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(1, Math.min(r, Math.min(w, h) / 2));
        int c = Anim.alpha(argb, globalAlpha);
        float a = ((c >>> 24) & 0xFF) / 255f;
        if (a <= 0.003f) return;
        RenderSystem.setShaderColor(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f, a);
        ctx.drawTexture(roundTex(w, h, r), x, y, 0f, 0f, w, h, w, h);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }
    public static void card(DrawContext ctx, int x, int y, int w, int h, int r, int fill, int border) {
        roundRect(ctx, x, y, w, h, r, border);
        roundRect(ctx, x + 1, y + 1, w - 2, h - 2, Math.max(1, r - 1), fill);
    }
    public static void circle(DrawContext ctx, int cx, int cy, int d, int argb) { roundRect(ctx, cx - d / 2, cy - d / 2, d, d, d / 2, argb); }

    private static Identifier gradient(String name, float gx, float gy, int br, int bg, int bb) {
        int w = Theme.W, h = Theme.H;
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, w, h, true);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            float t = Math.min(1f, (x / (float) w) * 0.55f + (y / (float) h) * 0.45f);
            float r = 12 + (br - 12) * t, g = 11 + (bg - 11) * t, b = 15 + (bb - 15) * t;
            float dx = x / (float) w - gx, dy = y / (float) h - gy;
            float glow = (float) Math.exp(-(dx * dx + dy * dy) / 0.08f) * 0.35f;
            r += 150 * glow; g += 25 * glow; b += 45 * glow;
            img.setColor(x, y, 0xFF000000 | (Math.min(255, (int) b) << 16) | (Math.min(255, (int) g) << 8) | Math.min(255, (int) r));
        }
        NativeImageBackedTexture tex = new NativeImageBackedTexture(img);
        tex.setFilter(true, false);
        return MC.getTextureManager().registerDynamicTexture(name, tex);
    }
    public static void panel(DrawContext ctx) {
        if (gradA == null) { gradA = gradient("nth_grad_a", 0.82f, 0.95f, 62, 12, 24); gradB = gradient("nth_grad_b", 0.15f, 0.05f, 40, 10, 30); }
        ctx.drawTexture(gradA, 1, 1, 0f, 0f, Theme.W - 2, Theme.H - 2, Theme.W, Theme.H);
        float pulse = 0.06f + 0.06f * (float) Math.sin(Util.getMeasuringTimeMs() / 2400.0);
        RenderSystem.setShaderColor(1f, 1f, 1f, pulse * globalAlpha);
        ctx.drawTexture(gradB, 1, 1, 0f, 0f, Theme.W - 2, Theme.H - 2, Theme.W, Theme.H);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    private static final int P_COUNT = 44;
    private static final float[] PX = new float[P_COUNT], PY = new float[P_COUNT], PS = new float[P_COUNT], PZ = new float[P_COUNT], PH = new float[P_COUNT];
    private static boolean pInit = false;
    public static void particles(DrawContext ctx) {
        if (!pInit) {
            Random rnd = new Random(7);
            for (int i = 0; i < P_COUNT; i++) { PX[i] = rnd.nextFloat() * Theme.W; PY[i] = rnd.nextFloat() * Theme.H; PS[i] = 4 + rnd.nextFloat() * 10; PZ[i] = rnd.nextFloat() < 0.7f ? 2 : 3; PH[i] = rnd.nextFloat() * 6.28f; }
            pInit = true;
        }
        long now = Util.getMeasuringTimeMs();
        for (int i = 0; i < P_COUNT; i++) {
            PY[i] -= PS[i] * Anim.dt;
            PX[i] += (float) Math.sin(now / 1700.0 + PH[i]) * 2.2f * Anim.dt;
            if (PY[i] < -4) { PY[i] = Theme.H + 2; PX[i] = (PX[i] + 137) % Theme.W; }
            float tw = 0.55f + 0.45f * (float) Math.sin(now / 900.0 + PH[i]);
            int a = (int) (26 * tw);
            int col = (i % 3 == 0) ? ((a << 24) | 0xFFFFFF) : ((a << 24) | (110 << 16) | (90 << 8) | 255);
            int s = (int) PZ[i];
            ctx.fill((int) PX[i], (int) PY[i], (int) PX[i] + s, (int) PY[i] + s, Anim.alpha(col, globalAlpha));
        }
    }

    public static void scissorPush(DrawContext ctx, int lx, int ly, int lw, int lh) {
        int x1 = Math.round(viewOffX + lx * viewScale), y1 = Math.round(viewOffY + ly * viewScale);
        int x2 = Math.round(viewOffX + (lx + lw) * viewScale), y2 = Math.round(viewOffY + (ly + lh) * viewScale);
        if (!SCISSORS.isEmpty()) { int[] p = SCISSORS.peek(); x1 = Math.max(x1, p[0]); y1 = Math.max(y1, p[1]); x2 = Math.min(x2, p[2]); y2 = Math.min(y2, p[3]); }
        SCISSORS.push(new int[]{x1, y1, x2, y2});
        ctx.enableScissor(x1, y1, Math.max(x1, x2), Math.max(y1, y2));
    }
    public static void scissorPop(DrawContext ctx) {
        if (!SCISSORS.isEmpty()) SCISSORS.pop();
        ctx.disableScissor();
        if (!SCISSORS.isEmpty()) { int[] p = SCISSORS.peek(); ctx.enableScissor(p[0], p[1], p[2], p[3]); }
    }
    public static void scissorClear(DrawContext ctx) { SCISSORS.clear(); ctx.disableScissor(); }

    public static void text(DrawContext ctx, String s, int x, int y, int color) { ctx.drawText(MC.textRenderer, s, x, y, Anim.alpha(color, globalAlpha), false); }
    public static void textC(DrawContext ctx, String s, int cx, int y, int color) { text(ctx, s, cx - MC.textRenderer.getWidth(s) / 2, y, color); }
    public static void textR(DrawContext ctx, String s, int rx, int y, int color) { text(ctx, s, rx - MC.textRenderer.getWidth(s), y, color); }
    public static void textScaled(DrawContext ctx, String s, int x, int y, float scale, int color) {
        ctx.getMatrices().push(); ctx.getMatrices().translate(x, y, 0); ctx.getMatrices().scale(scale, scale, 1f);
        ctx.drawText(MC.textRenderer, s, 0, 0, Anim.alpha(color, globalAlpha), false); ctx.getMatrices().pop();
    }
    public static String fit(String s, int maxW) {
        if (MC.textRenderer.getWidth(s) <= maxW) return s;
        while (s.length() > 1 && MC.textRenderer.getWidth(s + "..") > maxW) s = s.substring(0, s.length() - 1);
        return s + "..";
    }
    public static int width(String s) { return MC.textRenderer.getWidth(s); }
    public static int fontH() { return MC.textRenderer.fontHeight; }

    public static void icon(DrawContext ctx, String id, int cx, int cy, int color) {
        int c = Anim.alpha(color, globalAlpha);
        switch (id) {
            case "overview" -> { for (int[] o : new int[][]{{-5,-5},{1,-5},{-5,1},{1,1}}) ctx.fill(cx+o[0], cy+o[1], cx+o[0]+4, cy+o[1]+4, c); }
            case "modules" -> { for (int k = 0; k < 3; k++) { int y = cy-5+k*5; ctx.fill(cx-6, y, cx+6, y+1, c); int kx = cx-4+((k*5)%9); ctx.fill(kx, y-1, kx+3, y+2, c); } }
            case "hud" -> { ctx.fill(cx-6, cy-4, cx+6, cy-3, c); ctx.fill(cx-6, cy+3, cx+6, cy+4, c); ctx.fill(cx-6, cy-4, cx-5, cy+4, c); ctx.fill(cx+5, cy-4, cx+6, cy+4, c); ctx.fill(cx-2, cy-1, cx+2, cy+1, c); }
            case "settings" -> { circle(ctx, cx, cy, 9, c); circle(ctx, cx, cy, 5, 0xFF1A0D12); for (int a = 0; a < 6; a++) { double ang = a * Math.PI / 3; ctx.fill(cx+(int)(Math.cos(ang)*5)-1, cy+(int)(Math.sin(ang)*5)-1, cx+(int)(Math.cos(ang)*7)+1, cy+(int)(Math.sin(ang)*7)+1, c); } }
            case "sprint" -> { for (int k = 0; k < 3; k++) { int x = cx-6+k*4; ctx.fill(x, cy-4, x+2, cy-2, c); ctx.fill(x+2, cy-2, x+4, cy, c); ctx.fill(x, cy, x+2, cy+2, c); ctx.fill(x, cy+2, x+2, cy+4, c); } }
            case "togglesneak" -> { ctx.fill(cx-1, cy-6, cx+1, cy+2, c); ctx.fill(cx-4, cy, cx-2, cy+2, c); ctx.fill(cx+2, cy, cx+4, cy+2, c); ctx.fill(cx-2, cy+2, cx+2, cy+4, c); ctx.fill(cx-5, cy+5, cx+5, cy+6, c); }
            case "fullbright" -> { circle(ctx, cx, cy, 7, c); for (int a = 0; a < 8; a++) { double ang = a * Math.PI / 4; ctx.fill(cx+(int)(Math.cos(ang)*5), cy+(int)(Math.sin(ang)*5), cx+(int)(Math.cos(ang)*7)+1, cy+(int)(Math.sin(ang)*7)+1, c); } }
            case "zoom", "search" -> { circle(ctx, cx-1, cy-1, 9, c); circle(ctx, cx-1, cy-1, 5, 0xFF1A0D12); ctx.fill(cx+2, cy+2, cx+6, cy+4, c); }
            case "nohurtcam" -> { ctx.fill(cx-6, cy-3, cx+4, cy+4, c); ctx.fill(cx+4, cy-1, cx+6, cy+2, c); ctx.fill(cx-6, cy-5, cx-2, cy-3, c); ctx.fill(cx-7, cy+5, cx+7, cy+6, 0xFFE53853); }
            case "keystrokes" -> { ctx.fill(cx-2, cy-6, cx+2, cy-2, c); ctx.fill(cx-6, cy-1, cx-2, cy+3, c); ctx.fill(cx-1, cy-1, cx+3, cy+3, c); ctx.fill(cx+4, cy-1, cx+8, cy+3, c); ctx.fill(cx-4, cy+4, cx+6, cy+6, c); }
            case "cps" -> { roundRect(ctx, cx-4, cy-6, 8, 12, 4, c); ctx.fill(cx-1, cy-5, cx+1, cy-1, 0xFF1A0D12); ctx.fill(cx-7, cy-6, cx-5, cy-4, c); ctx.fill(cx+5, cy-6, cx+7, cy-4, c); }
            case "fps" -> { ctx.fill(cx-6, cy+2, cx-4, cy+5, c); ctx.fill(cx-2, cy-1, cx, cy+5, c); ctx.fill(cx+2, cy-4, cx+4, cy+5, c); ctx.fill(cx-6, cy+5, cx+6, cy+6, c); }
            case "coords" -> { ctx.fill(cx-6, cy, cx+6, cy+1, c); ctx.fill(cx, cy-6, cx+1, cy+6, c); circle(ctx, cx, cy, 5, c); }
            case "armor" -> { ctx.fill(cx-5, cy-5, cx+5, cy+1, c); ctx.fill(cx-5, cy+1, cx-2, cy+4, c); ctx.fill(cx+2, cy+1, cx+5, cy+4, c); ctx.fill(cx-2, cy+3, cx+2, cy+6, c); }
            case "potions" -> { ctx.fill(cx-2, cy-6, cx+2, cy-3, c); ctx.fill(cx-4, cy-3, cx+4, cy+5, c); ctx.fill(cx-4, cy+5, cx+4, cy+6, c); }
            case "ping" -> { ctx.fill(cx-6, cy+2, cx-4, cy+5, c); ctx.fill(cx-2, cy-1, cx, cy+5, c); ctx.fill(cx+2, cy-5, cx+4, cy+5, c); }
            case "chevron" -> { ctx.fill(cx-4, cy-2, cx-2, cy, c); ctx.fill(cx-2, cy, cx, cy+2, c); ctx.fill(cx, cy, cx+2, cy, c); ctx.fill(cx+2, cy-2, cx+4, cy, c); }
            case "folder" -> { ctx.fill(cx-6, cy-3, cx-1, cy-1, c); ctx.fill(cx-6, cy-1, cx+6, cy+5, c); }
            case "reset" -> { circle(ctx, cx, cy, 10, c); circle(ctx, cx, cy, 6, 0xFF1A0D12); ctx.fill(cx+2, cy-7, cx+7, cy-2, c); }
            case "key" -> { circle(ctx, cx-3, cy, 7, c); ctx.fill(cx, cy-1, cx+6, cy+1, c); ctx.fill(cx+4, cy+1, cx+6, cy+3, c); }
            case "check" -> { ctx.fill(cx-5, cy, cx-3, cy+2, c); ctx.fill(cx-3, cy+2, cx-1, cy+4, c); ctx.fill(cx-1, cy, cx+1, cy+2, c); ctx.fill(cx+1, cy-2, cx+3, cy, c); ctx.fill(cx+3, cy-4, cx+5, cy-2, c); }
            case "drag" -> { for (int k = 0; k < 3; k++) { ctx.fill(cx-4, cy-4+k*4, cx-2, cy-2+k*4, c); ctx.fill(cx+2, cy-4+k*4, cx+4, cy-2+k*4, c); } }
            default -> circle(ctx, cx, cy, 8, c);
        }
    }
    private Render() {}
}
