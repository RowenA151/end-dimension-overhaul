package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** The Breath Fen's hollows and looks (docs/20): pure maths. */
class BreathFenTest {
    private static final BreathFen.Settings S = BreathFen.Settings.DEFAULT;

    @Test
    void noHollowOutsideAPatchOnSmallIslandsOnARimOrUnderTheMask() {
        assertEquals(0, BreathFen.hollow(S, 0, 80, 80, 1, 1));
        assertEquals(0, BreathFen.hollow(S, -0.1, 80, 80, 1, 1));
        assertEquals(0, BreathFen.hollow(S, 1, 80, S.minRadius() - 1, 1, 1), "a small island was hollowed");
        assertEquals(0, BreathFen.hollow(S, 1, S.rimF() - 1, 80, 1, 1), "an island's rim was hollowed");
        assertEquals(0, BreathFen.hollow(S, 1, 80, 80, 0, 1), "a structure's clearance was hollowed");
    }

    @Test
    void theHollowIsAtMostMaxDepthAndDeepestInTheMiddleOfBigIslands() {
        double full = BreathFen.hollow(S, 1, 80, 200, 1, 1);
        assertEquals(S.maxDepth(), full, 1e-9);
        for (double d = 0; d <= 0.2; d += 0.001) {
            double h = BreathFen.hollow(S, d, 80, 200, 1, 0.7);
            assertTrue(h >= 0 && h <= S.maxDepth() + 1e-9);
            assertTrue(h <= BreathFen.hollow(S, d + 0.001, 80, 200, 1, 0.7) + 1e-9, "deeper in a patch is never shallower");
        }
        assertTrue(BreathFen.hollow(S, 1, 40, 200, 1, 1) < full, "a thin island's middle sinks as deep as a plateau");
        assertTrue(BreathFen.hollow(S, 1, 80, 40, 1, 1) < full, "a mid-size island sinks as deep as a big one");
        assertTrue(BreathFen.hollow(S, 1, 80, 200, 1, 0) < full, "the basins make no difference");
        assertEquals(5, BreathFen.blocks(4.6));
        assertEquals(0, BreathFen.blocks(0.4));
    }

    @Test
    void mossThinsTowardAPatchsEdge() {
        int deep = 0, edge = 0;
        for (int i = 0; i < 1000; i++) {
            double n = i / 1000.0;
            if (BreathFen.moss(1, 0.8, n)) deep++;
            if (BreathFen.moss(0.2, 0.8, n)) edge++;
        }
        assertTrue(deep > 700 && deep < 900, deep + " of 1000 deep in a patch");
        assertTrue(edge < deep / 2, "the moss does not thin toward the edge: " + edge);
        assertFalse(BreathFen.moss(0, 0.8, 0), "moss outside a fen");
    }

    @Test
    void theLookFollowsLifeWithAGapBetween() {
        assertEquals(BreathFen.Look.DEAD, BreathFen.look(0, 0.1, 0.3));
        assertEquals(BreathFen.Look.BETWEEN, BreathFen.look(0.2, 0.1, 0.3));
        assertEquals(BreathFen.Look.ALIVE, BreathFen.look(0.3, 0.1, 0.3));
        assertEquals(BreathFen.Look.ALIVE, BreathFen.look(1, 0.1, 0.3));
        int crumble = 0;
        java.util.Random r = new java.util.Random(1);
        for (int i = 0; i < 10000; i++) if (BreathFen.crumbles(r.nextDouble(), 0.35)) crumble++;
        assertTrue(crumble > 3200 && crumble < 3800, "crumble share " + crumble);
        assertFalse(BreathFen.crumbles(0.5, 0.35));
    }

    @Test
    void terracesAreWholeStepsThatNeverGetShallowerInward() {
        assertEquals(0, BreathFen.terraced(0, 8, 4, 2));
        assertEquals(8, BreathFen.terraced(8, 8, 4, 2));
        assertEquals(3, BreathFen.terraced(2.6, 8, 0, 2), "no steps: the plain rounded depth");
        java.util.Set<Integer> seen = new java.util.TreeSet<>();
        int last = 0;
        for (double h = 0; h <= 8; h += 0.01) {
            int t = BreathFen.terraced(h, 8, 4, 2);
            assertEquals(0, t % 2, "a terrace is a whole step");
            assertTrue(t >= last, "a deeper hollow made a shallower terrace");
            last = t;
            seen.add(t);
        }
        assertEquals(java.util.Set.of(0, 2, 4, 6, 8), seen, "four rings down to the floor");
    }
}
