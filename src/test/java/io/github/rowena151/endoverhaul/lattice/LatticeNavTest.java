package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LatticeNavTest {
    private static final LatticeNav.Params P = new LatticeNav.Params(51.2, 0.64, 1.28, 64, 0);

    private static LatticeNav.State from(LatticeStar s) {
        return new LatticeNav.State(s.x() + 0.5, s.z() + 0.5, 0, 0, 0, false, s.x(), s.z());
    }

    private static int ticksTo(LatticeStar home, LatticeStar far, LatticeNav.Params p, int max) {
        var s = from(home);
        for (int t = 1; t <= max; t++) {
            var st = LatticeNav.step(s, far, p);
            if (st.arrived()) return t;
            s = st.state();
        }
        return -1;
    }

    @Test
    void aGuidedTripCarriesYouToItsStar() {
        int ticks = ticksTo(new LatticeStar(0, 0), new LatticeStar(200_000, 3_000), P, 20 * 60 * 10);
        // About 1,024 End blocks a second once at speed: 200,000 blocks in a little over 3 minutes.
        assertTrue(ticks > 20 * 190 && ticks < 20 * 210, "took " + ticks + " ticks");
    }

    @Test
    void cruiseMakesAFarStarASecondsTrip() {
        int ticks = ticksTo(new LatticeStar(0, 0), new LatticeStar(48_000, 3_000), new LatticeNav.Params(51.2, 0.64, 1.28, 64, 60), 20 * 60);
        assertTrue(ticks > 0 && ticks < 20 * 15, "took " + ticks + " ticks");
    }

    @Test
    void withNoStarATravellerSlowsToAStop() {
        var s = new LatticeNav.State(5000, 0, 1, 0, 51.2, true, 0, 0);
        for (int i = 0; i < 60; i++) {
            var st = LatticeNav.step(s, null, P);
            assertFalse(st.arrived());
            s = st.state();
        }
        assertEquals(0, s.speed(), 1e-9);
    }

    @Test
    void segmentDistanceCatchesAFastPass() {
        assertEquals(10, LatticeNav.segmentDistance(-100, 0, 100, 0, 0, 10), 1e-9);
        assertEquals(Math.hypot(50, 10), LatticeNav.segmentDistance(-100, 0, -50, 0, 0, 10), 1e-9);
    }
}
