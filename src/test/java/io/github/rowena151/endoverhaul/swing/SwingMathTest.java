package io.github.rowena151.endoverhaul.swing;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SwingMathTest {
    @Test
    void theRopeHoldsItsLength() {
        double[] pos = {0, -12, 0}, vel = {0.3, -0.5, 0};
        assertTrue(SwingMath.constrain(pos, vel, 0, 0, 0, 10));
        assertEquals(10, Math.sqrt(pos[0] * pos[0] + pos[1] * pos[1] + pos[2] * pos[2]), 1e-9);
        assertEquals(0, vel[1], 1e-9, "the outward (downward) speed is taken off");
        assertEquals(0.3, vel[0], 1e-9, "the speed across the rope is kept");
    }

    @Test
    void aSlackRopeNeverPulls() {
        double[] pos = {3, -4, 0}, vel = {0.2, -0.1, 0.05};
        assertFalse(SwingMath.constrain(pos, vel, 0, 0, 0, 10));
        assertArrayEquals(new double[] {3, -4, 0}, pos);
        assertArrayEquals(new double[] {0.2, -0.1, 0.05}, vel);
    }

    @Test
    void inwardSpeedIsNeverTakenOrAdded() {
        double[] pos = {0, -11, 0}, vel = {0, 0.4, 0};
        SwingMath.constrain(pos, vel, 0, 0, 0, 10);
        assertEquals(0.4, vel[1], 1e-9, "moving toward the anchor is left alone");
    }

    @Test
    void aPumpOnlyAddsSwing() {
        double[] pos = {0, -10, 0}, vel = {0, 0, 0};
        SwingMath.pump(vel, pos, 0, 0, 0, 1, 0, 0.01);
        assertEquals(0.01, vel[0], 1e-9);
        assertEquals(0, vel[1], 1e-9);
        // Pushing straight along the rope (here, toward the anchor from the side) does nothing.
        double[] side = {10, 0, 0}, v2 = {0, 0, 0};
        SwingMath.pump(v2, side, 0, 0, 0, -1, 0, 0.01);
        assertArrayEquals(new double[] {0, 0, 0}, v2, 1e-12);
    }

    @Test
    void speedIsCapped() {
        double[] v = {3, 4, 0};
        SwingMath.cap(v, 1.4);
        assertEquals(1.4, Math.sqrt(v[0] * v[0] + v[1] * v[1]), 1e-9);
    }

    @Test
    void ropeLengthAndCatchWear() {
        assertEquals(2, SwingMath.clampLength(0.5, 2, 32));
        assertEquals(32, SwingMath.clampLength(40, 2, 32));
        assertEquals(0, SwingMath.catchWear(0, 0.08, 1));
        // 20 blocks at vanilla gravity: sqrt(3.2) = 1.79 b/t, three half-steps.
        assertEquals(3, SwingMath.catchWear(20, 0.08, 1));
    }

    @Test
    void aPumpNeverSwingsYouAboveTheAnchor() {
        // 5 below the anchor at g 0.08: enough speed to climb back up 5 and no more.
        assertEquals(Math.sqrt(2 * 0.08 * 5), SwingMath.pumpCeiling(new double[] {0, 5, 0}, 10, 0.08), 1e-9);
        assertEquals(0, SwingMath.pumpCeiling(new double[] {0, 10, 0}, 10, 0.08));
        assertEquals(0, SwingMath.pumpCeiling(new double[] {0, 12, 0}, 10, 0.08));
        // Flipped gravity: "below" is above.
        assertEquals(Math.sqrt(2 * 0.08 * 4), SwingMath.pumpCeiling(new double[] {0, 14, 0}, 10, -0.08), 1e-9);
        assertEquals(0, SwingMath.pumpCeiling(new double[] {0, 6, 0}, 10, -0.08));
    }
}
