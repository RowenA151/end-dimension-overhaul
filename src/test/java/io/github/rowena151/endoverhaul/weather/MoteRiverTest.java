package io.github.rowena151.endoverhaul.weather;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MoteRiverTest {
    @Test
    void aMoteFollowingTheFlowStaysInItsRiver() {
        // Start in the middle of a river and drift 400 steps of 0.05 blocks: the phase barely changes.
        double x = 0, z = 0, t = 0;
        double start = MoteRiver.phase(x, z, t);
        for (int i = 0; i < 400; i++) {
            double[] f = MoteRiver.flow(x, z, t);
            x += f[0] * 0.05;
            z += f[1] * 0.05;
        }
        assertEquals(start, MoteRiver.phase(x, z, t), 0.05);
        assertTrue(MoteRiver.inRiver(x, z, t) > 0.99);
        assertTrue(Math.hypot(x, z) > 15, "it went nowhere");
    }

    @Test
    void flowIsAUnitVectorAndRiversHaveGaps() {
        double[] f = MoteRiver.flow(13, -40, 5);
        assertEquals(1.0, Math.hypot(f[0], f[1]), 1e-9);
        assertEquals(0.0, MoteRiver.inRiver(Math.PI / MoteRiver.K, 0, 0), 1e-9);
    }
}
