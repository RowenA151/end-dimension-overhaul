package io.github.rowena151.endoverhaul.enhance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EnhanceMathTest {
    @Test
    void aThrowRisesAsFarAsAsked() {
        for (double gravity : new double[] {0.03, 0.08, 0.16})
            for (double blocks : new double[] {0.5, 3, 6, 10, 18}) assertEquals(blocks, EnhanceMath.rise(EnhanceMath.speedFor(blocks, gravity), gravity), 0.02);
        assertEquals(1.25, EnhanceMath.rise(0.42, 0.08), 0.02); // an ordinary jump
    }

    @Test
    void aGlancedShotKeepsItsSpeedAndNeverComesBack() {
        double[][] from = {{-1, 0, 0}, {-1, 0, 0.3}, {-0.7, 0.7, 0}, {-1, 0.1, -0.9}};
        for (double[] n : from) {
            double[] off = EnhanceMath.glance(2, 0, 0, n[0], n[1], n[2]);
            assertEquals(2, Math.sqrt(off[0] * off[0] + off[1] * off[1] + off[2] * off[2]), 1.0E-6);
            double out = off[0] * n[0] + off[1] * n[1] + off[2] * n[2];
            assertTrue(out > -1.0E-6, "it still goes into the body");
            assertTrue(off[0] >= -1.0E-6, "it flies back to the shooter");
        }
    }
}
