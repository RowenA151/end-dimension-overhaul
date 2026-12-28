package io.github.rowena151.endoverhaul.anim;

/**
 * Pure maths for how a Chain Post moves (no Minecraft types): four iron jaws over a heart crystal. One of these belongs
 * to each post on the client.
 *
 * <p>At rest the jaws are shut and only breathe, the crystal's light in the gaps. A player close by ({@code near}) makes
 * them part one after another and turn after them. A flier within reach ({@code strain}) makes them throw themselves wide
 * and the crystal rise on its chain, gold. While the post's chain holds somebody ({@code hauling}) they are clenched on it.
 *
 * <p>Everything here is added up a step at a time. Never multiply the world's time by a speed that changes: in a world a
 * few minutes old that throws every angle somewhere else each frame (Rowen, 2026-12-28: "they like bug out a ton").
 *
 * <p>Angles are radians from upright, outward; heights are pixels over the block's floor.
 */
public final class ChainPostMotion {
    public static final int JAWS = 4;
    /** Where the crystal hangs with the jaws shut, and with them thrown open. */
    public static final float HEART_REST = 13.2F, HEART_UP = 24F;
    /** The lean of a jaw's lower half and of its upper half on top of that: shut, and wide open. */
    static final float LOWER_SHUT = 0.14F, LOWER_OPEN = 1.02F, UPPER_SHUT = -0.86F, UPPER_OPEN = 0.16F;
    private static final float TAU = (float) (2 * Math.PI), STEP = 1F / 60F, LONGEST = 0.25F;

    /** How each jaw stands now. */
    public final float[] lower = new float[JAWS], upper = new float[JAWS];
    /** Which way the crown faces (0 is +z), how high the crystal hangs, how far it and the glass round it have turned. */
    public float yaw, heart = HEART_REST, spin, glass;
    /** 0..1: how lit the crystal is, how gold everything is, how near a player is, how hard the post strains. */
    public float beat, gold, near, strain;

    private final float[] open = new float[JAWS], lowerV = new float[JAWS], upperV = new float[JAWS];
    private float heartV, heartAt = HEART_REST, pulse, breath, drift, bob, shake, kick;
    private boolean fired;

    /** @param phase where in its breath and beat it starts (radians), so that a stand of posts isn't in step */
    public ChainPostMotion(float phase) {
        breath = bob = shake = phase;
        drift = phase * 0.7F;
        pulse = phase / TAU;
        yaw = phase;
        spin = glass = phase;
        for (int i = 0; i < JAWS; i++) {
            lower[i] = LOWER_SHUT;
            upper[i] = UPPER_SHUT;
        }
    }

    /**
     * Moves on by {@code dt} seconds.
     *
     * @param sway     strength of what it does at rest (1 = default, 0 = still)
     * @param nearTo   0..1, how close a player is
     * @param strainTo 0..1, whether there is a flier to catch
     * @param shot     whether its chain is out, and {@code hauling} whether that chain holds somebody
     * @param toward   the direction of whoever it minds (0 is +z, a quarter turn is +x); NaN for nobody: it stays as it faces
     */
    public void advance(float dt, float sway, float nearTo, float strainTo, boolean shot, boolean hauling, float toward) {
        if (!(dt > 0)) return;
        dt = Math.min(dt, LONGEST);
        int steps = Math.max(1, (int) Math.ceil(dt / STEP - 1E-3));
        for (int i = 0; i < steps; i++) step(dt / steps, sway, nearTo, strainTo, shot, hauling, toward);
    }

    private void step(float dt, float sway, float nearTo, float strainTo, boolean shot, boolean hauling, float toward) {
        near += (nearTo - near) * ease(dt, 3.5F);
        strain += (strainTo - strain) * ease(dt, strainTo > strain ? 7F : 3F);
        gold += (strain - gold) * ease(dt, 7F);
        float mind = Math.max(near, strain);
        breath = wrap(breath + dt * 1.2F);
        bob = wrap(bob + dt * 1.3F);
        drift = wrap(drift + dt * 0.3F);
        shake = wrap(shake + dt * (hauling ? 24F : 38F));
        pulse += dt * (0.42F + 0.35F * near + 1.1F * strain);
        pulse -= (float) Math.floor(pulse);
        float turning = dt * (0.5F + near + 5F * strain);
        spin = wrap(spin + turning);
        glass = wrap(glass - 0.7F * turning); // the other way: its own angle, or it would snap whenever the spin comes round
        beat = Math.max(bump(pulse, 0.12F), Math.max(0.7F * bump(pulse, 0.32F), 0.85F * strain));
        float turn = Float.isNaN(toward) ? 0F : toward - yaw;
        turn -= Math.round(turn / TAU) * TAU;
        yaw = wrap(yaw + turn * ease(dt, 6F * mind) + (1F - mind) * sway * 0.012F * (float) Math.cos(drift) * dt);

        if (shot && !fired) kick = 1F;
        fired = shot;
        kick *= (float) Math.exp(-dt * 6F);
        float idle = sway * (0.035F + 0.035F * (float) Math.sin(breath) + 0.05F * beat * (1F - strain));
        float want = strainTo > 0 && !hauling ? 1F : 0.42F * near;
        for (int i = 0; i < JAWS; i++) {
            // one after another: each a little slower off the mark than the last
            float pace = (strainTo > 0 ? 9F : 2.4F) * (1F - 0.12F * i);
            open[i] += Math.max(-dt * 7F, Math.min(dt * pace, want - open[i]));
            float o = open[i], a, b;
            if (hauling) { // clenched on the chain, which jerks them
                a = 0.16F + 0.12F * (float) Math.sin(shake + i);
                b = -0.62F;
            } else {
                float tremble = 0.035F * strain * (float) Math.sin(shake + i * 2);
                a = mix(LOWER_SHUT, LOWER_OPEN, o) + idle * (1F - o) + tremble - 0.25F * kick;
                b = mix(UPPER_SHUT, UPPER_OPEN, o) - idle + tremble * 2F + 0.5F * kick;
            }
            lowerV[i] += ((a - lower[i]) * 90F - lowerV[i] * 9F) * dt;
            lower[i] += lowerV[i] * dt;
            upperV[i] += ((b - upper[i]) * 90F - upperV[i] * 8F) * dt;
            upper[i] += upperV[i] * dt;
        }
        float up = strainTo > 0 && !hauling ? HEART_UP : HEART_REST + 2F * near;
        heartV += ((up - heartAt) * 70F - heartV * 9F) * dt;
        heartAt += heartV * dt;
        heart = heartAt + sway * 0.4F * (float) Math.sin(bob);
    }

    private static float mix(float a, float b, float k) {
        return a + (b - a) * k;
    }

    /** The share of the way to go in {@code dt} at {@code rate}. */
    private static float ease(float dt, float rate) {
        return 1F - (float) Math.exp(-dt * rate);
    }

    private static float wrap(float angle) {
        return angle >= TAU ? angle - TAU : angle < 0 ? angle + TAU : angle;
    }

    private static float bump(float x, float at) {
        float z = (x - at) / 0.07F;
        return (float) Math.exp(-z * z);
    }

    /** A stable per-post phase (radians) from its block position. */
    public static float phaseOf(int x, int y, int z) {
        long h = x * 3129871L ^ z * 116129781L ^ y * 42317861L;
        h = h * h * 42317861L + h * 11L;
        return ((h >> 16) & 0xFFFF) / 65536F * TAU;
    }
}
