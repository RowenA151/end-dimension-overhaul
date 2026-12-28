package io.github.rowena151.endoverhaul.skylife;

/**
 * Which way a flyer goes sideways and how fast (blocks a tick), eased over a moment so one turn of the head or one hitch
 * changes little; and what that means for the schools that come. Pure.
 */
public record Heading(double x, double z) {
    public static final Heading STILL = new Heading(0, 0);

    /** A flyer is on the move from this speed on (config {@code skySpawns.moving*}): {@code full} speed gets {@code tries} times the tries. */
    public record Params(double from, double full, double tries, double ahead, double spread, double near) {}

    /** After a tick that took the flyer (dx, dz); a jump past {@code jump} blocks (a teleport) starts anew. */
    public Heading step(double dx, double dz, double jump) {
        if (Math.hypot(dx, dz) > jump) return STILL;
        return new Heading(x + (dx - x) * EASE, z + (dz - z) * EASE);
    }

    private static final double EASE = 0.1;

    public double speed() {
        return Math.hypot(x, z);
    }

    public boolean moving(Params p) {
        return speed() >= p.from();
    }

    /** How many times as often a school is tried for as for one who hangs still: 1 up to {@code tries}. */
    public double tries(Params p) {
        double most = Math.max(1, p.tries());
        if (!moving(p)) return 1;
        return Math.min(most, 1 + (most - 1) * speed() / Math.max(1.0E-3, p.full()));
    }

    /** The bearing (radians, x = cos, z = sin) to try for a school, from two rolls 0..1: mostly ahead of one on the move, else anywhere. */
    public double bearing(Params p, double rollAhead, double roll) {
        if (!moving(p) || rollAhead >= p.ahead()) return roll * Math.PI * 2;
        return Math.atan2(z, x) + (roll * 2 - 1) * Math.toRadians(p.spread());
    }

    /** Whether a creature (dx, dz) off still counts as here: near, or not yet passed. For one who hangs still all do. */
    public boolean counts(Params p, double dx, double dz) {
        return !moving(p) || dx * dx + dz * dz <= p.near() * p.near() || dx * x + dz * z >= 0;
    }
}
