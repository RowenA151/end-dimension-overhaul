package io.github.rowena151.endoverhaul.first;

/** How many colonists a dead domain may hold, by how long it has been dead. Pure, so it unit tests. */
public final class ColonyRule {
    private ColonyRule() {}

    public static final long DAY = 24000L;

    /** Colonists allowed {@code ticksDead} after death: none before {@code days} days, then one more per day, up to {@code cap}. */
    public static int allowed(long ticksDead, int days, int cap) {
        long past = ticksDead - days * DAY;
        if (past < 0 || cap <= 0) return 0;
        return (int) Math.min(cap, 1 + past / DAY);
    }
}
