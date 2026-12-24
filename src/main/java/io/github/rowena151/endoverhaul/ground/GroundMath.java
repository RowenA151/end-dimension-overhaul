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

    /**
     * Rims of a soil patch, in rank units over the patch threshold (see {@link #soil}): the outermost ring is Crusted End
     * Stone, the next Pebbled Loam, the core Chorus Loam.
     */
    public static final double CRUST_RIM = 0.015, PEBBLE_RIM = 0.045;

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
        return noise(seed, gx, gz, (x - gx * (double) s) / s, (z - gz * (double) s) / s);
    }

    /** The noise in grid square (gx, gz), at (fx, fz) of the way through it. */
    private static double noise(long seed, int gx, int gz, double fx, double fz) {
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
     * The soil band of a Grove column {@code inside} End blocks in from the Grove's edge. End Stone stays the ground;
     * the soils come only in patches. {@code patch} is the column's rank in the patch field ({@link #patchRank}, 0..1,
     * evenly spread), and a column is in a patch when its rank is in the top {@code cover} share, ramped up from none at
     * the edge to the full share {@code ramp} blocks in. A patch has a thin Crusted rim, then a Pebbled ring, then a
     * Chorus Loam core; small patches near the edge are mostly rim.
     */
    public static Soil soil(double inside, double ramp, double patch, double cover) {
        if (inside <= 0 || cover <= 0) return Soil.END_STONE;
        double t = Math.min(1, inside / Math.max(1e-6, ramp));
        double share = Math.min(1, cover) * t * t * (3 - 2 * t);
        double over = patch - (1 - share);
        if (over <= 0) return Soil.END_STONE;
        if (over < CRUST_RIM) return Soil.CRUSTED;
        if (over < PEBBLE_RIM) return Soil.PEBBLED;
        return Soil.LOAM;
    }

    /** {@link #noise} on a grid turned to the direction (cos, sin). */
    private static double turned(long seed, int x, int z, int scale, double cos, double sin) {
        double s = Math.max(1, scale), u = (x * cos - z * sin) / s, v = (x * sin + z * cos) / s;
        double gu = Math.floor(u), gv = Math.floor(v);
        return noise(seed, (int) gu, (int) gv, u - gu, v - gv);
    }

    /** The two octaves' grids: 45 degrees apart, the farthest two square grids can be, and both off the world's own. */
    private static final double COS_A = StrictMath.cos(Math.toRadians(22)), SIN_A = StrictMath.sin(Math.toRadians(22)),
            COS_B = StrictMath.cos(Math.toRadians(-23)), SIN_B = StrictMath.sin(Math.toRadians(-23));

    /**
     * Two octaves of {@link #noise}: blobs about {@code scale} blocks across with ragged edges, in [-1, 1]. Each octave's
     * grid is turned its own way: an edge of such noise likes to run along its grid, and on the world's own grid a patch
     * (or a whole biome) came out as a box or a plus sign with straight north-south and east-west sides.
     */
    public static double patchNoise(long seed, int x, int z, int scale) {
        return 0.7 * turned(seed, x, z, scale, COS_A, SIN_A) + 0.3 * turned(seed ^ 0x5DEECE66DL, x, z, scale / 3, COS_B, SIN_B);
    }

    /** The patch field's ranks: sorted samples of {@link #patchNoise}, so a value maps to the share of ground below it. */
    private static final double[] RANKS;

    static {
        int n = 4096, each = 16;
        double[] all = new double[n * each];
        for (int i = 0; i < all.length; i++) all[i] = patchNoise(i * 0x9E3779B97F4A7C15L, i * 7919 % 4099, i * 6101 % 4091, 48);
        java.util.Arrays.sort(all);
        RANKS = new double[n];
        for (int i = 0; i < n; i++) RANKS[i] = all[i * each + each / 2];
    }

    /** Where column (x, z) ranks in the patch field, 0..1 and evenly spread: the top {@code s} of ranks covers about {@code s} of the ground. */
    public static double patchRank(long seed, int x, int z, int scale) {
        double v = patchNoise(seed, x, z, scale);
        int i = java.util.Arrays.binarySearch(RANKS, v);
        if (i < 0) i = -i - 1;
        return i / (double) RANKS.length;
    }

    /**
     * Whether block (x, y, z) is in a Hoard Crystal vein. Space is cut into cubes of {@code cell} blocks; a cube holds
     * a vein with chance {@code chance}. A vein is a small blob of radius 1 to {@code maxRadius} round a point kept
     * that far inside its cube (so it never crosses into the next one, and any thread working on any chunk gets the
     * same answer), each block in it filled with chance {@code fill}; its centre always is.
     */
    public static boolean hoardVein(long seed, int x, int y, int z, int cell, double chance, double maxRadius, double fill) {
        if (chance <= 0) return false;
        double rMax = Math.max(1.0, maxRadius);
        int margin = (int) Math.ceil(rMax);
        int span = cell - 2 * margin;
        if (span < 1) return false;
        int cx = Math.floorDiv(x, cell), cy = Math.floorDiv(y, cell), cz = Math.floorDiv(z, cell);
        long s = seed ^ 0x4F1BBCDCBFA53E0AL;
        if (unit(s, cx, cy, cz) >= chance) return false;
        int ox = cx * cell + margin + (int) (unit(s, cx, cy + 1_000_003, cz) * span);
        int oy = cy * cell + margin + (int) (unit(s, cx, cy + 2_000_003, cz) * span);
        int oz = cz * cell + margin + (int) (unit(s, cx, cy + 3_000_003, cz) * span);
        double r = 1.0 + (rMax - 1.0) * unit(s, cx, cy + 4_000_003, cz);
        int dx = x - ox, dy = y - oy, dz = z - oz;
        if (dx * dx + dy * dy + dz * dz > r * r) return false;
        return (dx | dy | dz) == 0 || unit(s, x, y, z) < fill;
    }
}
