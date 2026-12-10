package dev.nth.client.anim;
/** Frame-rate-independent, interruptible damped spring. Retargeting keeps velocity so rapid
 *  interaction transitions naturally instead of snapping. Sub-stepped semi-implicit Euler. */
public class Spring {
    public float value, velocity, target;
    public float stiffness, damping;
    public Spring(float initial, float stiffness, float damping) {
        this.value = initial; this.target = initial; this.stiffness = stiffness; this.damping = damping;
    }
    public static Spring smooth(float initial) { return new Spring(initial, 180f, 26f); }   // ~critically damped
    public static Spring snappy(float initial) { return new Spring(initial, 320f, 34f); }
    public static Spring gentle(float initial) { return new Spring(initial, 120f, 22f); }
    public Spring target(float t) { this.target = t; return this; }
    public void snap(float v) { value = v; velocity = 0; target = v; }
    public float update(float dt) {
        dt = Math.min(Math.max(dt, 0f), 0.05f);
        int steps = Math.max(1, (int) Math.ceil(dt / 0.008f));
        float h = dt / steps;
        for (int i = 0; i < steps; i++) {
            float force = (target - value) * stiffness - velocity * damping;
            velocity += force * h;
            value += velocity * h;
        }
        return value;
    }
    public boolean settled() { return Math.abs(target - value) < 0.001f && Math.abs(velocity) < 0.01f; }
}
