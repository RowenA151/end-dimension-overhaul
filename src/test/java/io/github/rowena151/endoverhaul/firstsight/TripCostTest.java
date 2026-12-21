package io.github.rowena151.endoverhaul.firstsight;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** The First-sight trip's price, against the examples in the plan's notes (first-sight-trip/notes.md). */
class TripCostTest {
    private static final TripCost.Params P = TripCost.Params.DEFAULT;

    @Test
    void theNotesExamples() {
        assertEquals(3, TripCost.base(P, 900, 0, false), "900 blocks to a well");
        assertEquals(8, TripCost.base(P, 3240, 1000, false), "3,240 blocks to an Eyrie 1 km off a well");
        assertEquals(8, TripCost.base(P, 6000, 0, false), "6,000 blocks to a gate by a well");
        assertEquals(13, TripCost.base(P, 11000, 0, false), "11,000 blocks to a far well");
        assertEquals(14, TripCost.base(P, 4800, 1000, true), "Overworld to a star 4.8 km away, 1 km off a well");
        assertEquals(30, TripCost.base(P, 24000, 6000, false), "the far wastes: capped");
        int base = TripCost.base(P, 3240, 1000, false);
        assertEquals(10, TripCost.leader(P, base, true, 0), "riding a Drifter");
        assertEquals(4, TripCost.companion(P, base), "a friend pays half the base");
        assertEquals(2, TripCost.base(P, 0, 0, false), "never under the base");
        assertEquals(base + 2, TripCost.leader(P, base, false, 5), "leashed creatures: at most two count");
    }

    @Test
    void drainingIsEvenAndComplete() {
        int last = 0;
        for (int t = 0; t <= 40; t++) {
            int d = TripCost.drainedBy(8, t, 40);
            assertTrue(d >= last && d <= 8);
            last = d;
        }
        assertEquals(8, last);
        assertEquals(0, TripCost.drainedBy(0, 20, 40));
    }

    @Test
    void stormWallAndRing() {
        double[] w = TripCost.stormWall(100, 0, 0, 0, 1000, 5000, 0, 24);
        assertEquals(1024, w[0], 1e-6);
        assertEquals(0, w[1], 1e-6);
        for (int n = 2; n <= 4; n++) {
            for (int i = 1; i < n; i++) {
                double[] a = TripCost.ring(i, n, 2);
                assertTrue(Math.hypot(a[0], a[1]) >= 2 - 1e-6, "clear of the leader");
                for (int j = i + 1; j < n; j++) {
                    double[] b = TripCost.ring(j, n, 2);
                    assertTrue(Math.hypot(a[0] - b[0], a[1] - b[1]) >= 2 - 1e-6, "friends 2 apart");
                }
            }
        }
    }
}
