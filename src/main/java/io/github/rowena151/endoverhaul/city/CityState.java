package io.github.rowena151.endoverhaul.city;

/**
 * The two states of one End City (docs/10, Two city states). A Domain City stands inside or at the edge of a living
 * domain, vanilla in layout and function. A Decaying City stands in the Wastes, or in a domain whose dragon died long
 * enough ago for the decay to finish. Pure Java.
 */
public enum CityState {
    DOMAIN, DECAYING;

    /**
     * The state a city takes when it generates.
     *
     * @param nearDomain    within the domain's radius × the edge factor
     * @param cleared       the domain's dragon is dead (slain or abandoned); false if alive or never recorded
     * @param clearedTicks  how long ago it died, in ticks (ignored unless {@code cleared})
     * @param decayTicks    how long a city takes to decay once its dragon is dead
     */
    public static CityState choose(boolean nearDomain, boolean cleared, long clearedTicks, long decayTicks) {
        if (!nearDomain) return DECAYING;
        return cleared && clearedTicks >= decayTicks ? DECAYING : DOMAIN;
    }

    /**
     * A stable per-position roll in [0, 1): the same city decays the same way however its chunks are generated.
     * {@code salt} keeps different decisions at one position independent.
     */
    public static double roll(long seed, int x, int y, int z, int salt) {
        long h = seed ^ 0x9E3779B97F4A7C15L * (salt + 1);
        h ^= x * 0xC2B2AE3D27D4EB4FL;
        h = Long.rotateLeft(h, 31) ^ y * 0x165667B19E3779F9L;
        h = Long.rotateLeft(h, 27) ^ z * 0x85EBCA77C2B2AE63L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }
}
