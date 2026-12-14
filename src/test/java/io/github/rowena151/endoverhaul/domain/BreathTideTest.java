package io.github.rowena151.endoverhaul.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BreathTideTest {
    @Test
    void highestAtFullMoonLowestAtNewMoon() {
        // Moon phase 0 (full) is overhead at day time 18000; phase 4 (new) four days later.
        assertEquals(176, BreathTide.height(18000, 160, 16), 1e-9);
        assertEquals(144, BreathTide.height(18000 + 4 * 24000, 160, 16), 1e-9);
    }

    @Test
    void slidesWithinTheRangeAndRepeatsEveryCycle() {
        for (long t = 0; t < BreathTide.CYCLE; t += 1000) {
            double h = BreathTide.height(t, 160, 16);
            assertTrue(h >= 144 - 1e-9 && h <= 176 + 1e-9, "height " + h + " at " + t);
            assertEquals(h, BreathTide.height(t + 3 * BreathTide.CYCLE, 160, 16), 1e-9);
        }
        assertEquals(160, BreathTide.height(18000 + 2 * 24000, 160, 16), 1e-9);
    }

    @Test
    void noAmplitudeMeansAFlatLayer() {
        assertEquals(150, BreathTide.height(123456, 150, 0), 1e-9);
    }
}
