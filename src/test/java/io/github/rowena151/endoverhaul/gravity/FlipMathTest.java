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
            g = FlipMath.ease(g, true, 8);
            assertTrue(g > FlipMath.FULL && g < 0, "eased in a step");
        }
        g = FlipMath.ease(g, true, 8);
        assertEquals(FlipMath.FULL, g, 1e-9);
        assertEquals(FlipMath.FULL + 0.25, FlipMath.ease(g, false, 8), 1e-9);
    }

    /**
     * Vanilla's motion (gravity 0.08, drag 0.98) through a field from {@code end} up to 0, dropped from {@code from}, with the
     * server's say {@code lag} ticks late each way: {lowest, highest once caught, last}.
     */
    private static double[] ride(double from, double end, int lag) {
        double y = from, v = 0, mod = 0, lowest = from, highest = -1e9;
        double[] ys = new double[3000], mods = new double[3000];
        for (int t = 0; t < 3000; t++) {
            ys[t] = y;
            double seen = ys[Math.max(0, t - lag)], before = ys[Math.max(0, t - lag - 1)];
            boolean in = seen >= end && seen <= 0;
            mod = FlipMath.ease(mod, in, in ? FlipMath.easeTicks(seen - before, 0.9, 8) : 8);
            mods[t] = mod;
            double g = 0.08 * (1 + mods[Math.max(0, t - lag)]);
            if (g < 0) v = FlipMath.speed(v, 0.9, 0.4);
            y += v;
            v = (v - g) * 0.98;
            lowest = Math.min(lowest, y);
            if (v > 0) highest = Math.max(highest, y);
        }
        return new double[] {lowest, highest, y};
    }

    /** However late the server's word comes, a field under open sky bobs you near its top and never flings you off. */
    @Test
    void aFieldUnderOpenSkyBobsInsteadOfFlinging() {
        for (int lag = 0; lag <= 3; lag++) {
            double[] r = ride(-40, -48, lag);
            assertTrue(r[1] < 18, "flung " + r[1] + " blocks over the field, lag " + lag);
            assertTrue(r[2] > -20, "it fell out of the loop: " + r[2]);
        }
        assertEquals(0.9, FlipMath.speed(3, 0.9, 0.4), 1e-9);
        assertEquals(3, FlipMath.speed(3, 0, 0.4), 1e-9, "no cap");
        assertEquals(-0.62, FlipMath.speed(-0.62, 0.5, 0.4), 1e-9, "a jump off the ceiling was braked");
    }

    /** A drop from as high as you like is caught before the far end: a quiet cluster's 34 blocks with 200 ms of lag, a home field's 24 with none. */
    @Test
    void aFieldCatchesALongDrop() {
        for (double from : new double[] {40, 100, 300}) {
            for (int lag = 0; lag <= 2; lag++) {
                double low = ride(from, -34, lag)[0];
                assertTrue(low > -34, "dropped from " + from + " with lag " + lag + " it fell out of the bottom: " + low);
            }
            assertTrue(ride(from, -24, 0)[0] > -24, "a home field missed a drop from " + from);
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
