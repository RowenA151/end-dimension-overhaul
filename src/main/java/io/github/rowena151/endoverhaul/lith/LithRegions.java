package io.github.rowena151.endoverhaul.lith;

/**
 * How many Lith lanes a region holds (Dec 21, the Wastes trio): most regions keep the plain cap, but a seeded share of
 * them are Lith-rich, with many more lanes and narrower gaps, so a field of small islands there is ferried across. Pure
 * (seed and region only, no Minecraft types), so the same region is rich on every run.
 */
public final class LithRegions {
    private LithRegions() {}

    private static final long SALT = 0x7A1B5E3C9D2F4861L;

    /** Whether the region (cx, cz) (region coordinates) is Lith-rich: a seeded {@code richShare} of regions are. */
    public static boolean rich(long seed, int cx, int cz, double richShare) {
        if (richShare <= 0) return false;
        if (richShare >= 1) return true;
        long h = seed ^ SALT;
        h ^= cx * 0x9E3779B97F4A7C15L;
        h = Long.rotateLeft(h, 27) * 0xBF58476D1CE4E5B9L;
        h ^= cz * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        return (h >>> 11) * 0x1.0p-53 < richShare;
    }

    /** Most lanes the region holding End (x, z) may have: {@code richCap} in a rich region, else {@code cap}. */
    public static int cap(long seed, double x, double z, int cell, int cap, double richShare, int richCap) {
        int cx = Math.floorDiv((int) Math.floor(x), cell), cz = Math.floorDiv((int) Math.floor(z), cell);
        return rich(seed, cx, cz, richShare) ? Math.max(cap, richCap) : cap;
    }

    /** Narrowest gap that gets a lane in the region holding End (x, z): {@code richMinGap} in a rich region. */
    public static int minGap(long seed, double x, double z, int cell, int minGap, double richShare, int richMinGap) {
        int cx = Math.floorDiv((int) Math.floor(x), cell), cz = Math.floorDiv((int) Math.floor(z), cell);
        return rich(seed, cx, cz, richShare) ? Math.min(minGap, richMinGap) : minGap;
    }
}
