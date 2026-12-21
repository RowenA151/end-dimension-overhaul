package io.github.rowena151.endoverhaul.life;

/**
 * The pace of a chunk's catch-up (pure: no Minecraft types): the order its 256 columns are visited in (a fixed shuffle
 * per chunk, so the change spreads over the whole chunk at once rather than sweeping row by row), how many columns are
 * due after some time, and the per-tick budget.
 */
public final class CatchupPace {
    private CatchupPace() {}

    public static final int COLUMNS = 256;

    /** A shuffle of the chunk's columns (index = x * 16 + z), the same for the same seed. */
    public static int[] order(long seed) {
        int[] o = new int[COLUMNS];
        for (int i = 0; i < COLUMNS; i++) o[i] = i;
        long s = seed * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L;
        for (int i = COLUMNS - 1; i > 0; i--) {
            s = mix(s + 0x9E3779B97F4A7C15L);
            int j = (int) Long.remainderUnsigned(s, i + 1);
            int t = o[i];
            o[i] = o[j];
            o[j] = t;
        }
        return o;
    }

    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** Columns due {@code elapsed} ticks into a catch-up that takes {@code duration} ticks for the whole chunk (at least 1 once started). */
    public static int due(long elapsed, long duration) {
        if (duration <= 0 || elapsed >= duration) return COLUMNS;
        if (elapsed < 0) return 0;
        return (int) Math.max(1, Math.min(COLUMNS, (COLUMNS * (elapsed + 1) + duration - 1) / duration));
    }

    /** Ticks for {@code minutes}. */
    public static long ticks(double minutes) {
        return Math.max(0, Math.round(minutes * 1200));
    }

    /** One tick's budget: time (nanoseconds from {@code start}), blocks changed and blocks read. */
    public static final class Budget {
        private final long deadline;
        private final int maxChanges, maxReads;
        private int changes, reads;
        private final java.util.function.LongSupplier clock;

        public Budget(long nanos, int maxChanges, int maxReads, java.util.function.LongSupplier clock) {
            this.clock = clock;
            this.deadline = clock.getAsLong() + nanos;
            this.maxChanges = maxChanges;
            this.maxReads = maxReads;
        }

        public boolean spent() {
            return changes >= maxChanges || reads >= maxReads || clock.getAsLong() >= deadline;
        }

        /** Whether the time is up (checked before each block that may change, so one block's work is the most a tick runs over). */
        public boolean timeUp() {
            return clock.getAsLong() >= deadline;
        }

        /** Whether another block may change now. */
        public boolean mayChange() {
            return changes < maxChanges;
        }

        public void changed(int n) {
            changes += n;
        }

        public void read(int n) {
            reads += n;
        }

        public int changes() {
            return changes;
        }

        public int reads() {
            return reads;
        }
    }
}
