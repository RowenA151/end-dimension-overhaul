package io.github.rowena151.endoverhaul.entity;

/**
 * The arithmetic of a ridden Void Drifter's charged leap, free of Minecraft types so it unit tests: how a held jump
 * scales the launch, and how high, how far and how long a launch flies.
 */
public final class DrifterLeap {
    private DrifterLeap() {}

    /** The share of sideways speed kept a tick while a leap is in the air (its fall a tick is config, drifters.leapGravity). */
    public static final double DRAG = 0.98;

    /** Peak height and distance in blocks, and ticks in the air, of a leap that comes back down to where it left. */
    public record Arc(double height, double distance, int ticks) {}

    /** The share of the full launch a jump bar at {@code jumpPower} (0..100) gives: 0.4 for a tap, 1 for a full charge. */
    public static double charge(int jumpPower) {
        return 0.4 + 0.6 * Math.max(0, Math.min(jumpPower, 100)) / 100.0;
    }

    /** The next tick's upward and forward speed in the air, falling {@code gravity} a tick. */
    public static double[] fly(double up, double forward, double gravity) {
        return new double[] {up - gravity, forward * DRAG};
    }

    /** The flight of a launch at {@code up} and {@code forward} blocks a tick, over level tears, falling {@code gravity} a tick. */
    public static Arc arc(double up, double forward, double gravity) {
        double y = 0, x = 0, peak = 0;
        int ticks = 0;
        while (ticks < 2000) {
            double[] next = fly(up, forward, gravity);
            up = next[0];
            forward = next[1];
            if (up < 0 && y + up <= 0) break; // back on the tears
            y += up;
            x += forward;
            peak = Math.max(peak, y);
            ticks++;
        }
        return new Arc(peak, x, ticks);
    }
}
