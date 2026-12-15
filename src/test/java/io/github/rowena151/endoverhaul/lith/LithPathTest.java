package io.github.rowena151.endoverhaul.lith;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LithPathTest {
    @Test
    void waitsCrossesWaitsAndComesBack() {
        // 100 blocks at 0.5 a tick: 200 ticks a crossing; 60-tick pauses; a 520-tick round trip.
        assertEquals(520, LithPath.period(100, 0.5, 60));
        assertEquals(LithPath.Dock.A, LithPath.at(100, 0.5, 60, 0).dock());
        assertEquals(LithPath.Dock.A, LithPath.at(100, 0.5, 60, 59).dock());
        LithPath.At mid = LithPath.at(100, 0.5, 60, 160);
        assertEquals(LithPath.Dock.NONE, mid.dock());
        assertEquals(0.5, mid.along(), 1e-9);
        assertTrue(mid.towardB());
        assertEquals(LithPath.Dock.B, LithPath.at(100, 0.5, 60, 260).dock());
        LithPath.At back = LithPath.at(100, 0.5, 60, 420);
        assertEquals(0.5, back.along(), 1e-9);
        assertFalse(back.towardB());
        assertEquals(LithPath.Dock.A, LithPath.at(100, 0.5, 60, 520).dock());
    }

    @Test
    void negativeClocksWrap() {
        assertEquals(LithPath.at(100, 0.5, 60, 100).along(), LithPath.at(100, 0.5, 60, 100 - 520 * 3).along(), 1e-9);
    }

    @Test
    void clockForRoundTrips() {
        for (double a : new double[] {0, 0.25, 0.5, 0.9, 1})
            for (boolean b : new boolean[] {true, false}) {
                long c = LithPath.clockFor(100, 0.5, 60, a, b);
                LithPath.At at = LithPath.at(100, 0.5, 60, c);
                assertEquals(a, at.along(), 0.01, "along " + a + " towardB " + b);
            }
    }
}
