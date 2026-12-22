package io.github.rowena151.endoverhaul.gravity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FlipMathTest {
    private static boolean down(double dx, double dy, double dz, double r, double len, double behind) {
        return FlipMath.inField(dx, dy, dz, 0, -1, 0, r, len, behind);
    }

    @Test
    void aFieldHangsUnderACrystalPointingDown() {
        assertTrue(down(0, -1, 0, 5, 10, 0));
        assertTrue(down(3, -10, 4, 5, 10, 0));
        assertFalse(down(0, 2, 0, 5, 10, 0), "above the cluster");
        assertTrue(down(0, 2, 0, 5, 10, 3), "just behind it, reaching back");
        assertFalse(down(0, 4, 0, 5, 10, 3), "too far behind");
        assertFalse(down(0, -11, 0, 5, 10, 0), "below the field");
        assertFalse(down(4, -3, 4, 5, 10, 0), "past the radius");
        assertFalse(down(0, -1, 0, 0, 10, 0));
    }

    @Test
    void aFieldRunsTheWayTheCrystalPoints() {
        assertTrue(FlipMath.inField(0, 9, 0, 0, 1, 0, 3, 10, 0), "up from a floor");
        assertFalse(FlipMath.inField(0, -2, 0, 0, 1, 0, 3, 10, 0), "under the floor");
        assertTrue(FlipMath.inField(9, 2, 0, 1, 0, 0, 3, 10, 0), "out from a wall");
        assertFalse(FlipMath.inField(-2, 0, 0, 1, 0, 0, 3, 10, 0), "behind the wall");
        assertFalse(FlipMath.inField(5, 4, 0, 1, 0, 0, 3, 10, 0), "beside the field");
    }

    @Test
    void gravityEasesOverWithoutASnap() {
        double g = 0;
        for (int i = 0; i < 7; i++) {
            g = FlipMath.ease(g, FlipMath.FULL, 8);
            assertTrue(g > FlipMath.FULL && g < 0, "eased in a step");
        }
        g = FlipMath.ease(g, FlipMath.FULL, 8);
        assertEquals(FlipMath.FULL, g, 1e-9);
        assertEquals(FlipMath.FULL + 0.25, FlipMath.ease(g, 0, 8), 1e-9);
    }

    /** Vanilla's motion (gravity 0.08, drag 0.98) through a long field with open sky over it: it bobs near the top, never flies off. */
    @Test
    void aFieldUnderOpenSkyBobsInsteadOfFlinging() {
        double y = 10, v = 0, mod = 0, top = 48, highest = 0, rise = 0;
        for (int t = 0; t < 2000; t++) {
            boolean in = y >= 0 && y <= top;
            mod = FlipMath.ease(mod, FlipMath.aim(in, rise, 0.9, 5), 8);
            y += v;
            rise = v;
            v = (v - 0.08 * (1 + mod)) * 0.98;
            highest = Math.max(highest, y);
            if (t > 200) assertTrue(y > top - 16, "it fell out of the loop: " + y);
        }
        assertTrue(highest < top + 10, "flung " + (highest - top) + " blocks over the field");
        assertTrue(FlipMath.COAST < -1, "coasting would turn the player back over");
    }

    /** A drop from as high as you like into a quiet cluster's field (34 blocks) is caught before the far end, and then bobs. */
    @Test
    void aFieldCatchesALongDrop() {
        for (double from : new double[] {40, 100, 300}) {
            double y = from, v = 0, mod = 0, top = 0, end = -34, rise = 0, lowest = 0;
            for (int t = 0; t < 1500; t++) {
                mod = FlipMath.ease(mod, FlipMath.aim(y >= end && y <= top, rise, 0.9, 5), 8);
                y += v;
                rise = v;
                v = (v - 0.08 * (1 + mod)) * 0.98;
                lowest = Math.min(lowest, y);
            }
            assertTrue(lowest > end, "dropped from " + from + " it fell out of the bottom: " + lowest);
            assertTrue(y > top - 16 && y < top + 16, "not bobbing at the top: " + y);
        }
    }

    @Test
    void theCameraRollsOverInItsTicks() {
        float r = 0;
        for (int i = 0; i < 6; i++) r = FlipMath.roll(r, true, 6);
        assertEquals(180F, r, 1e-4);
        assertEquals(150F, FlipMath.roll(r, false, 6), 1e-4);
    }

    @Test
    void eyesAndQuietFields() {
        assertEquals(0.18F, FlipMath.flippedEye(1.8F, 1.62F), 1e-5);
        assertEquals(0.66, FlipMath.lifeScale(0, 0.66), 1e-9);
        assertEquals(1.0, FlipMath.lifeScale(1, 0.66), 1e-9);
    }
}
