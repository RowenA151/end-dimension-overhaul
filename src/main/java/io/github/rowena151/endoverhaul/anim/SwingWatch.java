package io.github.rowena151.endoverhaul.anim;

/**
 * Watches one limb's angle from frame to frame and tells when it turns back from the far end of a swing: a foot that
 * has swung forward and comes down, a wing that has gone up and beats. Small wobbles don't count. Pure.
 */
public final class SwingWatch {
    private final float least, slack;
    private float low = Float.NaN, high;
    private boolean out = true;

    /** Counts swings of at least {@code least} degrees, a fifth of that back from the far end (so a wobble there isn't two). */
    public SwingWatch(float least) {
        this.least = least;
        this.slack = least * 0.2F;
    }

    /** Takes this frame's angle, larger further out; true once for each swing, as it turns back. */
    public boolean turned(float angle) {
        if (Float.isNaN(low)) {
            low = high = angle;
            return false;
        }
        if (out) {
            if (angle > high) high = angle;
            else if (high - angle > slack) {
                boolean swung = high - low >= least;
                out = false;
                low = angle;
                return swung;
            }
        } else if (angle < low) low = angle;
        else if (angle - low > slack) {
            out = true;
            high = angle;
        }
        return false;
    }
}
