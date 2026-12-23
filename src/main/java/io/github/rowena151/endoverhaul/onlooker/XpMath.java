package io.github.rowena151.endoverhaul.onlooker;

/**
 * XP as points, exactly as vanilla counts them, and how much one touch of an Onlooker's beam pulls out of a bar. Pure:
 * no Minecraft types, so it unit tests. Every amount is in points, so nothing is rounded away or made.
 */
public final class XpMath {
    private XpMath() {}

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
        // Climb a level at a time (levels grow slowly: a few thousand steps even for huge bars).
        while (l < 21863 && pointsAtLevel(l + 1) <= points) l++;
        return l;
    }

    /** The progress (in points) into the next level of a bar of {@code points}. */
    public static int remainder(long points) {
        return (int) (Math.max(0, points) - pointsAtLevel(levelOf(points)));
    }

    /** About one level out of a bar: its progress into the next level if it has any, else the whole of the level below. */
    public static long levelStep(long points) {
        int rest = remainder(points), level = levelOf(points);
        return rest > 0 ? rest : level > 0 ? need(level - 1) : 0;
    }
}
