package io.github.rowena151.endoverhaul.dragon;

/** How fast a dragon egg pulses for a dragon some distance away. Pure, so it unit tests. */
public final class EggPulse {
    private EggPulse() {}

    /**
     * Ticks between pulses: {@code fastest} within {@code near} blocks, {@code slowest} beyond {@code far}, sliding
     * linearly between. A negative distance means no living dragon: no pulse (-1).
     */
    public static int interval(double distance, int near, int far, int fastest, int slowest) {
        if (distance < 0) return -1;
        if (distance <= near) return fastest;
        if (distance >= far) return slowest;
        double t = (distance - near) / (double) (far - near);
        return (int) Math.round(fastest + t * (slowest - fastest));
    }
}
