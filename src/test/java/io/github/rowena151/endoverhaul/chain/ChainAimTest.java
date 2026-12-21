package io.github.rowena151.endoverhaul.chain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChainAimTest {
    private static double angle(double[] a, double[] b) {
        double dot = a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
        double la = Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]), lb = Math.sqrt(b[0] * b[0] + b[1] * b[1] + b[2] * b[2]);
        return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dot / la / lb))));
    }

    @Test
    void aSmallTurnIsTakenWhole() {
        double[] got = ChainAim.turn(new double[] {1, 0, 0}, new double[] {1, 0.02, 0}, 3);
        assertTrue(angle(got, new double[] {1, 0.02, 0}) < 1e-6);
    }

    @Test
    void aSharpTurnIsLimited() {
        double[] got = ChainAim.turn(new double[] {1, 0, 0}, new double[] {0, 0, 1}, 3);
        assertEquals(3.0, angle(got, new double[] {1, 0, 0}), 1e-6);
        assertEquals(1.0, Math.sqrt(got[0] * got[0] + got[1] * got[1] + got[2] * got[2]), 1e-9);
    }

    @Test
    void aStillChainTakesItsAimAtOnce() {
        double[] got = ChainAim.turn(new double[] {0, 0, 0}, new double[] {0, -5, 0}, 3);
        assertEquals(-1.0, got[1], 1e-9);
    }
}
