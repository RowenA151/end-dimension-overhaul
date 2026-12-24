package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RoughShapesTest {
    @Test
    void shearLiftsOneSideOnlyAndStepsDownAtItsReach() {
        RoughShapes.Shear s = new RoughShapes.Shear(0.5, 0.5, 1, 0, 5, 40, 2.6);
        assertEquals(5, s.shift(10, 0), "raised side, well inside");
        assertEquals(0, s.shift(-10, 0), "other side stays");
        assertEquals(0, s.shift(45, 0), "past the reach");
        int prev = 5;
        for (int x = 28; x < 40; x++) { // the falloff never rises and ends at 0
            int v = s.shift(x, 0);
            assertTrue(v <= prev && v >= 0, "x " + x + ": " + v);
            prev = v;
        }
        assertEquals(0, s.shift(39, 0));
    }

    @Test
    void shearIsDeterministicAndInRange() {
        for (int i = -20; i < 20; i++) {
            RoughShapes.Shear a = RoughShapes.shear(42L, i, i * 3, 96, 72, 2, 6, 2.6), b = RoughShapes.shear(42L, i, i * 3, 96, 72, 2, 6, 2.6);
            assertEquals(a, b);
            assertTrue(a.rise() >= 2 && a.rise() <= 6, "rise " + a.rise());
            assertTrue(a.cx() >= i * 96 && a.cx() < (i + 1) * 96, "centre in its cell");
            assertEquals(1.0, a.nx() * a.nx() + a.nz() * a.nz(), 1e-9);
        }
        assertEquals(RoughShapes.shearRoll(7, 1, 2), RoughShapes.shearRoll(7, 1, 2));
    }

    @Test
    void terraceOnlyCuts() {
        for (int top = -64; top < 200; top++) {
            int t = RoughShapes.terrace(top, 3);
            assertTrue(t <= top && top - t < 3 && Math.floorMod(t, 3) == 0, top + " -> " + t);
        }
        assertEquals(17, RoughShapes.terrace(17, 1));
    }

    @Test
    void craterIsABowl() {
        assertEquals(4, RoughShapes.craterDepth(0, 4, 4));
        assertEquals(0, RoughShapes.craterDepth(4, 4, 4));
        assertTrue(RoughShapes.craterDepth(2, 4, 4) < 4 && RoughShapes.craterDepth(2, 4, 4) > 0);
    }
}
