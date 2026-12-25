package io.github.rowena151.endoverhaul.lattice;

/**
 * What the marker above the origin (docs/07) does about the one who looks: watched too long it goes, looked away from
 * it is back, and its gaze strays and then snaps to them. Free of Minecraft; one on each client, stepped every frame.
 */
public final class MarkerMind {
    /**
     * @param seen     seconds it bears being looked at before it goes
     * @param cone     degrees from its middle that count as looking at it, and {@code share} of its own radius on top
     * @param going    seconds it takes to go, {@code coming} to be back
     * @param every    seconds from one straying of its gaze to the next, {@code stray} how long that lasts (0: it never strays)
     */
    public record Rules(double seen, double cone, double share, double going, double coming, double every, double stray) {
        public static final Rules DEFAULT = new Rules(1.5, 9, 0.35, 0.7, 0.9, 11, 1.9);
    }

    /** How far aside a straying gaze is turned, across and up (1: as far as it goes), and the moment it takes to swing back. */
    private static final double ASIDE = 0.8, DOWN = -0.3, SNAP = 0.15;

    private double clock, seen, there, gazeX, gazeY;

    /** Longer than this between two frames (seconds), either way, and it begins anew. */
    private static final double ANEW = 2.0;

    /**
     * Seconds from one frame to the next by the game's clock (ticks); NaN: begin anew. The server sets a client's clock
     * back a little about once a second when it lags: that is no time at all, not a new beginning.
     */
    public static double between(double last, double now) {
        double seconds = (now - last) / 20.0;
        return Math.abs(seconds) < ANEW ? Math.max(0, seconds) : Double.NaN;
    }

    /** @param off degrees between where the traveller looks and its middle, {@code radius} its angular radius */
    public void step(double seconds, double off, double radius, Rules r) {
        if (seconds <= 0) return;
        clock += seconds;
        boolean looked = off < r.cone() + radius * r.share();
        // Glances add up, but are forgotten four times as fast.
        seen = looked ? Math.min(r.seen() * 2, seen + seconds) : Math.max(0, seen - seconds * 4);
        boolean gone = seen > r.seen() || looked && r.seen() <= 0;
        there = clamp(there + (gone ? -seconds / Math.max(1e-3, r.going()) : seconds / Math.max(1e-3, r.coming())));
        double at = r.every() > 0 ? clock % r.every() : r.stray() + SNAP;
        // Never while it is looked at: then it looks back.
        boolean strays = at < r.stray() && !looked, snaps = !strays && !looked && r.stray() > 0 && at < r.stray() + SNAP;
        gazeX = strays ? ASIDE : snaps ? ASIDE / 2 : 0;
        gazeY = strays ? DOWN : 0;
    }

    /** 0 gone .. 1 there. */
    public double there() { return there; }

    /** Where its gaze is turned, -1..1 (0, 0: at the traveller). */
    public double gazeX() { return gazeX; }

    public double gazeY() { return gazeY; }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }
}
