package io.github.rowena151.endoverhaul.bloom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BloomXpTest {
    @Test
    void oneOrbPerIntervalWhateverTheRecheck() {
        for (long key : new long[] {0L, 12345L, -987654321L, Long.MAX_VALUE}) {
            for (int recheck : new int[] {1, 40, 333}) {
                int orbs = 0;
                for (long t = 0; t < 2400L * 10; t += recheck) if (BloomXp.due(t, recheck, 2400, key)) orbs++;
                assertTrue(orbs >= 9 && orbs <= 11, "orbs in ten intervals: " + orbs + " (recheck " + recheck + ")");
            }
        }
    }

    @Test
    void blooms_dontAllPopTogether() {
        int sameTick = 0;
        for (long key = 0; key < 200; key++) if (BloomXp.due(2400, 40, 2400, key * 7919)) sameTick++;
        assertTrue(sameTick < 20, "too many blooms due on the same re-check: " + sameTick);
    }

    @Test
    void zeroIntervalNeverDrops() {
        assertFalse(BloomXp.due(100, 40, 0, 1));
        assertEquals(false, BloomXp.due(100, 0, 2400, 1));
    }

    @Test
    void aBloomHoldsOneMorePerCondenseUpToItsCap() {
        assertEquals(1, BloomXp.stored(0, 8));
        assertEquals(8, BloomXp.stored(7, 8));
        assertEquals(8, BloomXp.stored(8, 8));
        assertEquals(9, BloomXp.stored(9, 3)); // a lowered cap never takes held XP away
    }

    @Test
    void aCrowdedBedCondensesNoMoreThanItsShare() {
        // A wild patch (at most the share) is untouched.
        for (int n = 1; n <= 8; n++) assertTrue(BloomXp.shares(n, 8, 0.999));
        // A packed box of n blooms gives about `share` blooms' worth in all, however big n grows.
        java.util.Random r = new java.util.Random(7);
        for (int n : new int[] {9, 40, 300}) {
            int orbs = 0, rounds = 2000;
            for (int k = 0; k < rounds; k++) for (int b = 0; b < n; b++) if (BloomXp.shares(n, 8, r.nextDouble())) orbs++;
            double perRound = orbs / (double) rounds;
            assertTrue(perRound > 7.5 && perRound < 8.5, n + " blooms gave " + perRound + " a round");
        }
        assertTrue(BloomXp.shares(1000, 0, 0.99), "a share of 0 turns crowding off");
    }
}
