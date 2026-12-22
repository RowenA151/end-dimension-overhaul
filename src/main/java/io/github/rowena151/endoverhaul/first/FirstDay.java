package io.github.rowena151.endoverhaul.first;

/**
 * The First's own day at a well. The End has no sun, so each well keeps its own time: they work, then all of them stand
 * a vigil round the well, then they are still, each in its own place, and it starts over. Pure.
 */
public final class FirstDay {
    private FirstDay() {}

    public enum Phase { WORK, VIGIL, STILL }

    /** Ticks into the day at game time {@code now} for the well whose Heart stands at column (x, z). */
    public static long time(long now, int x, int z, int dayTicks) {
        int day = Math.max(1, dayTicks);
        long h = x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        return Math.floorMod(now + Math.floorMod(h, (long) day), (long) day);
    }

    /** The part of the day {@code time} falls in: work first, then the vigil, then stillness. */
    public static Phase phase(long time, int dayTicks, int vigilTicks, int stillTicks) {
        int day = Math.max(1, dayTicks);
        int still = Math.min(day, Math.max(0, stillTicks)), vigil = Math.min(day - still, Math.max(0, vigilTicks));
        if (time >= day - still) return Phase.STILL;
        return time >= day - still - vigil ? Phase.VIGIL : Phase.WORK;
    }

    /** Whether it is the turn of place {@code slot} of {@code count} in a gesture that passes round the ring every {@code round} ticks. */
    public static boolean turn(long now, int slot, int count, int round) {
        int r = Math.max(1, round), n = Math.max(1, count);
        return Math.floorMod(now, (long) r) == (long) Math.floorMod(slot, n) * r / n;
    }
}
