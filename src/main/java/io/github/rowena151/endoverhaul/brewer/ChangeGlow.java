package io.github.rowena151.endoverhaul.brewer;

/**
 * The light in a Brewer or an Ingestor as it changes into the other, timed to the clips (scripts/models/end_brewer_anims.py
 * swell_up and shrunk_out, ingestor_anims.py shrink_down and grow_out). {@code lit}: how far its brew shines, 0 to 1, each
 * swell or heave a flare; {@code flash}: how white the whole of it goes, over the moment one model is swapped for the other.
 * Both start and end a change at 0 and are the same on either side of the swap. Pure maths: times are seconds into a clip.
 */
public final class ChangeGlow {
    private ChangeGlow() {}

    /** How long swell_up and shrink_down run. */
    static final float SWELL = 2.4F, SHRINK = 3.0F;
    /** When the Brewer swells, and when the Ingestor heaves its breath out. */
    private static final float[] SWELLS = {0.66F, 1.08F, 1.56F}, HEAVES = {0.6F, 1.0F, 1.4F};

    /** Growing: each swell lights it further and lets it back less; then it holds its breath and comes up to full. */
    public static float swellLit(float t) {
        float lit = 0.25F * ramp(0.4F, 0.66F, t) + 0.15F * ramp(1.0F, 1.2F, t) + 0.15F * ramp(1.5F, 1.7F, t);
        for (int i = 0; i < SWELLS.length; i++) lit += (0.2F + 0.05F * i) * bump(SWELLS[i], t);
        return Math.min(1, Math.max(lit, ramp(1.95F, SWELL - 0.05F, t)));
    }

    /** The Ingestor out of the burst: it fades as the jelly stops ringing. */
    public static float grownLit(float t) {
        return 1 - ramp(0.2F, 1.6F, t);
    }

    /** Shrinking: a flare goes out with each heave of breath, then what is left is wrung bright. */
    public static float shrinkLit(float t) {
        float lit = ramp(2.3F, SHRINK - 0.05F, t);
        for (float h : HEAVES) lit = Math.max(lit, 0.7F * bump(h + 0.05F, t));
        return lit;
    }

    /** The Brewer out of the bundle. */
    public static float shrunkLit(float t) {
        return 1 - ramp(0.25F, 1.0F, t);
    }

    /** Before the swap, {@code end} being the leaving clip's length. */
    public static float flashIn(float t, float end) {
        float k = ramp(end - 0.3F, end, t);
        return k * k;
    }

    /** After the swap. */
    public static float flashOut(float t) {
        return 1 - ramp(0.05F, 0.4F, t);
    }

    private static float bump(float at, float t) {
        return ramp(at - 0.1F, at + 0.04F, t) * (1 - ramp(at + 0.12F, at + 0.34F, t));
    }

    /** 0 up to {@code a}, 1 from {@code b}, smooth between. */
    private static float ramp(float a, float b, float t) {
        float k = Math.max(0, Math.min(1, (t - a) / (b - a)));
        return k * k * (3 - 2 * k);
    }
}
