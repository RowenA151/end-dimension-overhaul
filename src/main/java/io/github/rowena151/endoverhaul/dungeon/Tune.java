package io.github.rowena151.endoverhaul.dungeon;

import java.util.SplittableRandom;

/**
 * Notes told by length: a bar of crystal one block tall rings the highest, each block more a step lower, and a chime rings as low
 * as it hangs far. A tune of the Chime Warren ({@link WarrenTune}) is {@link #NOTES} such lengths. Pure: no Minecraft types.
 */
public final class Tune {
    private Tune() {}

    /** Notes in a tune (one over each block of the doorway and its jambs), the bars it is played on, and the longest that still rings a note of its own. */
    public static final int NOTES = 5, BARS = 4, LONGEST = 6;
    /** Semitones over the lowest note, longest bar last: one chord over an octave and a half, so any of them sound well together. */
    private static final int[] SEMITONES = {19, 16, 12, 7, 4, 0};
    private static final double LOWEST = 0.55;

    /** How high something {@code length} blocks long rings, as a sound's pitch. */
    public static float pitch(int length) {
        return (float) (LOWEST * Math.pow(2, SEMITONES[Math.max(1, Math.min(LONGEST, length)) - 1] / 12.0));
    }

    /** A tune of its own for each seed: no note twice running, and at least three of the four bars in it. */
    public static int[] of(long seed) {
        SplittableRandom r = new SplittableRandom(seed);
        int[] out = new int[NOTES];
        do {
            for (int i = 0; i < NOTES; i++) {
                int n = 1 + r.nextInt(i == 0 ? BARS : BARS - 1);
                out[i] = i > 0 && n >= out[i - 1] ? n + 1 : n;
            }
        } while (java.util.Arrays.stream(out).distinct().count() < 3);
        return out;
    }

    /**
     * How much of {@code tune} has been played once {@code note} follows its first {@code heard} notes: a wrong one costs only what
     * no longer fits, so whoever starts over in the middle is heard.
     */
    public static int next(int[] tune, int heard, int note) {
        for (int k = Math.min(heard, tune.length - 1); k >= 0; k--) {
            if (tune[k] != note) continue;
            boolean fits = true;
            for (int i = 0; i < k && fits; i++) fits = tune[i] == tune[heard - k + i];
            if (fits) return k + 1;
        }
        return 0;
    }
}
