package io.github.rowena151.endoverhaul.ground;

/**
 * The pure maths behind the End's ground layers (no Minecraft types, so it unit tests): where Void Slate starts under a
 * column, which soil band a Chorus Grove column is in, and which ground near a perch lies in a scorched ring. All of it
 * is a function of the world seed and the block position, so any world-gen thread gets the same answer.
 */
public final class GroundMath {
    private GroundMath() {}

    /** The four soil bands from a Grove's edge inward. */
    public enum Soil { END_STONE, CRUSTED, PEBBLED, LOAM }

    /** Band edges on the ramp (0 at the Grove's edge, 1 a full ramp in): stone, then crust, then pebbles, then loam. */
    public static final double CRUST_FROM = 0.25, PEBBLES_FROM = 0.45, LOAM_FROM = 0.65;

    /** A well-mixed 64-bit hash of a seed and three ints. */
    public static long hash(long seed, int x, int y, int z) {
        long h = seed ^ 0x9E3779B97F4A7C15L;
        h = mix(h + x * 0xC2B2AE3D27D4EB4FL);
        h = mix(h + y * 0x165667B19E3779F9L);
        h = mix(h + z * 0x27D4EB2F165667C5L);
        return h;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    /** A hash as a double in [0, 1). */
    public static double unit(long seed, int x, int y, int z) {
        return (hash(seed, x, y, z) >>> 11) * 0x1.0p-53;
    }

    /** Smooth value noise in [-1, 1] on a grid of {@code scale} blocks. */
    public static double noise(long seed, int x, int z, int scale) {
        int s = Math.max(1, scale);
        int gx = Math.floorDiv(x, s), gz = Math.floorDiv(z, s);
        double fx = (x - gx * (double) s) / s, fz = (z - gz * (double) s) / s;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = unit(seed, gx, 0, gz), b = unit(seed, gx + 1, 0, gz), c = unit(seed, gx, 0, gz + 1), d = unit(seed, gx + 1, 0, gz + 1);
        double v = (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz;
        return v * 2 - 1;
    }

    /** How many blocks of rock lie over the first Void Slate in column (x, z): {@code depth} give or take {@code jitter}. */
    public static int slateDepth(long seed, int x, int z, int depth, int jitter) {
        if (jitter <= 0) return depth;
        return Math.max(1, depth + (int) Math.floor(unit(seed, x, 77, z) * (2 * jitter + 1)) - jitter);
    }

    /**
     * The soil band of a Grove column {@code inside} End blocks in from the Grove's edge: the ramp's share plus patchy
     * noise ({@code noise} in [-1, 1] times {@code amount}). Outside the Grove ({@code inside} &lt;= 0) it is End Stone.
     */
    public static Soil soil(double inside, double ramp, double noise, double amount) {
        if (inside <= 0) return Soil.END_STONE;
        double t = inside / Math.max(1e-6, ramp) + noise * amount;
        if (t >= LOAM_FROM) return Soil.LOAM;
        if (t >= PEBBLES_FROM) return Soil.PEBBLED;
        if (t >= CRUST_FROM) return Soil.CRUSTED;
        return Soil.END_STONE;
    }

    /**
     * Whether ground {@code dist} blocks from a perch lies in a scorched ring: rings every {@code period} blocks, each
     * {@code share} of the period wide, out to {@code radius}; {@code dither} in [0, 1) roughens a ring's edges by a block.
     */
    public static boolean scorched(double dist, int radius, int period, double share, double dither) {
        if (dist > radius || period <= 0 || share <= 0) return false;
        double d = dist + (dither - 0.5) * 1.6;
        double phase = (d / period) - Math.floor(d / period);
        return phase < share;
    }
}
