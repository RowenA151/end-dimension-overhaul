package io.github.rowena151.endoverhaul.ground;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GroundMathTest {
    @Test
    void soilRunsFromEndStoneAtTheEdgeToLoamInside() {
        assertEquals(GroundMath.Soil.END_STONE, GroundMath.soil(0, 400, 0, 0.35));
        assertEquals(GroundMath.Soil.END_STONE, GroundMath.soil(-50, 400, 1, 0.35), "outside the Grove");
        assertEquals(GroundMath.Soil.END_STONE, GroundMath.soil(40, 400, 0, 0.35));
        assertEquals(GroundMath.Soil.CRUSTED, GroundMath.soil(120, 400, 0, 0.35));
        assertEquals(GroundMath.Soil.PEBBLED, GroundMath.soil(200, 400, 0, 0.35));
        assertEquals(GroundMath.Soil.LOAM, GroundMath.soil(300, 400, 0, 0.35));
        assertEquals(GroundMath.Soil.LOAM, GroundMath.soil(4000, 400, -1, 0.35), "deep inside, loam whatever the noise");
        // The order never goes backwards as you walk in.
        int last = 0;
        for (int d = 0; d < 600; d += 5) {
            int b = GroundMath.soil(d, 400, 0, 0.35).ordinal();
            assertTrue(b >= last, "soil band went back at " + d);
            last = b;
        }
    }

    @Test
    void noiseIsSmoothBoundedAndSeeded() {
        for (int x = -100; x < 100; x += 7)
            for (int z = -100; z < 100; z += 11) {
                double n = GroundMath.noise(42, x, z, 24);
                assertTrue(n >= -1 && n <= 1);
                assertTrue(Math.abs(n - GroundMath.noise(42, x + 1, z, 24)) < 0.2, "noise jumps at " + x + "," + z);
                assertEquals(n, GroundMath.noise(42, x, z, 24));
            }
        assertTrue(GroundMath.noise(1, 5, 5, 24) != GroundMath.noise(2, 5, 5, 24));
    }

    @Test
    void slateDepthStaysWithinItsJitter() {
        for (int x = 0; x < 50; x++) {
            int d = GroundMath.slateDepth(9, x, -x, 10, 3);
            assertTrue(d >= 7 && d <= 13, "depth " + d);
        }
        assertEquals(10, GroundMath.slateDepth(9, 1, 1, 10, 0));
    }

    @Test
    void scorchedRingsComeAndGoAndStopAtTheRadius() {
        int on = 0, off = 0;
        for (double d = 0; d < 30; d += 0.5) {
            if (GroundMath.scorched(d, 30, 7, 0.5, 0.5)) on++;
            else off++;
        }
        assertTrue(on > 10 && off > 10, on + " scorched, " + off + " not");
        assertTrue(!GroundMath.scorched(31, 30, 7, 1.0, 0.5));
        assertTrue(!GroundMath.scorched(5, 30, 7, 0.0, 0.5));
    }
}
