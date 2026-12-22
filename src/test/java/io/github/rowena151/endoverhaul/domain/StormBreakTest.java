package io.github.rowena151.endoverhaul.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.domain.StormBreak.Phase;
import io.github.rowena151.endoverhaul.domain.StormBreak.Sky;
import org.junit.jupiter.api.Test;

class StormBreakTest {
    private static final StormBreak.Params P = StormBreak.Params.DEFAULT;
    private static final double R = 1600;

    @Test
    void aWholeStormIsWholeEverywhere() {
        Sky s = StormBreak.sky(Phase.WHOLE, 1.0E9, P);
        for (double d = 0; d <= R; d += 50) assertEquals(1, StormBreak.at(s, d, R, P));
    }

    /** The kill itself changes nothing yet; then the hole opens from the Eyrie out, never closing on the way. */
    @Test
    void theHoleOpensFromTheEyrieOutward() {
        Sky first = StormBreak.sky(Phase.BREAKING, 0, P);
        for (double d = 0; d <= R; d += 50) assertEquals(1, StormBreak.at(first, d, R, P), 1.0E-9);
        double[] last = new double[33];
        java.util.Arrays.fill(last, 1);
        for (int t = 100; t <= P.breakTicks(); t += 100) {
            Sky s = StormBreak.sky(Phase.BREAKING, t, P);
            double nearer = -1;
            for (int i = 0; i <= 32; i++) {
                double v = StormBreak.at(s, i * 50, R, P);
                assertTrue(v >= nearer - 1.0E-9, "thinner toward the Eyrie");
                assertTrue(v <= last[i] + 1.0E-9, "never thicker again");
                nearer = v;
                last[i] = v;
            }
        }
        assertTrue(last[32] < 0.25, "past the rim at the end: " + last[32]);
    }

    @Test
    void theScrapsThinAwayWithTheLife() {
        double soon = StormBreak.at(StormBreak.sky(Phase.BREAKING, P.breakTicks(), P), 100, R, P);
        double late = StormBreak.at(StormBreak.sky(Phase.BREAKING, P.fadeTicks() * 0.9, P), 100, R, P);
        assertTrue(soon > late && late > 0);
        assertTrue(StormBreak.shows(P.fadeTicks() - 1, P));
        assertFalse(StormBreak.shows(P.fadeTicks(), P));
        assertEquals(0, StormBreak.at(StormBreak.sky(Phase.BREAKING, P.fadeTicks(), P), R, R, P), 1.0E-9);
    }

    @Test
    void aReturnClosesFromTheRimIn() {
        Sky half = StormBreak.sky(Phase.GATHERING, P.gatherTicks() * 0.5, P);
        assertEquals(1, StormBreak.at(half, R, R, P), 1.0E-9);
        assertTrue(StormBreak.at(half, 0, R, P) < 0.3);
        assertTrue(StormBreak.sky(Phase.GATHERING, P.gatherTicks(), P).whole());
    }

    @Test
    void onlyTheTornEdgeFlickers() {
        Sky half = StormBreak.sky(Phase.BREAKING, P.breakTicks() * 0.5, P);
        double edge = StormBreak.edgeAt(half, R, P);
        assertTrue(StormBreak.rim(half, edge + P.edge() * 0.5, R, P) > 0.9);
        assertEquals(0, StormBreak.rim(half, 0, R, P));
        assertEquals(0, StormBreak.rim(half, R, R, P));
        assertEquals(0, StormBreak.rim(Sky.WHOLE, 0, R, P));
    }

    @Test
    void zeroTimesTurnItAtOnce() {
        StormBreak.Params p = new StormBreak.Params(0, 0, 0, 0, 180);
        assertEquals(0, StormBreak.at(StormBreak.sky(Phase.BREAKING, 0, p), 0, R, p), 1.0E-9);
        assertTrue(StormBreak.sky(Phase.GATHERING, 0, p).whole());
        assertFalse(StormBreak.shows(0, p));
    }
}
