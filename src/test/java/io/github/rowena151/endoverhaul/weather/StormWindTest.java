package io.github.rowena151.endoverhaul.weather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StormWindTest {
    @Test
    void theWindBlowsInTowardTheEyrie() {
        for (int a = 0; a < 360; a += 15) {
            double x = Math.cos(Math.toRadians(a)) * 700, z = Math.sin(Math.toRadians(a)) * 700;
            double[] d = StormWind.direction(x, z, 0.35);
            assertEquals(1, Math.hypot(d[0], d[1]), 1.0E-9);
            assertTrue(Math.hypot(x + d[0] * 50, z + d[1] * 50) < 660, "inward at " + a);
        }
    }

    @Test
    void itComesInGustsWithLullsBetween() {
        double most = 0, still = 0;
        for (int t = 0; t < 3000; t++) {
            double g = StormWind.gust(300, 100, t);
            assertTrue(g >= 0 && g <= 1);
            most = Math.max(most, g);
            if (g < 0.02) still++;
        }
        assertTrue(most > 0.8, "a strong gust: " + most);
        assertTrue(still > 500 && still < 1500, "lulls: " + still);
    }

    /** A gust reaches a spot nearer the Eyrie later: it rolls in with the wind. */
    @Test
    void gustsRollInward() {
        double lag = 45 / StormWind.REACH * StormWind.PERIOD;
        for (int t = 0; t < 600; t += 7) assertEquals(StormWind.gust(345, 0, t), StormWind.gust(300, 0, t + lag), 1.0E-6);
    }
}
