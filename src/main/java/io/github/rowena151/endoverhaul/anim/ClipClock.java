package io.github.rowena151.endoverhaul.anim;

/**
 * How far into a clip a controller is when its play speed changes from frame to frame: it adds up
 * {@code speed * frame time} (GeckoLib's own controller scales the whole time since the clip began, so a changing speed
 * jumps the clip back and forth). Pure; used by {@link GaitController}.
 */
public final class ClipClock {
    private double clip;
    private double last = Double.NaN;

    /** The clip (re)starts at {@code tick}. */
    public void reset(double tick) {
        last = tick;
        clip = 0;
    }

    /** Moves on to {@code tick} at {@code speed} since the last call; returns ticks into the clip. */
    public double advance(double tick, double speed) {
        double d = Double.isNaN(last) ? 0 : Math.max(0, tick - last);
        last = tick;
        clip += d * speed;
        return clip;
    }

    public double ticks() {
        return clip;
    }

    /**
     * The play speed that brings a looping clip's phase to a clock's: {@code target} and the clip's own time in ticks,
     * both taken modulo {@code period}; it speeds up or slows down by at most {@code maxCorrection} (0..1) until they
     * agree.
     */
    public static float lockTo(double clipTicks, double target, double period, float gain, float maxCorrection) {
        double e = (target - clipTicks) % period;
        if (e > period / 2) e -= period;
        if (e < -period / 2) e += period;
        return 1 + (float) Math.max(-maxCorrection, Math.min(maxCorrection, e * gain));
    }
}
