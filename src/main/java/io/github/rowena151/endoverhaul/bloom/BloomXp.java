package io.github.rowena151.endoverhaul.bloom;

/**
 * When an open Breathbloom condenses an XP orb (pure; no Minecraft types). Each bloom has its own phase in the
 * interval (from its position), and an orb is due on the re-check that crosses the next multiple of the interval, so a
 * bloom gives one orb per interval however its re-checks fall and a bed of blooms doesn't pop all at once.
 */
public final class BloomXp {
    private BloomXp() {}

    /** Whether an orb is due on a re-check at {@code gameTime} that follows one {@code recheck} ticks earlier. */
    public static boolean due(long gameTime, long recheck, long interval, long posKey) {
        if (interval <= 0 || recheck <= 0) return false;
        long phase = Math.floorMod(mix(posKey), interval);
        return Math.floorDiv(gameTime + phase, interval) != Math.floorDiv(gameTime - recheck + phase, interval);
    }

    /** Orbs a bloom holds after condensing one more, never past {@code cap}; a full bloom (or one over a lowered cap) keeps what it has. */
    public static int stored(int held, int cap) {
        return held >= cap ? Math.max(0, held) : Math.max(0, held + 1);
    }

    /**
     * Whether a bloom crowded among {@code crowd} blooms (itself included, in its crowding box) condenses this time:
     * blooms packed closer than the wild ever grows them share the dragon's presence, so a box of them gives at most
     * {@code share} blooms' worth however many are crammed in (economy pass 2026-12-20: a stacked bloom bed was an
     * unbounded AFK XP farm). {@code roll} is uniform in [0, 1). A share of 0 turns crowding off.
     */
    public static boolean shares(int crowd, int share, double roll) {
        if (share <= 0 || crowd <= share) return true;
        return roll * crowd < share;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xff51afd7ed558ccdL;
        z = (z ^ (z >>> 33)) * 0xc4ceb9fe1a85ec53L;
        return z ^ (z >>> 33);
    }
}
