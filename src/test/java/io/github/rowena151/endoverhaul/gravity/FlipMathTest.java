package io.github.rowena151.endoverhaul.gravity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FlipMathTest {
    @Test
    void aFieldHangsUnderItsCluster() {
        assertTrue(FlipMath.inField(0, -1, 0, 5, 10));
        assertTrue(FlipMath.inField(3, -10, 4, 5, 10));
        assertFalse(FlipMath.inField(0, 2, 0, 5, 10), "above the cluster");
        assertFalse(FlipMath.inField(0, -11, 0, 5, 10), "below the field");
        assertFalse(FlipMath.inField(4, -3, 4, 5, 10), "past the radius");
        assertFalse(FlipMath.inField(0, -1, 0, 0, 10));
    }

    @Test
    void gravityEasesOverWithoutASnap() {
        double g = 0;
        for (int i = 0; i < 7; i++) {
            g = FlipMath.ease(g, true, 8);
            assertTrue(g > FlipMath.FULL && g < 0, "eased in a step");
        }
        g = FlipMath.ease(g, true, 8);
        assertEquals(FlipMath.FULL, g, 1e-9);
        assertEquals(FlipMath.FULL + 0.25, FlipMath.ease(g, false, 8), 1e-9);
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
