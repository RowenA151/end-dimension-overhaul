package io.github.rowena151.endoverhaul.anim.life;

/**
 * A damped spring in one dimension: the value chases a target with some lag and, if under-damped, a little overshoot.
 * The life layer's secondary motion is built from these. Pure maths (no Minecraft types).
 */
public final class Spring {
    public float value, velocity;

    /**
     * Steps toward {@code target} by {@code dt} seconds. {@code freq} is the natural frequency in Hz (how quickly it
     * follows), {@code damping} the damping ratio (1 settles without overshoot, below 1 overshoots and wobbles).
     * Integrated in small sub-steps so a long frame stays stable.
     */
    public float step(float target, float dt, float freq, float damping) {
        if (dt <= 0) return value;
        float w = (float) (2 * Math.PI * Math.max(0.01F, freq));
        int n = Math.max(1, (int) Math.ceil(dt / 0.01F));
        float h = dt / n;
        for (int i = 0; i < n; i++) {
            float a = w * w * (target - value) - 2 * damping * w * velocity;
            velocity += a * h; // semi-implicit Euler: stable for these stiffnesses at 10 ms steps
            value += velocity * h;
        }
        if (!Float.isFinite(value) || !Float.isFinite(velocity)) {
            value = target;
            velocity = 0;
        }
        return value;
    }

    public void reset(float v) {
        value = v;
        velocity = 0;
    }
}
