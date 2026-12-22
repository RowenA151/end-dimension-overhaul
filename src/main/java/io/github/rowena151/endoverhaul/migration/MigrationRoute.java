package io.github.rowena151.endoverhaul.migration;

/**
 * A stretch of a migration route (docs/22): pure maths, no Minecraft types. A line of points through open air, drawn as a
 * smooth curve, that a school follows from its start to its end; a closed one comes back to its start.
 */
public final class MigrationRoute {
    /** Where on a route something is: share of its length (0 to 1), and how far off it. */
    public record Near(double along, double distance) {}

    private final double[][] points;
    private final boolean closed;
    /** Length from the start to each point, then (closed) back to the start. */
    private final double[] upTo;

    /** @param points x, y, z each, in order; a closed route's last point is not its first again */
    public MigrationRoute(double[][] points, boolean closed) {
        if (points.length < 4) throw new IllegalArgumentException("a route needs four points or more");
        this.points = points;
        this.closed = closed;
        upTo = new double[points.length + (closed ? 1 : 0)];
        for (int i = 1; i < upTo.length; i++) upTo[i] = upTo[i - 1] + dist(points[i - 1], points[i % points.length]);
    }

    static double dist(double[] a, double[] b) {
        double x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2];
        return Math.sqrt(x * x + y * y + z * z);
    }

    public double[][] points() {
        return points;
    }

    public boolean closed() {
        return closed;
    }

    public double length() {
        return upTo[upTo.length - 1];
    }

    private double[] at(int i) {
        return points[closed ? Math.floorMod(i, points.length) : Math.clamp(i, 0, points.length - 1)];
    }

    /** The point {@code along} (0 to 1) of it, on a Catmull-Rom curve through its points. */
    public double[] point(double along) {
        double want = (closed ? along - Math.floor(along) : Math.clamp(along, 0, 1)) * length();
        int i = java.util.Arrays.binarySearch(upTo, want);
        if (i < 0) i = -i - 2;
        i = Math.clamp(i, 0, upTo.length - 2);
        double t = (want - upTo[i]) / Math.max(1e-9, upTo[i + 1] - upTo[i]);
        double[] a = at(i - 1), b = at(i), c = at(i + 1), d = at(i + 2), out = new double[3];
        for (int k = 0; k < 3; k++)
            out[k] = 0.5 * (2 * b[k] + (c[k] - a[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t * t + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * t * t * t);
        return out;
    }

    /** The way it runs {@code along} (0 to 1) it, one long. */
    public double[] heading(double along) {
        double e = 1 / length();
        double[] a = point(closed ? along - e : Math.max(0, along - e)), b = point(closed ? along + e : Math.min(1, along + e));
        double l = Math.max(1e-9, dist(a, b));
        return new double[] {(b[0] - a[0]) / l, (b[1] - a[1]) / l, (b[2] - a[2]) / l};
    }

    /** The place on it nearest (x, y, z). */
    public Near near(double x, double y, double z) {
        double best = Double.MAX_VALUE, along = 0;
        for (int i = 0; i + 1 < upTo.length; i++) {
            double[] a = points[i], b = points[(i + 1) % points.length];
            double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = dx * dx + dy * dy + dz * dz;
            double t = l < 1e-9 ? 0 : Math.clamp(((x - a[0]) * dx + (y - a[1]) * dy + (z - a[2]) * dz) / l, 0, 1);
            double ex = a[0] + dx * t - x, ey = a[1] + dy * t - y, ez = a[2] + dz * t - z, d = ex * ex + ey * ey + ez * ez;
            if (d < best) {
                best = d;
                along = upTo[i] + (upTo[i + 1] - upTo[i]) * t;
            }
        }
        return new Near(along / length(), Math.sqrt(best));
    }
}
