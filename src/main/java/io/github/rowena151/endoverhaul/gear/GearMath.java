package io.github.rowena151.endoverhaul.gear;

/** The sums behind the chains and the rebound, free of Minecraft types. */
public final class GearMath {
    private GearMath() {}

    /** What an arrow keeps of its speed each tick. */
    private static final double DRAG = 0.99;

    /** How long the chain is after another tick of winding in from {@code length} to {@code slack}. */
    public static double wind(double length, double slack, double perTick) {
        return Math.max(slack, length - perTick);
    }

    /**
     * How far a leashed body at (dx, dy, dz) from its stake must be moved to be back on a chain of {@code length}, at most
     * {@code most} blocks: null while the chain hangs slack.
     */
    public static double[] pull(double dx, double dy, double dz, double length, double most) {
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d <= length || d < 1.0E-6) return null;
        double k = -Math.min(most, d - length) / d;
        return new double[] {dx * k, dy * k, dz * k};
    }

    /** {@code v} without the part of it that runs away from the stake, which lies back along {@code out} (a unit vector). */
    public static double[] noFurther(double[] v, double[] out) {
        double away = v[0] * out[0] + v[1] * out[1] + v[2] * out[2];
        if (away <= 0) return v;
        return new double[] {v[0] - out[0] * away, v[1] - out[1] * away, v[2] - out[2] * away};
    }

    /** Whether a shield last up at tick {@code up} has been down for {@code rest} ticks by {@code now}, not counting either. */
    public static boolean rested(long up, long now, int rest) {
        return now - up > rest;
    }

    /** Whether a shot is met in time: the shield has been going up for {@code raised} ticks, of {@code window}. */
    public static boolean inTime(int raised, int window) {
        return raised >= 0 && raised <= window;
    }

    /**
     * Which way a shot of {@code speed} that drops {@code gravity} a tick, and slows as an arrow does, must leave to come down
     * on (dx, dy, dz): its whole velocity.
     */
    public static double[] lob(double dx, double dy, double dz, double speed, double gravity) {
        double flat = Math.sqrt(dx * dx + dz * dz), up = dy, n = Math.sqrt(flat * flat + up * up);
        for (int i = 0; i < 4 && n > 1.0E-6; i++) { // aiming higher takes longer, which takes aiming higher
            double slowed = Math.min(0.9, n * (1 - DRAG) / speed), t = Math.log(1 - slowed) / Math.log(DRAG);
            up = dy + 0.5 * gravity * t * t;
            n = Math.sqrt(flat * flat + up * up);
        }
        if (n < 1.0E-6) return new double[] {0, speed, 0};
        return new double[] {dx / n * speed, up / n * speed, dz / n * speed};
    }
}
