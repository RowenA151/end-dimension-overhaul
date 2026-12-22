package io.github.rowena151.endoverhaul.weather;

/**
 * A Dragon Storm's wind near the ground, pure maths: it blows the way the deck overhead turns, in on a slight spiral to the
 * Eyrie, and comes in gusts that roll across the land with it, so dust downwind stirs a moment after dust upwind.
 */
public final class StormWind {
    private StormWind() {}

    /** Ticks from one gust to the next, and the blocks between two gusts' fronts. */
    static final double PERIOD = 150, REACH = 90;

    /** The unit direction {dx, dz} the wind blows at (x, z) from the domain's centre: inward, turned by {@code spiral} (sideways share). */
    public static double[] direction(double x, double z, double spiral) {
        double r = Math.hypot(x, z);
        if (r < 1.0E-6) return new double[] {1, 0};
        double dx = -x / r - spiral * z / r, dz = -z / r + spiral * x / r, len = Math.hypot(dx, dz);
        return new double[] {dx / len, dz / len};
    }

    /** 0..1: how hard it gusts at (x, z) from the domain's centre at {@code time}: a lull, a quick rise, a slower fall; no two alike. */
    public static double gust(double x, double z, double time) {
        // Fronts are rings round the Eyrie that shrink inward with the wind.
        double turns = time / PERIOD + Math.hypot(x, z) / REACH, n = Math.floor(turns), t = turns - n;
        double peak = 0.55 + 0.45 * (0.5 + 0.5 * Math.sin(n * 2.399963));
        double shape = t < 0.2 ? t / 0.2 : Math.max(0, 1 - (t - 0.2) / 0.55);
        return peak * shape * shape * (3 - 2 * shape);
    }
}
