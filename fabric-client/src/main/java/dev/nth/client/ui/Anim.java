package dev.nth.client.ui;
import dev.nth.client.NthClient;

public final class Anim {
    public static float dt = 0.016f;
    private static long lastNs = System.nanoTime();
    public static void tick() {
        long now = System.nanoTime();
        float raw = Math.min(0.1f, (now - lastNs) / 1e9f);
        lastNs = now;
        float speed = NthClient.get() != null ? NthClient.get().config().animSpeed : 1f;
        dt = raw * Math.max(0.25f, speed);
    }
    public static float easeOutCubic(float t) { t = Math.max(0, Math.min(1, t)); float u = 1 - t; return 1 - u * u * u; }
    public static float approach(float cur, float target, float tauMs) { return cur + (target - cur) * (1f - (float) Math.exp(-dt / (tauMs / 1000f))); }
    public static int lerpColor(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int aa = (a >>> 24) & 0xFF, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >>> 24) & 0xFF, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }
    public static int alpha(int argb, float mul) {
        int a = Math.max(0, Math.min(255, (int) (((argb >>> 24) & 0xFF) * mul)));
        return (a << 24) | (argb & 0xFFFFFF);
    }
    private Anim() {}
}
