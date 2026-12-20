package io.github.rowena151.endoverhaul.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class StormWallTest {
    private static final StormWall.Params P = StormWall.Params.DEFAULT;
    private static final double R = 6720;

    /** The far wall is for the domain's edge and outside it; deep inside, the deck's cells fill the sky as before. */
    @Test
    void theWallShowsOnlyNearTheRimAndOutside() {
        assertEquals(0, StormWall.presence(860, R, P), 1e-9, "over the heart (the from-above and from-below views)");
        assertEquals(0, StormWall.presence(R - P.inner(), R, P), 1e-9);
        assertEquals(1, StormWall.presence(R - 40, R, P), 1e-9, "at the dome's edge");
        assertEquals(1, StormWall.presence(R + 160, R, P), 1e-9, "outside");
    }

    /** Rowen: the storm seen from outside was a few faint dots. From outside there must be a full bank of cloud. */
    @Test
    void fromOutsideABankOfMassesFillsTheViewAndHeapsInward() {
        List<StormWall.Mass> m = StormWall.masses(42, -R - 160, 0, R, 160, 1.0, 110, P);
        assertTrue(m.size() > 150, "masses: " + m.size());
        assertTrue(m.size() < 3200, "kept cheap: " + m.size()); // the draw is capped at half of deckMaxPuffs anyway
        double nearTop = 0, farTop = 0;
        for (StormWall.Mass a : m) {
            assertTrue(Math.hypot(a.x(), a.z()) <= R + P.spacing() * 8, "inside the domain");
            assertTrue(a.y() < P.height() * 2, "on the deck, not a ball standing over it: " + a.y());
            double d = Math.hypot(a.x() + R + 160, a.z());
            assertTrue(d <= P.reach() + P.spacing() * 8 && d >= 0, "within reach: " + d);
            assertTrue(a.weight() > 0 && a.weight() <= 1);
            if (a.heap() && Math.abs(a.z()) < 400) {
                double in = R - Math.hypot(a.x(), a.z());
                if (in < 200) nearTop = Math.max(nearTop, a.y());
                if (in > 1200) farTop = Math.max(farTop, a.y());
            }
        }
        assertTrue(farTop > nearTop, "heaped toward the heart: " + nearTop + " -> " + farTop);
        assertEquals(m, StormWall.masses(42, -R - 160, 0, R, 160, 1.0, 110, P), "deterministic");
    }

    @Test
    void calmAirIsSparserAndLowerAndNoneWithoutAStorm() {
        var full = StormWall.masses(7, -R - 100, 0, R, 160, 1.0, 110, P);
        var calm = StormWall.masses(7, -R - 100, 0, R, 160, 0.25, 110, P);
        assertTrue(calm.size() < full.size() * 0.75, calm.size() + " vs " + full.size());
        double fullTop = full.stream().mapToDouble(StormWall.Mass::y).max().orElse(0), calmTop = calm.stream().mapToDouble(StormWall.Mass::y).max().orElse(0);
        assertTrue(calmTop < fullTop);
        assertTrue(StormWall.masses(7, -R - 100, 0, R, 160, 0.0, 110, P).isEmpty());
    }

    @Test
    void nothingBeyondReach() {
        assertTrue(StormWall.masses(7, -R - P.reach() - 50, 0, R, 160, 1.0, 110, P).isEmpty());
    }
}
