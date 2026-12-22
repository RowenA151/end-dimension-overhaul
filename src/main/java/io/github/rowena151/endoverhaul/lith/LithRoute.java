package io.github.rowena151.endoverhaul.lith;

import java.util.List;

/**
 * A wandering Lith's loop through the sky: pure maths, no Minecraft types. A closed line of points, evenly spaced,
 * drawn as a smooth curve, with a few stops along it where the Lith waits. Like {@link LithPath}, where it is is a
 * function of the lane's clock alone, so it is where it should be even after its chunks were unloaded.
 */
public final class LithRoute {
    /** Where the Lith calls: the point it waits at (an index) and where a rider steps off onto the island. */
    public record Stop(int at, double x, double y, double z) {}

    /** @param along share of the loop done, 0 to 1; @param stop the stop it waits at, -1 while drifting */
    public record At(double along, int stop) {}

    private final double[][] points;
    private final List<Stop> stops;
    private final double length;

    /** @param points x, y, z each, evenly spaced along the closed line; @param stops in order along it */
    public LithRoute(double[][] points, List<Stop> stops) {
        if (points.length < 4) throw new IllegalArgumentException("a loop needs four points or more");
        this.points = points;
        this.stops = List.copyOf(stops);
        double l = 0;
        for (int i = 0; i < points.length; i++) l += dist(points[i], points[(i + 1) % points.length]);
        this.length = l;
    }

    static double dist(double[] a, double[] b) {
        double x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2];
        return Math.sqrt(x * x + y * y + z * z);
    }

    public double[][] points() {
        return points;
    }

    public List<Stop> stops() {
        return stops;
    }

    public double length() {
        return length;
    }

    /** Ticks for one whole loop, its waits included. */
    public long period(double speed, long pause) {
        return LithPath.crossTicks(length, speed) + stops.size() * Math.max(0, pause);
    }

    public At at(double speed, long pause, long clock) {
        long cross = LithPath.crossTicks(length, speed), p = Math.max(0, pause), t = Math.floorMod(clock, period(speed, pause));
        for (int i = 0; i < stops.size(); i++) {
            double here = stops.get(i).at() / (double) points.length;
            long arrive = Math.round(here * cross) + i * p;
            if (t < arrive) return new At(Math.min(here, Math.max(0, (t - i * p) / (double) cross)), -1);
            if (t < arrive + p) return new At(here, i);
        }
        return new At((t - stops.size() * p) / (double) cross, -1);
    }

    /** The point {@code along} (0 to 1) the loop, on a Catmull-Rom curve through its points. */
    public double[] point(double along) {
        int n = points.length;
        double f = (along - Math.floor(along)) * n;
        int i = (int) f % n;
        double t = f - Math.floor(f);
        double[] a = points[(i + n - 1) % n], b = points[i], c = points[(i + 1) % n], d = points[(i + 2) % n], out = new double[3];
        for (int k = 0; k < 3; k++)
            out[k] = 0.5 * (2 * b[k] + (c[k] - a[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t * t + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * t * t * t);
        return out;
    }

    /** The way it heads at {@code along}, as (x, z), one long. */
    public double[] heading(double along) {
        double e = 1.0 / points.length;
        double[] a = point(along - e), b = point(along + e);
        double x = b[0] - a[0], z = b[2] - a[2], l = Math.max(1e-9, Math.sqrt(x * x + z * z));
        return new double[] {x / l, z / l};
    }

    /** The stop whose landing is nearest (x, y, z). */
    public Stop nearest(double x, double y, double z) {
        Stop best = null;
        double least = Double.MAX_VALUE;
        for (Stop s : stops) {
            double d = dist(new double[] {x, y, z}, new double[] {s.x(), s.y(), s.z()});
            if (d < least) {
                least = d;
                best = s;
            }
        }
        return best;
    }

    /** How far (sideways) from (x, z) any point of it lies. */
    public double reach(double x, double z) {
        double most = 0;
        for (double[] p : points) most = Math.max(most, Math.hypot(p[0] - x, p[2] - z));
        return most;
    }
}
