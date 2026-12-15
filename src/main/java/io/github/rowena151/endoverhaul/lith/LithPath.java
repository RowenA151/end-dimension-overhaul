package io.github.rowena151.endoverhaul.lith;

/**
 * Where a Lith is on its lane at a given time: pure maths, no Minecraft types. A lane runs from end A to end B and
 * back; the Lith waits {@code pause} ticks at each end and crosses at {@code speed} blocks a tick. Its position is a
 * function of the lane's own clock (game time minus the ticks it was held), so it is where it should be even after
 * its chunks were unloaded.
 */
public final class LithPath {
    private LithPath() {}

    /** Which end it is docked at, or none while crossing. */
    public enum Dock { A, B, NONE }

    /**
     * @param along    0 at end A, 1 at end B
     * @param dock     the end it waits at, or NONE
     * @param towardB  true while crossing (or about to cross) from A to B
     */
    public record At(double along, Dock dock, boolean towardB) {}

    /** Ticks for one crossing. */
    public static long crossTicks(double length, double speed) {
        return Math.max(1, (long) Math.ceil(length / Math.max(1e-6, speed)));
    }

    /** One full round trip: wait at A, cross, wait at B, cross back. */
    public static long period(double length, double speed, long pause) {
        return 2 * (crossTicks(length, speed) + Math.max(0, pause));
    }

    public static At at(double length, double speed, long pause, long clock) {
        long cross = crossTicks(length, speed), p = Math.max(0, pause), per = 2 * (cross + p);
        long t = Math.floorMod(clock, per);
        if (t < p) return new At(0, Dock.A, true);
        t -= p;
        if (t < cross) return new At((double) t / cross, Dock.NONE, true);
        t -= cross;
        if (t < p) return new At(1, Dock.B, false);
        t -= p;
        return new At(1 - (double) t / cross, Dock.NONE, false);
    }

    /**
     * The clock value at which a Lith at {@code along} heading {@code towardB} would be: used when a lane is redrawn so
     * the Lith carries on from where it is instead of jumping.
     */
    public static long clockFor(double length, double speed, long pause, double along, boolean towardB) {
        long cross = crossTicks(length, speed), p = Math.max(0, pause);
        double a = Math.min(1, Math.max(0, along));
        return towardB ? p + Math.round(a * cross) : 2 * p + cross + Math.round((1 - a) * cross);
    }

    /** Fraction of the way to end B's dock for {@code along}, for the nearer-end choice of a dying Lith. */
    public static Dock nearer(double along) {
        return along < 0.5 ? Dock.A : Dock.B;
    }
}
