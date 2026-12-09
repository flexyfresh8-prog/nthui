package dev.nth.client.telemetry;
import net.minecraft.util.Util;

public class Telemetry {
    private final long sessionStart = Util.getMeasuringTimeMs();
    private final float[] frameTimes = new float[120];
    private int frameIdx = 0;
    private final long[] leftClicks = new long[128], rightClicks = new long[128];
    private int leftIdx = 0, rightIdx = 0;
    public void frame(float ms) { if (ms > 0 && ms < 1000) frameTimes[frameIdx++ % 120] = ms; }
    public float lastFrameMs() { return frameTimes[((frameIdx - 1) % 120 + 120) % 120]; }
    public float avgFrameMs() { float s = 0; int n = 0; for (float f : frameTimes) if (f > 0) { s += f; n++; } return n == 0 ? 0 : s / n; }
    public float[] frameRing() { return frameTimes; }
    public int frameRingHead() { return frameIdx; }
    public void click(int button) {
        long now = Util.getMeasuringTimeMs();
        if (button == 0) leftClicks[leftIdx++ % 128] = now; else if (button == 1) rightClicks[rightIdx++ % 128] = now;
    }
    public int cps(int button) {
        long now = Util.getMeasuringTimeMs(); long[] arr = button == 0 ? leftClicks : rightClicks; int n = 0;
        for (long t : arr) if (t > 0 && now - t <= 1000) n++;
        return n;
    }
    public long sessionMs() { return Util.getMeasuringTimeMs() - sessionStart; }
}
