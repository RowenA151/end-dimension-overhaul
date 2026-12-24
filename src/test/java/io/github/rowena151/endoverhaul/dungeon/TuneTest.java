package io.github.rowena151.endoverhaul.dungeon;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class TuneTest {
    @Test
    void everyTuneCanBePlayedAndTold() {
        Set<String> all = new HashSet<>();
        for (long s = 0; s < 5000; s++) {
            int[] t = Tune.of(s);
            assertArrayEquals(t, Tune.of(s));
            assertEquals(Tune.NOTES, t.length);
            for (int i = 0; i < t.length; i++) {
                assertTrue(t[i] >= 1 && t[i] <= Tune.BARS, Arrays.toString(t));
                if (i > 0) assertNotEquals(t[i - 1], t[i], Arrays.toString(t));
            }
            assertTrue(Arrays.stream(t).distinct().count() >= 3, Arrays.toString(t));
            all.add(Arrays.toString(t));
        }
        assertEquals(4 * 3 * 3 * 3 * 3 - 12, all.size(), "every tune but those of two notes in turn comes up");
    }

    /** What is heard is always the longest end of what was played that begins the tune, however it was reached. */
    @Test
    void aWrongNoteCostsOnlyWhatNoLongerFits() {
        SplittableRandom r = new SplittableRandom(5);
        for (long s = 0; s < 300; s++) {
            int[] t = Tune.of(s), played = new int[60];
            int heard = 0;
            for (int n = 0; n < played.length && heard < t.length; n++) {
                played[n] = r.nextInt(3) > 0 && heard < t.length ? t[heard] : 1 + r.nextInt(Tune.BARS);
                heard = Tune.next(t, heard, played[n]);
                int most = 0;
                for (int k = 1; k <= Math.min(t.length, n + 1); k++) if (Arrays.equals(t, 0, k, played, n + 1 - k, n + 1)) most = k;
                assertEquals(most, heard, Arrays.toString(t) + " after " + Arrays.toString(Arrays.copyOf(played, n + 1)));
            }
        }
    }

    @Test
    void shorterRingsHigher() {
        for (int n = 2; n <= Tune.LONGEST; n++) assertTrue(Tune.pitch(n) < Tune.pitch(n - 1) - 0.05F, "length " + n);
        assertTrue(Tune.pitch(1) <= 2 && Tune.pitch(Tune.LONGEST) >= 0.5F, "outside what the game can play");
    }
}
