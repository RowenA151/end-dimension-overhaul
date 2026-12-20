package io.github.rowena151.endoverhaul.city;

/**
 * How centuries of age have worked on a Decaying City (docs/10), as pure functions of the world seed and a block's
 * position, so every chunk, every piece and the runtime decay agree. Pure Java.
 *
 * <ul>
 * <li>Quarters: a coarse field splits the city into sheltered quarters that stand nearly whole and ruined ones that
 * have half come down ({@link #district}).</li>
 * <li>Collapse: in a ruined quarter a tower breaks off along a slanting, ragged line, lower the more ruined the
 * quarter ({@link #breakHeight}).</li>
 * <li>Breaches: holes come in connected blobs, a wall section or a stretch of floor, not single missing blocks;
 * their edges are crumbled and the stone around them weaker the higher it stands ({@link #fate}).</li>
 * </ul>
 */
public final class CityRuin {
    private CityRuin() {}

    /** No city base known (a piece placed outside a city's start): no height-driven decay. */
    public static final int NO_BASE = Integer.MIN_VALUE;

    public enum Fate { KEEP, CRUMBLE, GONE }

    /** Smooth value noise in about [0.1, 0.9], cells one unit wide. */
    static double noise3(long seed, double x, double y, double z, int salt) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        double fx = smooth(x - ix), fy = smooth(y - iy), fz = smooth(z - iz);
        double c000 = CityState.roll(seed, ix, iy, iz, salt), c100 = CityState.roll(seed, ix + 1, iy, iz, salt);
        double c010 = CityState.roll(seed, ix, iy + 1, iz, salt), c110 = CityState.roll(seed, ix + 1, iy + 1, iz, salt);
        double c001 = CityState.roll(seed, ix, iy, iz + 1, salt), c101 = CityState.roll(seed, ix + 1, iy, iz + 1, salt);
        double c011 = CityState.roll(seed, ix, iy + 1, iz + 1, salt), c111 = CityState.roll(seed, ix + 1, iy + 1, iz + 1, salt);
        double x00 = lerp(fx, c000, c100), x10 = lerp(fx, c010, c110), x01 = lerp(fx, c001, c101), x11 = lerp(fx, c011, c111);
        return lerp(fz, lerp(fy, x00, x10), lerp(fy, x01, x11));
    }

    static double noise2(long seed, double x, double z, int salt) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double fx = smooth(x - ix), fz = smooth(z - iz);
        double a = CityState.roll(seed, ix, 0, iz, salt), b = CityState.roll(seed, ix + 1, 0, iz, salt);
        double c = CityState.roll(seed, ix, 0, iz + 1, salt), d = CityState.roll(seed, ix + 1, 0, iz + 1, salt);
        return lerp(fz, lerp(fx, a, b), lerp(fx, c, d));
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    /** How ruined the quarter at (x, z) is, 0 (sheltered, nearly whole) to 1 (half fallen). Quarters are some 40 blocks across. */
    public static double district(long seed, int x, int z) {
        double n = 0.72 * noise2(seed, x / 40.0, z / 40.0, 20) + 0.28 * noise2(seed, x / 13.0, z / 13.0, 21);
        return clamp((n - 0.28) / 0.44);
    }

    /** How weathered a block is: its quarter, and more the higher it stands over the city's base (wind takes the tops). */
    public static double wear(long seed, int baseY, int x, int y, int z) {
        double up = baseY == NO_BASE ? 0.5 : clamp((y - baseY) / 55.0);
        return (0.25 + 0.75 * district(seed, x, z)) * (0.6 + 0.8 * up);
    }

    /**
     * Height over the city's base above which the column at (x, z) has fallen, or infinity where it stands to its full
     * height. A sheltered quarter keeps its towers; in a ruined one they break off low, along a slant that varies over a
     * tower's width so the break reads as sheared stone rather than a cut.
     */
    public static double breakHeight(long seed, int x, int z, double collapse) {
        if (collapse <= 0) return Double.POSITIVE_INFINITY;
        double d = district(seed, x, z) * collapse;
        if (d < 0.45) return Double.POSITIVE_INFINITY;
        double h = 92 - 72 * clamp((d - 0.45) / 0.55);
        return h + 26 * (noise2(seed, x / 11.0, z / 11.0, 22) - 0.5) + 6 * (noise2(seed, x / 3.0, z / 3.0, 23) - 0.5);
    }

    /** Whether the block has fallen with the top of its tower (a ragged edge: a block or two either side of the line). */
    public static boolean collapsed(long seed, int baseY, int x, int y, int z, double collapse) {
        if (baseY == NO_BASE) return false;
        return y - baseY > breakHeight(seed, x, z, collapse) + (CityState.roll(seed, x, y, z, 24) - 0.5) * 3;
    }

    /** The breach field: high values are holes. Blobs a few blocks across, a little taller than wide. */
    static double breach(long seed, int x, int y, int z) {
        return 0.62 * noise3(seed, x / 3.6, y / 4.6, z / 3.6, 25) + 0.38 * noise3(seed, x / 1.7, y / 2.2, z / 1.7, 26);
    }

    /** The breach field's threshold for a share of holes {@code holes} at wear {@code wear}. */
    static double breachLimit(double holes, double wear) {
        return 0.80 - 1.9 * holes * wear;
    }

    /**
     * What has become of a purpur block (or trim, with {@code trimHoles} times the holes) at this position: fallen
     * (with its tower's top, or in a breach), crumbled (more so at a breach's edge and high up), or whole. With every
     * share 0 nothing changes; with {@code crumble} 1 everything left standing is crumbled.
     */
    public static Fate fate(long seed, int baseY, int x, int y, int z, double crumble, double holes, double collapse, double trimHoles) {
        if (collapsed(seed, baseY, x, y, z, collapse)) return Fate.GONE;
        double w = wear(seed, baseY, x, y, z);
        double h = holes * trimHoles;
        double f = h > 0 ? breach(seed, x, y, z) : 0, lim = breachLimit(h, w);
        if (h > 0 && f > lim) return Fate.GONE;
        if (crumble >= 1) return Fate.CRUMBLE;
        if (crumble <= 0) return Fate.KEEP;
        double p = Math.min(0.6, crumble * (0.3 + 0.8 * w));
        if (h > 0 && f > lim - 0.09) p = Math.min(1, p + 0.5); // a breach's broken edge
        // Weathering runs in streaks and patches (where water ran, where the wind hits), not salt and pepper.
        double n = 0.6 * noise3(seed, x / 2.5, y / 3.2, z / 2.5, 27) + 0.4 * CityState.roll(seed, x, y, z, 0);
        return uniform(n) < p ? Fate.CRUMBLE : Fate.KEEP;
    }

    /** Spreads a mix of noise and a roll (mean 0.5, narrow) back over about [0, 1]. */
    private static double uniform(double n) {
        return 1 / (1 + Math.exp(-(n - 0.5) / 0.075));
    }

    /** Whether a light (end rod, stained glass) is gone: more often where the stone round it is worn. */
    public static boolean lightLost(long seed, int baseY, int x, int y, int z, double lightsLost) {
        if (lightsLost <= 0) return false;
        if (lightsLost >= 1) return true;
        return CityState.roll(seed, x, y, z, 0) < lightsLost * (0.55 + 0.6 * wear(seed, baseY, x, y, z));
    }

    /** A patch field for overgrowth and the like: true on about {@code share} of positions, in patches of some {@code size} blocks. */
    public static boolean patch(long seed, int x, int y, int z, double size, double share, int salt) {
        if (share <= 0) return false;
        double n = 0.7 * noise3(seed, x / size, y / size, z / size, salt) + 0.3 * CityState.roll(seed, x, y, z, salt + 1);
        // n spreads over about [0.15, 0.85]: a linear stand-in for its distribution is close enough for a look.
        return n > 0.85 - 0.7 * Math.min(1, share);
    }
}
