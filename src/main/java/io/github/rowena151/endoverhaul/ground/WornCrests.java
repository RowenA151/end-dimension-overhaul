package io.github.rowena151.endoverhaul.ground;

/**
 * The End Wastes' worn crests (Dec 21): Worn End Stone along the crests of a broad ridge noise, on a seeded share of
 * the ridges, where fed Scutters dig their best finds. Pure (seed and column only), so chunks agree at their seams.
 */
public final class WornCrests {
    private WornCrests() {}

    private static final long RIDGE_SALT = 0x6C62272E07BB0142L, KEEP_SALT = 0x62B821756295C58DL;

    /**
     * Whether End column (x, z) is a worn crest: within {@code band} of a ridge line of a {@code scale}-block noise, on
     * the {@code cover} share of ridges a coarser noise keeps.
     */
    public static boolean worn(long seed, int x, int z, int scale, double band, double cover) {
        if (band <= 0 || cover <= 0) return false;
        double ridge = 1 - Math.abs(GroundMath.patchNoise(seed ^ RIDGE_SALT, x, z, scale));
        if (ridge < 1 - band) return false;
        return GroundMath.patchRank(seed ^ KEEP_SALT, x, z, scale * 2) > 1 - cover;
    }
}
