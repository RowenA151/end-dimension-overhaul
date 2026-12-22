package io.github.rowena151.endoverhaul.dragon;

import java.util.Arrays;

/**
 * How a dragon comes down out of the sky, as pure maths so it unit tests: the circle a new dragon flies high over its
 * nest until someone is there to see it, the side it turns in from, and the way down to its perch that keeps its body
 * over every hill, tower and rim on the way. {@link ClusterDragon} flies it. No Minecraft types.
 */
public final class DragonGlide {
    private DragonGlide() {}

    /** The first free y over the ground at (x, z), whatever stands on it. */
    @FunctionalInterface
    public interface Ground {
        int top(int x, int z);
    }

    /** Blocks between the columns sampled along a way in and across it: every one, for a spire may end in a single rod. */
    private static final int STEP = 1;
    /** Bearings weighed when it picks a side to come in from. */
    private static final int BEARINGS = 24;
    /** Reach of its body along its spine, ahead of and behind its position: a way down clears this much either side. */
    private static final int BODY = 10;
    /** Blocks further on it looks for something to climb: room to come to a stop first. */
    private static final int LOOK = 8;

    /** The highest ground in the ring {@code radius} (give or take {@code width}) round (cx, cz). */
    public static int ringTop(Ground g, double cx, double cz, double radius, double width) {
        int top = Integer.MIN_VALUE;
        int r = (int) Math.ceil(radius + width);
        for (int dx = -r; dx <= r; dx += STEP)
            for (int dz = -r; dz <= r; dz += STEP) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (Math.abs(d - radius) <= width) top = Math.max(top, g.top((int) Math.floor(cx + dx), (int) Math.floor(cz + dz)));
            }
        return top;
    }

    /**
     * The height it circles at: {@code height} over the perch, under {@code ceiling} (the storm deck, where no one below
     * would see it), but always {@code clearance} over everything its circle passes.
     */
    public static double circleY(int perchY, double height, double ceiling, int ringTop, double clearance) {
        return Math.max(Math.min(perchY + height, ceiling), Math.max(perchY, ringTop) + clearance);
    }

    /**
     * The next point on the circle for a dragon at (x, z): a stride of {@code speed} round it (counter to the bearing if
     * {@code turn} is negative), drawn back onto the circle if it strayed. Returns {x, z}.
     */
    public static double[] circle(double x, double z, double cx, double cz, double radius, double speed, int turn) {
        double dx = x - cx, dz = z - cz, d = Math.sqrt(dx * dx + dz * dz);
        double a = d < 1.0E-3 ? 0 : Math.atan2(dz, dx);
        double pull = Math.max(-speed / 2, Math.min(speed / 2, (radius - d) * 0.05));
        a += (turn < 0 ? -1 : 1) * speed / Math.max(8.0, d);
        return new double[] {cx + Math.cos(a) * (d + pull), cz + Math.sin(a) * (d + pull)};
    }

    /** The highest ground within {@code half} blocks of the line in, by distance from the perch (index: blocks out / {@link #STEP}). */
    private static int[] tops(Ground g, double fromX, double fromZ, double cx, double cz, double half) {
        double dx = fromX - cx, dz = fromZ - cz, len = Math.sqrt(dx * dx + dz * dz);
        double ux = len < 1.0E-3 ? 1 : dx / len, uz = len < 1.0E-3 ? 0 : dz / len;
        int n = (int) Math.ceil((len + BODY) / STEP) + 1, back = BODY / STEP;
        int[] out = new int[n + back];
        Arrays.fill(out, Integer.MIN_VALUE);
        for (int i = -back; i < n; i++)
            for (double w = -half; w <= half; w += STEP) {
                double s = i * STEP;
                out[i + back] = Math.max(out[i + back], g.top((int) Math.floor(cx + ux * s - uz * w), (int) Math.floor(cz + uz * s + ux * w)));
            }
        return out;
    }

    /** A way down: the lowest height its feet may be at, by distance from the perch. */
    public record Path(double[] floor) {
        /** The lowest it may fly {@code dist} blocks out from the perch. */
        public double at(double dist) {
            int i = (int) Math.ceil(Math.max(0, dist) / STEP);
            return floor[Math.min(floor.length - 1, i)];
        }
    }

    /**
     * The way down from (fromX, fromZ) to the perch: at each distance out, {@code clearance} over the highest ground its
     * body or half its wingspan ({@code half}) can reach from there, never under the perch.
     */
    public static Path path(Ground g, double fromX, double fromZ, double cx, double cz, int perchY, double half, double clearance) {
        int[] tops = tops(g, fromX, fromZ, cx, cz, half);
        int reach = BODY / STEP;
        double[] floor = new double[tops.length - reach];
        for (int i = 0; i < floor.length; i++) {
            int top = perchY;
            for (int k = i; k <= Math.min(tops.length - 1, i + 2 * reach); k++) top = Math.max(top, tops[k]);
            floor[i] = top + clearance;
        }
        return new Path(floor);
    }

    /** How deep the ground stands into a body lying on the perch along bearing {@code a}, {@code ahead} blocks past it and {@code behind} short of it. */
    private static double crowding(Ground g, double cx, double cz, int perchY, double a, double ahead, double behind, double half) {
        double ux = Math.cos(a), uz = Math.sin(a), sum = 0;
        for (double s = -ahead; s <= behind; s++)
            for (double w = -half; w <= half; w++)
                sum += Math.max(0, g.top((int) Math.floor(cx + ux * s - uz * w), (int) Math.floor(cz + uz * s + ux * w)) - perchY);
        return sum;
    }

    /**
     * The bearing (radians, {@code atan2(z, x)} from the perch) it is best to come in from: the one where the nest's rim
     * leaves its body the most room as it lies, and of those much alike the lowest way in.
     */
    public static double bestBearing(Ground g, double cx, double cz, int perchY, double radius, double nose, double tail, double bodyHalf, double wingHalf) {
        double best = 0, bestScore = Double.MAX_VALUE;
        for (int i = 0; i < BEARINGS; i++) {
            double a = i * Math.PI * 2 / BEARINGS;
            double score = crowding(g, cx, cz, perchY, a, nose, tail, bodyHalf);
            int top = perchY;
            for (int t : tops(g, cx + Math.cos(a) * radius, cz + Math.sin(a) * radius, cx, cz, wingHalf)) top = Math.max(top, t);
            score += (top - perchY) * 4.0;
            if (score < bestScore) {
                bestScore = score;
                best = a;
            }
        }
        return best;
    }

    /** Vanilla's dragon heading (degrees) for a dragon that came in from {@code bearing}: it faces across the perch. */
    public static float yawFrom(double bearing) {
        return (float) Math.toDegrees(Math.atan2(-Math.cos(bearing), Math.sin(bearing)));
    }

    /** Whether flying round the circle by {@code turn} it has come to {@code bearing}, within {@code slack} radians. */
    public static boolean reached(double x, double z, double cx, double cz, double bearing, double slack) {
        return Math.abs(Math.IEEEremainder(Math.atan2(z - cz, x - cx) - bearing, Math.PI * 2)) <= slack;
    }

    /**
     * The motion wanted {@code dist} blocks out at height {@code y}: in toward the perch at up to {@code speed}, coming
     * down along a straight line to the rim but never under the path; if it is under it, it climbs and holds its place
     * until it is clear. Over the perch it sinks straight down at {@code sink}. Returns {inward, up}.
     */
    public static double[] descend(Path path, double dist, double y, int perchY, double speed, double sink) {
        if (dist < 0.75) return new double[] {Math.min(dist, 0.25), Math.max(-sink, perchY - y)};
        double floor = path.at(dist);
        double in = Math.min(speed, 0.12 + dist * 0.05); // slows as it comes over the nest
        // it looks LOOK blocks on: something tall ahead is climbed before it is reached, never while it is flown into
        double ahead = Math.max(floor, path.at(dist - LOOK));
        if (y < ahead - 0.5) return new double[] {y < ahead - 2 ? 0 : in * 0.25, Math.min(speed / 2, ahead - y)};
        double rim = path.at(0);
        double steps = dist / in;
        double down = Math.min(speed * 0.6, Math.max(0, y - Math.max(rim, ahead)) / Math.max(1, steps * 0.5));
        return new double[] {in, Math.max(-down, ahead - y)};
    }
}
