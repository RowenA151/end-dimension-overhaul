package io.github.rowena151.endoverhaul.worldgen;

/**
 * The shapes of the rough Wastes terrain (Rowen: terrain "sometimes less smooth than normal"; dragons stabilise space,
 * so the further from a domain the less the islands hold together). Pure maths on block coordinates and a seed, no
 * Minecraft types: every answer depends only on its arguments, so neighbouring chunks agree on a shape that crosses
 * them while each chunk changes only its own columns.
 */
public final class RoughShapes {
    private RoughShapes() {}

    /** A sheared slip: a cut through (cx, cz) with normal (nx, nz), a crack's line and not a ruler's; the side the normal points to rises by {@code rise}. */
    public record Shear(double cx, double cz, double nx, double nz, int rise, double radius, double waver) {
        /**
         * How far the column at (x, z) rises: the full {@code rise} on the raised side within 70% of the radius, then
         * stepping down to 0 at the radius (whole blocks, so the falloff comes out as terraces, not a slope).
         */
        public int shift(int x, int z) {
            double dx = x + 0.5 - cx, dz = z + 0.5 - cz;
            double along = dz * nx - dx * nz, turn = (cx + cz) * 0.37;
            // a long bend and a short one, both 0 at the middle
            double bend = Math.sin(along * 0.09 + turn) - Math.sin(turn) + 0.42 * (Math.sin(along * 0.31 + 2 * turn) - Math.sin(2 * turn));
            if (dx * nx + dz * nz <= waver * bend) return 0;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d >= radius) return 0;
            double full = radius * 0.7;
            if (d <= full) return rise;
            return (int) Math.floor(rise * (radius - d) / (radius - full));
        }
    }

    /**
     * The shear seeded in grid cell (i, j) of size {@code cell}, before the zone's chance is applied: centre anywhere in
     * the cell, any direction, a rise from {@code minRise} to {@code maxRise}.
     */
    public static Shear shear(long seed, int i, int j, int cell, double radius, int minRise, int maxRise, double waver) {
        double cx = (i + unit(seed, i, j, 1)) * cell, cz = (j + unit(seed, i, j, 2)) * cell;
        double a = unit(seed, i, j, 3) * Math.PI * 2;
        int rise = minRise + (int) Math.floor(unit(seed, i, j, 4) * (Math.max(0, maxRise - minRise) + 1));
        return new Shear(cx, cz, Math.cos(a), Math.sin(a), Math.min(rise, Math.max(minRise, maxRise)), radius, waver);
    }

    /** The roll that decides whether cell (i, j) has a shear: it does when this is below the zone's chance. */
    public static double shearRoll(long seed, int i, int j) {
        return unit(seed, i, j, 0);
    }

    /** A column's top cut to a terrace: down to the step below it ({@code step} blocks a step); never raised. */
    public static int terrace(int top, int step) {
        if (step <= 1) return top;
        return Math.floorDiv(top, step) * step;
    }

    /** Depth of a crater of radius {@code r} and centre depth {@code depth} at distance {@code d}: a bowl, 0 at the rim. */
    public static int craterDepth(double d, double r, int depth) {
        if (d >= r) return 0;
        double t = d / r;
        return (int) Math.round(depth * (1 - t * t));
    }

    /** Radius of a spire {@code t} of the way up (0 base, 1 tip), for base radius {@code base}: a jagged taper. */
    public static double spireRadius(double t, double base, double jag) {
        return Math.max(0.0, base * Math.pow(1 - t, 1.3) + jag);
    }

    /** A uniform value in [0, 1) for (seed, a, b, salt). */
    public static double unit(long seed, long a, long b, long salt) {
        long h = seed ^ 0x5DEECE66DL ^ salt * 0xD1B54A32D192ED03L;
        h = mix(h + a * 0x9E3779B97F4A7C15L);
        h = mix(h + b * 0xC2B2AE3D27D4EB4FL);
        return (h >>> 11) * 0x1.0p-53;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
