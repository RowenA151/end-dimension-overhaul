package io.github.rowena151.endoverhaul.entity;

/**
 * The arithmetic of a Vaulter's charged leap, free of Minecraft types so it unit tests: how a held jump becomes a
 * charge, how many spine nubs that lights, the launch speed that reaches a given height, and the flight of a leap that
 * glides down after its top. Vertical motion follows vanilla living-entity physics (move, then fall 0.08 and keep 98%).
 */
public final class VaulterLeap {
    private VaulterLeap() {}

    /** Vanilla: fall a tick, share of upward speed kept a tick, and a mob's own jump speed. */
    public static final double GRAVITY = 0.08, VERTICAL_DRAG = 0.98, NORMAL_JUMP = 0.42;

    /** Peak height and distance in blocks, and ticks in the air, of a leap over level ground. */
    public record Flight(double height, double distance, int ticks) {}

    /** The charge (0..1) after {@code ticks} of held jump, a full charge taking {@code full} ticks. */
    public static double charge(int ticks, int full) {
        if (full <= 0) return 1.0;
        return Math.max(0.0, Math.min(1.0, ticks / (double) full));
    }

    /** Spine nubs lit at {@code charge}, out of {@code nubs}: one by one as it builds, every one at a full charge. */
    public static int litNubs(double charge, int nubs) {
        if (charge >= 1.0) return nubs;
        return Math.max(0, Math.min(nubs, (int) Math.floor(charge * nubs)));
    }

    /** The highest point a launch at {@code up} blocks a tick reaches. */
    public static double height(double up) {
        double y = 0, peak = 0;
        for (int i = 0; i < 1000 && up > 0; i++) {
            y += up;
            peak = Math.max(peak, y);
            up = (up - GRAVITY) * VERTICAL_DRAG;
        }
        return peak;
    }

    /** The launch speed that reaches {@code height} blocks. */
    public static double launchFor(double height) {
        double lo = 0, hi = 8;
        for (int i = 0; i < 60; i++) {
            double mid = (lo + hi) / 2;
            if (height(mid) < height) lo = mid;
            else hi = mid;
        }
        return hi;
    }

    /** Launch speed for {@code charge}: a normal jump at a tap, {@code multiple} normal jumps high at a full charge. */
    public static double up(double charge, double multiple) {
        double c = Math.max(0.0, Math.min(1.0, charge));
        return launchFor(height(NORMAL_JUMP) * (1.0 + (Math.max(1.0, multiple) - 1.0) * c));
    }

    /** Forward speed for {@code charge}: a quarter of {@code full} at a tap, all of it at a full charge. */
    public static double forward(double charge, double full) {
        double c = Math.max(0.0, Math.min(1.0, charge));
        return full * (0.25 + 0.75 * c);
    }

    /** Vertical speed after the glide: past the top it falls no faster than {@code glide} blocks a tick. */
    public static double glide(double vy, double glide) {
        return Math.max(vy, -glide);
    }

    /**
     * One tick of steering a glide: the sideways speed turned a {@code share} of the way to the heading {@code yaw}
     * (radians), as fast as it was. Pointed straight back the way it came, it turns by its right.
     */
    public static double[] steer(double vx, double vz, double yaw, double share) {
        double speed = Math.hypot(vx, vz);
        if (speed < 1.0E-6 || share <= 0) return new double[] {vx, vz};
        double going = Math.atan2(-vx, vz), left = Math.IEEEremainder(yaw - going, 2 * Math.PI);
        double now = going + left * Math.min(1.0, share);
        return new double[] {-Math.sin(now) * speed, Math.cos(now) * speed};
    }

    /** The flight of a launch over level ground, its forward speed kept at {@code drag} a tick. */
    public static Flight flight(double up, double forward, double drag, double glide) {
        return flight(up, forward, drag, glide, 1.0);
    }

    /** {@link #flight} under {@code gravity} times normal gravity (a Drift field's low gravity). */
    public static Flight flight(double up, double forward, double drag, double glide, double gravity) {
        double y = 0, x = 0, peak = 0;
        int ticks = 0;
        while (ticks < 4000) {
            if (up < 0 && y + up <= 0) break;
            y += up;
            x += forward;
            peak = Math.max(peak, y);
            up = glide((up - GRAVITY * gravity) * VERTICAL_DRAG, glide);
            forward *= drag;
            ticks++;
        }
        return new Flight(peak, x, ticks);
    }
}
