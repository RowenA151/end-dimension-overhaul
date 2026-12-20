package io.github.rowena151.endoverhaul.first;

/**
 * How many of one kind of offering a well has taken in its current day (pure; no Minecraft types). The day begins
 * with the first one taken and lasts {@link #DAY} ticks; a clock that went backwards (a world edit) starts a new day.
 * Wells take only so many of the End's riches a day, so an XP farm or a crystal bed can't be turned into First Liquid
 * or motes without limit (economy pass, 2026-12-20).
 */
public final class DailyTally {
    public static final long DAY = 24000L;

    private long start = -1;
    private int taken;

    /** Whether one more may be taken at {@code now} under {@code cap}; counts it if so. A cap of 0 takes none. */
    public boolean take(long now, int cap) {
        if (start < 0 || now < start || now - start >= DAY) {
            start = now;
            taken = 0;
        }
        if (taken >= cap) return false;
        taken++;
        return true;
    }

    /** Whether {@link #take} would refuse at {@code now} under {@code cap}; counts nothing. */
    public boolean full(long now, int cap) {
        if (start < 0 || now < start || now - start >= DAY) return cap <= 0;
        return taken >= cap;
    }

    public long start() {
        return start;
    }

    public int taken() {
        return taken;
    }

    /** Restores a saved tally ({@code start} -1: none yet). */
    public void load(long start, int taken) {
        this.start = start;
        this.taken = Math.max(0, taken);
    }
}
