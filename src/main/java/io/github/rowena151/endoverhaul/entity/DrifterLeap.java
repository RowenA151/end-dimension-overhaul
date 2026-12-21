package io.github.rowena151.endoverhaul.entity;

/**
 * The arithmetic of a ridden Void Drifter's charged leap, free of Minecraft types so it unit tests: how a held jump
 * scales the launch, and how high, how far and how long a launch flies.
 */
public final class DrifterLeap {
    private DrifterLeap() {}

    /**
     * The share of a leap's launch push kept a tick while it is in the air (its fall a tick is config, drifters.leapGravity).
     * The speed it was already going at when it left the tears is not dragged: a leap never slows it.
     */
    public static final double DRAG = 0.98;
    /** The share of its speed a Drifter just down from a leap keeps a tick while it skims on above its own top speed. */
    public static final double GLIDE_FRICTION = 0.97;

    /** Peak height and distance in blocks, and ticks in the air, of a leap that comes back down to where it left. */
    public record Arc(double height, double distance, int ticks) {}

    /** The share of the full launch a jump bar at {@code jumpPower} (0..100) gives: 0.4 for a tap, 1 for a full charge. */
    public static double charge(int jumpPower) {
        return 0.4 + 0.6 * Math.max(0, Math.min(jumpPower, 100)) / 100.0;
    }

    /** The next tick's upward and forward speed in the air, falling {@code gravity} a tick. */
    public static double[] fly(double up, double forward, double gravity) {
        return fly(up, forward, gravity, 0.0);
    }

    /**
     * As {@link #fly(double, double, double)}, for a leap taken at {@code carry} blocks a tick: the speed it had on the
     * tears is kept the whole way, and only the launch's own push on top of it fades.
     */
    public static double[] fly(double up, double forward, double gravity, double carry) {
        return new double[] {up - gravity, keep(forward, carry)};
    }

    /** One tick of air drag on a leap's sideways speed {@code v}: what is above {@code carry} fades, {@code carry} itself is kept. */
    public static double keep(double v, double carry) {
        return carry + (v - carry) * DRAG;
    }

    /** The flight of a launch at {@code up} and {@code forward} blocks a tick, over level tears, falling {@code gravity} a tick. */
    public static Arc arc(double up, double forward, double gravity) {
        return arc(up, forward, gravity, 0.0);
    }

    /** The flight of a launch at {@code up} and {@code forward} (on top of {@code carry}, the speed it left the tears at). */
    public static Arc arc(double up, double forward, double gravity, double carry) {
        forward += carry;
        double y = 0, x = 0, peak = 0;
        int ticks = 0;
        while (ticks < 2000) {
            double[] next = fly(up, forward, gravity, carry);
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

    /**
     * One tick of a glide with fins out (change plan 2026-12-20): forward at least {@code minSpeed}, sinking one block for
     * every {@code ratio} forward. Returns {forward speed, vertical speed}.
     */
    public static double[] glide(double forward, double minSpeed, double ratio) {
        double f = Math.max(forward, minSpeed);
        return new double[] {f, -f / Math.max(1.0, ratio)};
    }
}
