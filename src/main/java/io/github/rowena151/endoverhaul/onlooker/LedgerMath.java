package io.github.rowena151.endoverhaul.onlooker;

/**
 * The Onlooker's ledger in numbers (docs/19): XP as points, exactly as vanilla counts them, and how much one step of a
 * deposit, a withdrawal or a death moves. Pure: no Minecraft types, so it unit tests. Every amount is in points, so
 * nothing is rounded away or made on the way in or out.
 */
public final class LedgerMath {
    private LedgerMath() {}

    /** Points it takes to climb from {@code level} to the next (vanilla's {@code Player.getXpNeededForNextLevel}). */
    public static int need(int level) {
        if (level >= 30) return 112 + (level - 30) * 9;
        return level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
    }

    /** Points a bar standing at the very start of {@code level} holds. */
    public static long pointsAtLevel(int level) {
        long l = Math.max(0, level);
        if (l <= 16) return l * l + 6 * l;
        // 2.5l^2 - 40.5l + 360 and 4.5l^2 - 162.5l + 2220, kept in whole numbers (both are whole for every whole l).
        if (l <= 31) return (5 * l * l - 81 * l + 720) / 2;
        return (9 * l * l - 325 * l + 4440) / 2;
    }

    /** A whole bar in points: its level's worth plus the progress into the next, given in points. */
    public static long total(int level, int progressPoints) {
        return pointsAtLevel(level) + Math.max(0, progressPoints);
    }

    /** The level a bar of {@code points} stands at. */
    public static int levelOf(long points) {
        if (points <= 0) return 0;
        int l = 0;
        // Climb a level at a time past an estimate (levels grow slowly: a few thousand steps even for huge bars).
        while (l < 21863 && pointsAtLevel(l + 1) <= points) l++;
        return l;
    }

    /** The progress (in points) into the next level of a bar of {@code points}. */
    public static int remainder(long points) {
        return (int) (Math.max(0, points) - pointsAtLevel(levelOf(points)));
    }

    /** The cap of a ledger that holds {@code levels} levels' worth, in points. */
    public static long capPoints(int levels) {
        return pointsAtLevel(Math.max(0, levels));
    }

    /**
     * One step of a deposit: about one level. The bar's progress into its next level if it has any, else the whole of
     * the level below; never more than the ledger still has room for. 0 when there is nothing to take or no room.
     */
    public static long depositStep(int level, int progressPoints, long balance, long cap) {
        long room = Math.max(0, cap - Math.max(0, balance));
        long take = progressPoints > 0 ? progressPoints : level > 0 ? need(level - 1) : 0;
        return Math.min(take, room);
    }

    /** One step of a withdrawal: what lifts the bar to its next level, never more than the ledger holds. */
    public static long withdrawStep(int level, int progressPoints, long balance) {
        long give = Math.max(1, need(level) - Math.max(0, progressPoints));
        return Math.max(0, Math.min(give, balance));
    }

    /** Vanilla's XP dropped on a player's death: seven points a level, at most 100. */
    public static int vanillaDrop(int level) {
        return Math.min(100, Math.max(0, level) * 7);
    }

    /** What a death in an Onlooker's sight does: the bar's points that go to the ledger, and what is left over. */
    public record Death(long banked, long overflow) {}

    /** The whole bar goes to the ledger, as far as the cap allows; the rest is over. */
    public static Death death(long whole, long balance, long cap) {
        long w = Math.max(0, whole);
        long banked = Math.min(w, Math.max(0, cap - Math.max(0, balance)));
        return new Death(banked, w - banked);
    }

    /**
     * Orbs a death in sight still drops: whatever did not fit is lost as usual, so no more than vanilla would have
     * dropped of it (and nothing at all when the whole bar fitted).
     */
    public static int deathDrop(Death d, int level) {
        return (int) Math.min(d.overflow(), vanillaDrop(level));
    }
}
