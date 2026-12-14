package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EggPulseTest {
    @Test
    void fasterAsYouApproach() {
        assertEquals(-1, EggPulse.interval(-1, 64, 4096, 8, 80), "no dragon, no pulse");
        assertEquals(8, EggPulse.interval(10, 64, 4096, 8, 80));
        assertEquals(80, EggPulse.interval(10000, 64, 4096, 8, 80));
        int prev = 0;
        for (int d = 0; d <= 5000; d += 100) {
            int i = EggPulse.interval(d, 64, 4096, 8, 80);
            assertTrue(i >= prev, "faster farther at " + d);
            assertTrue(i >= 8 && i <= 80);
            prev = i;
        }
        assertEquals(8, EggPulse.interval(0, 64, 4096, 8, 80));
        assertEquals(80, EggPulse.interval(4096, 64, 4096, 8, 80));
        assertEquals(80, EggPulse.interval(65, 64, 65, 8, 80), "adjacent near and far");
        assertEquals(20, EggPulse.interval(2000, 64, 4096, 20, 20));
        assertEquals(44, EggPulse.interval(64 + (4096 - 64) / 2.0, 64, 4096, 8, 80));
    }
}
