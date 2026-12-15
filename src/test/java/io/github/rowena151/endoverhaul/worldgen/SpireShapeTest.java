package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpireShapeTest {
    @Test
    void sizesStayInRangeAndLeanIsBounded() {
        for (long h = 1; h < 500; h++) {
            SpireShape s = SpireShape.of(h * 0x9E3779B97F4A7C15L, 100, -200, 54, 7, 13, 34, 62);
            assertTrue(s.radius() >= 7 && s.radius() <= 13, "radius " + s.radius());
            assertTrue(s.height() >= 34 && s.height() <= 62, "height " + s.height());
            assertTrue(Math.hypot(s.leanX(), s.leanZ()) <= 0.2 * s.height() + 1e-9);
            assertTrue(s.reach() <= 13 * SpireShape.BULGE + 0.2 * 62 + 1e-9);
        }
    }

    @Test
    void solidOnItsAxisFromRootToNearTheTipAndEmptyOutside() {
        for (long h = 1; h < 200; h++) {
            SpireShape s = SpireShape.of(h * 0xC2B2AE3D27D4EB4FL, 0, 0, 54, 7, 13, 34, 62);
            for (int y = 54 - SpireShape.ROOT; y <= 54 + (int) (s.height() * 0.8); y++) {
                double t = Math.max(0, y - 54) / s.height();
                assertTrue(s.density((int) Math.round(s.leanX() * t), y, (int) Math.round(s.leanZ() * t)) > 0, "hollow axis at y " + y + " of " + s);
            }
            assertEquals(-1, s.density(0, 54 - SpireShape.ROOT - 1, 0));
            assertEquals(-1, s.density((int) (s.leanX()), 54 + (int) s.height() + 1, (int) s.leanZ()));
            // Nothing past its reach, at any height.
            int far = (int) Math.ceil(s.reach()) + 1;
            for (int y = 30; y < 128; y += 3)
                for (int a = 0; a < 16; a++)
                    assertTrue(s.density((int) Math.round(Math.cos(a * 0.4) * far), y, (int) Math.round(Math.sin(a * 0.4) * far)) <= 0);
        }
    }

    @Test
    void narrowsTowardTheTip() {
        SpireShape s = new SpireShape(0, 0, 54, 12, 50, 0, 0, 0);
        int low = width(s, 56), high = width(s, 95);
        assertTrue(low > high && high >= 1, low + " then " + high);
    }

    private static int width(SpireShape s, int y) {
        int n = 0;
        for (int x = -20; x <= 20; x++) if (s.density(x, y, 0) > 0) n++;
        return n;
    }
}
