package io.github.rowena151.endoverhaul.shell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SeekTest {
    private static final double MOST = Math.toRadians(14);

    private static double length(double[] v) {
        return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    }

    @Test
    void itTurnsOnlySoFarInATick() {
        double[] v = Seek.turn(1, 0, 0, 0, 0, 5, MOST, 1);
        assertEquals(MOST, Seek.angle(1, 0, 0, v[0], v[1], v[2]), 1e-9);
        assertTrue(v[2] > 0, "it turned the wrong way");
        assertEquals(0, v[1], 1e-9, "it left the plane of the turn");
    }

    @Test
    void itFliesStraightAtWhatIsAhead() {
        double[] v = Seek.turn(0.9, 0, 0, 10, 0.5, 0, MOST, 0.9);
        assertEquals(0, Seek.angle(v[0], v[1], v[2], 10, 0.5, 0), 1e-6);
        assertEquals(0.9, length(v), 0.01);
    }

    @Test
    void itSlowsInASharpTurnAndTurnsRoundFromStraightBehind() {
        double[] v = Seek.turn(1, 0, 0, -3, 0, 0, MOST, 1);
        assertEquals(0.5, length(v), 1e-9);
        assertEquals(MOST, Seek.angle(1, 0, 0, v[0], v[1], v[2]), 1e-6);
        v = Seek.turn(0, 1, 0, 0, -3, 0, MOST, 1);
        assertEquals(MOST, Seek.angle(0, 1, 0, v[0], v[1], v[2]), 1e-6);
    }

    /** From any side, at any distance a slingshot is used at, it gets there: it never circles. */
    @Test
    void itAlwaysGetsThere() {
        for (int a = 0; a < 360; a += 15)
            for (double far : new double[] {1.5, 3, 6, 15}) {
                double tx = Math.cos(Math.toRadians(a)) * far, tz = Math.sin(Math.toRadians(a)) * far, x = 0, z = 0, near = far;
                double[] v = {0.9, 0, 0};
                for (int t = 0; t < 100 && near > 0.6; t++) {
                    v = Seek.turn(v[0], v[1], v[2], tx - x, 0, tz - z, MOST, 0.9);
                    x += v[0];
                    z += v[2];
                    near = Math.min(near, Math.hypot(tx - x, tz - z));
                }
                assertTrue(near <= 0.6, "at " + a + " degrees, " + far + " blocks off it came no nearer than " + near);
            }
    }
}
