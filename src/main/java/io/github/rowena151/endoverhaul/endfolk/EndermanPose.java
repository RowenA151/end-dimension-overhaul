package io.github.rowena151.endoverhaul.endfolk;

import io.github.rowena151.endoverhaul.endfolk.Gestures.Gesture;

/**
 * An Enderman's gesture at a moment, as angles laid over the pose its model is in. Pure.
 *
 * @param lean   radians its body leans forward from the waist (back if negative)
 * @param nod    radians its head tips down beyond its look
 * @param arm    radians its arms are turned up (0 hanging, -pi straight up), as far as {@code hold} says
 * @param hold   0..1: how far its arms leave the model's own pose for {@code arm}
 * @param spread radians its arms are turned out to the side while they hang, and so in over its head
 */
public record EndermanPose(float lean, float nod, float arm, float hold, float spread) {
    public static final EndermanPose NONE = new EndermanPose(0, 0, 0, 0, 0);
    /** Of the wind-up: down to the ground by here, the block is out by here, and it is over the head by here. */
    public static final float DOWN = 0.3F, OUT = 0.42F, UP = 0.75F;
    private static final float OVER = -2.85F, BACK = -0.2F;

    private static float ease(float x) {
        float t = Math.max(0, Math.min(1, x));
        return t * t * (3 - 2 * t);
    }

    private static float mix(float t, float a, float b) {
        return a + (b - a) * t;
    }

    /** {@code t} ticks into {@code g}, which goes on for {@code total}. */
    public static EndermanPose at(Gesture g, float t, int total) {
        float p = t / Math.max(1, total);
        return switch (g) {
            case TEAR -> {
                float down = ease(p / DOWN), up = ease((p - OUT) / (UP - OUT));
                // it heaves twice at the block before it comes out
                float heave = p > DOWN && p < OUT ? (float) Math.abs(Math.sin((p - DOWN) / (OUT - DOWN) * Math.PI * 2)) * 0.12F : 0;
                float strain = p > UP ? (float) Math.sin(t * 2.6) * 0.035F : 0;
                yield new EndermanPose(mix(up, 1.15F * down, BACK) - heave, 0.35F * down * (1 - up), mix(up, -0.25F, OVER) + strain, down, 0.06F * down);
            }
            case LIFT -> {
                float up = ease(p / 0.55F);
                float strain = p > 0.6F ? (float) Math.sin(t * 2.6) * 0.035F : 0;
                yield new EndermanPose(BACK * up, 0, mix(up, -0.5F, OVER) + strain, ease(p / 0.15F), 0.06F);
            }
            case THROW -> {
                float over = ease(t / 3.5F), back = ease((t - 5) / Math.max(1, total - 5));
                yield new EndermanPose(mix(over, BACK, 0.6F) * (1 - back), 0.1F * over * (1 - back), mix(over, OVER, -0.7F), 1 - back, 0.06F);
            }
            case BOW -> {
                float d = ease(t / 10) * (1 - ease((t - (total - 10)) / 10));
                yield new EndermanPose(0.8F * d, 0.45F * d, -0.1F, d, -0.08F * d);
            }
            case COWER -> {
                float d = ease(t / 8) * (1 - ease((t - (total - 8)) / 8)), shiver = (float) Math.sin(t * 2.3) * 0.02F * d;
                yield new EndermanPose(1.12F * d + shiver, 0.5F * d, -0.3F + shiver, d, -0.1F * d);
            }
            case GIVE -> {
                float d = ease(t / 6) * (1 - ease((t - (total - 7)) / 7));
                yield new EndermanPose(0.35F * d, 0.15F * d, -1.15F, d, -0.06F);
            }
            case CRADLE -> {
                float down = ease(t / BENT) - ease((t - GRIP) / RISE) + ease((t - (total - GRIP - RISE)) / RISE) - ease((t - (total - BENT)) / BENT);
                float hold = ease(t / 10) * (1 - ease((t - (total - 10)) / 10));
                yield new EndermanPose(1.15F * down, mix(down, 0.45F, 0.3F) * hold, mix(down, -1.2F, -0.25F), hold, 0);
            }
            case STROKE -> {
                float d = ease(t / 10) * (1 - ease((t - (total - 10)) / 10));
                yield new EndermanPose(0.4F * d, 0.35F * d, -0.8F + 0.14F * (float) Math.sin(t * 0.22), d, 0);
            }
            default -> NONE;
        };
    }

    /** Of taking a small creature up and setting it down again, in ticks: its hands are at the ground by {@code BENT}, close until {@code GRIP}, and are up {@code RISE} later. */
    public static final int BENT = 14, GRIP = 20, RISE = 18;

    // ---- its hands ----

    /** Model pixels: its waist and its shoulders' height (y grows downward), and an arm's length to what it holds. */
    private static final float WAIST = -2, SHOULDER = -12, REACH = 28;

    /** Where what it carries is, against where vanilla draws it, in model pixels {down, back}. */
    public float[] shift() {
        float rest = -0.5F, turn = mix(hold, rest, arm);
        float y = WAIST + (SHOULDER - WAIST) * (float) Math.cos(lean), z = (SHOULDER - WAIST) * (float) Math.sin(lean);
        return new float[] {y + REACH * (float) Math.cos(turn) - (SHOULDER + REACH * (float) Math.cos(rest)), z + REACH * (float) Math.sin(turn) - REACH * (float) Math.sin(rest)};
    }

    /** Where its hands are in the world, in blocks: {before its middle, over its feet}. */
    public float[] hands() {
        float y = WAIST + (SHOULDER - WAIST) * (float) Math.cos(lean) + REACH * (float) Math.cos(arm), z = (SHOULDER - WAIST) * (float) Math.sin(lean) + REACH * (float) Math.sin(arm);
        return new float[] {-z / 16, (24 - y) / 16};
    }

    /** {@code y}, {@code z} (model pixels) turned about its waist as it leans: {y, z}. */
    public float[] leaned(float y, float z) {
        float c = (float) Math.cos(lean), s = (float) Math.sin(lean), up = y - WAIST;
        return new float[] {WAIST + up * c - z * s, up * s + z * c};
    }
}
