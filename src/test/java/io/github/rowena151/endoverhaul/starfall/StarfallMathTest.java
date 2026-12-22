package io.github.rowena151.endoverhaul.starfall;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StarfallMathTest {
    private static final StarfallMath.Params P = new StarfallMath.Params(24000, 0.15, 2400, 4800);

    @Test
    void aStarfallIsRareAndAsLongAsItShouldBe() {
        for (long seed : new long[] {20261214L, -7L, 0L}) {
            int n = 0;
            for (long i = 0; i < 20000; i++) {
                var s = StarfallMath.inSlot(seed, i, P);
                if (s == null) continue;
                n++;
                long length = s.until() - s.start();
                assertTrue(length >= 2400 && length <= 4800, "length " + length);
                assertTrue(s.start() >= i * 24000 && s.until() <= (i + 1) * 24000, "it runs out of its slot");
            }
            assertEquals(0.15, n / 20000.0, 0.01, "share of days with one, seed " + seed);
        }
    }

    @Test
    void itIsFoundWhileItLastsAndNotAfter() {
        StarfallMath.Shower s = null;
        for (long i = 0; s == null; i++) s = StarfallMath.inSlot(5, i, P);
        assertEquals(s, StarfallMath.at(5, s.start(), P));
        assertEquals(s, StarfallMath.at(5, s.until() - 1, P));
        assertNull(StarfallMath.at(5, s.start() - 1, P));
        assertNull(StarfallMath.at(5, s.until(), P));
        assertEquals(0, s.strength(s.start(), 100));
        assertEquals(1, s.strength(s.start() + 100, 100));
        assertFalse(s.strength(s.until() - 50, 100) > 0.51);
    }

    @Test
    void chanceZeroMeansNeverAndOneMeansEverySlot() {
        for (long i = 0; i < 500; i++) {
            assertNull(StarfallMath.inSlot(9, i, new StarfallMath.Params(24000, 0, 2400, 4800)));
            assertNotNull(StarfallMath.inSlot(9, i, new StarfallMath.Params(24000, 1, 2400, 4800)));
        }
    }

    @Test
    void aStarPassesAPlayerNeitherTooNearNorTooFar() {
        java.util.Random r = new java.util.Random(7);
        for (int i = 0; i < 10000; i++) {
            double[] w = StarfallMath.way(r.nextDouble(), r.nextDouble(), r.nextDouble(), r.nextDouble(), 28, 88);
            double off = Math.hypot(w[0], w[1]);
            assertTrue(off >= 27.999 && off <= 88.001, "passes " + off + " blocks off");
            assertTrue(Math.hypot(w[2], w[3]) <= StarfallMath.SLANT + 1.0E-9);
        }
    }
}
