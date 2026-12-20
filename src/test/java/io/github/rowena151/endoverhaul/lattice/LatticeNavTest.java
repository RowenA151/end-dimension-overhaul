package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LatticeNavTest {
    private static final LatticeNav.Flight F = new LatticeNav.Flight(160, 320, 5);

    private static LatticeNav.State at(int x, int z) {
        return new LatticeNav.State(x + 0.5, z + 0.5, 0, 0, 0, false, x, z);
    }

    @Test
    void aFlightLastsSecondsHoweverNearOrFar() {
        // 2026-12-20 "even the liquid instantly forces you to exit": a trip to a well next door still lasts 8 s,
        // one across the End no more than 16.
        assertEquals(160, F.ticks(0));
        assertEquals(160, F.ticks(40));
        assertEquals(170, F.ticks(2_000));
        assertEquals(320, F.ticks(200_000));
    }

    @Test
    void aFlightStartsAtTheEntryAndEndsAtTheStar() {
        var s = at(0, 0);
        int total = F.ticks(48_000);
        var start = LatticeNav.flown(s, 48_000, 3_000, 0, total);
        assertEquals(0.5, start.x(), 1e-9);
        assertEquals(0, start.speed(), 1e-9);
        var end = LatticeNav.flown(s, 48_000, 3_000, total, total);
        assertEquals(48_000.5, end.x(), 1e-6);
        assertEquals(3_000.5, end.z(), 1e-6);
    }

    @Test
    void aFlightEasesInAndOutAndNeverTurnsBack() {
        int total = 200;
        double last = 0, top = 0;
        for (int t = 1; t <= total; t++) {
            var st = LatticeNav.flown(at(0, 0), 10_000, 0, t, total);
            assertTrue(st.x() >= last - 1e-9, "went back at tick " + t);
            last = st.x();
            top = Math.max(top, st.speed());
        }
        assertTrue(LatticeNav.flown(at(0, 0), 10_000, 0, 1, total).speed() < top / 20, "no ease in");
        assertTrue(LatticeNav.flown(at(0, 0), 10_000, 0, total, total).speed() < top / 20, "no ease out");
        assertEquals(LatticeNav.topSpeed(10_000, total), top, top * 0.01);
    }
}
