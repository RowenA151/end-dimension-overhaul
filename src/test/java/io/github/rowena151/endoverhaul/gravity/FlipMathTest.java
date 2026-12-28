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
    void aBeamOnItsSideSlowsToADriftWhereItEnds() {
        assertEquals(0.8, FlipMath.push(30, 0.8), 1e-9);
        assertTrue(FlipMath.push(2, 0.8) < 0.4, "it flings them over the end");
        assertTrue(FlipMath.push(0, 0.8) > 0 && FlipMath.push(0, 0.8) < 0.1, "it holds them there, or throws them");
        double left = 40;
        int ticks = 0;
        for (; left > 0 && ticks < 400; ticks++) left -= FlipMath.push(left, 0.8);
        assertTrue(ticks < 120 && left > -0.2, "40 blocks took " + ticks + " ticks, and it ended " + -left + " past the end");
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

    /** {vx, vy, height gained} after {@code ticks} of gliding along +x at {@code pitch} degrees (vanilla's: up is negative) in a field, from {vx, vy}. */
    private static double[] fly(double vx, double vy, double pitch, int ticks) {
        double p = Math.toRadians(pitch), h = 0;
        double[] v = {vx, vy, 0};
        for (int t = 0; t < ticks; t++) {
            v = FlipMath.glide(v[0], v[1], v[2], Math.cos(p), -Math.sin(p), 0, 0.08, 1.6);
            h += v[1];
        }
        return new double[] {v[0], v[1], h};
    }

    @Test
    void aFieldTurnsAGlideUpsideDown() {
        // one tick of vanilla's glide by hand, at 30 degrees down and 1 block a tick, mirrored
        double c = Math.cos(Math.toRadians(30)), y = -0.2 + 0.08 * (-1 + c * c * 0.75), d = y * -0.1 * c * c;
        double[] v = FlipMath.glide(1, 0.2, 0, c, 0.5, 0, 0.08, 0);
        assertEquals((1 + d - d * 0.1) * 0.99, v[0], 1e-9);
        assertEquals(-(y + d) * 0.98, v[1], 1e-9);
        double[] up = fly(1, 0, -40, 20), level = fly(1, 0, 0, 20), down = fly(1, 0, 40, 20);
        assertTrue(up[0] > 1.05 && up[2] > 4, "looking up gathered no speed: " + up[0] + ", rose " + up[2]);
        assertTrue(level[2] > 0.5 && level[0] > 0.9, "a level glide was not drawn up at its speed: " + level[2]);
        assertTrue(down[2] < -4, "a glider could not steer out of the bottom: " + down[2]);
    }

    @Test
    void aFieldLiftsAGliderOnlySoFastButKeepsTheSpeedTheyBrought() {
        assertTrue(fly(0.5, 0, -89, 200)[1] <= 1.6 + 1e-9);
        double[] v = FlipMath.glide(0, 2.5, 0, 0, 1, 0, 0.08, 1.6);
        assertTrue(v[1] > 2.4 && v[1] <= 2.5, "a fast climb was cut to " + v[1]);
    }

    @Test
    void veinsWidenAFieldUpToTheirMost() {
        assertEquals(1.0, FlipMath.veinScale(0, 12, 0.35), 1e-9);
        assertEquals(1.175, FlipMath.veinScale(6, 12, 0.35), 1e-9);
        assertEquals(1.35, FlipMath.veinScale(40, 12, 0.35), 1e-9);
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

    @Test
    void aHangingRiderSitsAsFarFromTheCeilingAsFromTheGround() {
        // a mount one block tall at y 10 (its feet on a ceiling at 11), its seat 0.75 up, a rider 1.75 tall
        double y = FlipMath.hangingRider(10, 1, 10.75, 1.75);
        assertEquals(8.5, y, 1e-9);
        assertEquals(0.75, 11 - (y + 1.75), 1e-9, "the rider's feet, at the top of its box, from the ceiling");
    }

    @Test
    void moreCrystalLightensFurtherUpToItsMost() {
        assertEquals(0, FlipMath.lightReach(0, 3, 8, 24), 1e-9);
        assertEquals(3, FlipMath.lightReach(1, 3, 8, 24), 1e-9);
        assertEquals(8, FlipMath.lightReach(24, 3, 8, 24), 1e-9);
        assertEquals(8, FlipMath.lightReach(900, 3, 8, 24), 1e-9);
        double last = 0;
        for (int n = 1; n < 30; n++) {
            double r = FlipMath.lightReach(n, 3, 8, 24);
            org.junit.jupiter.api.Assertions.assertTrue(r >= last, "a crystal more reaches less");
            last = r;
        }
        assertEquals(5, FlipMath.lightReach(9, 5, 2, 24), 1e-9, "the most is never less than one's own reach");
    }

    @Test
    void theWayToABlockIsToItsNearestSide() {
        assertEquals(0, FlipMath.toBlock(0.5, 0.5, 0.5, 0, 0, 0), 1e-9);
        assertEquals(4, FlipMath.toBlock(3, 0.5, 0.5, 0, 0, 0), 1e-9);
        assertEquals(1 + 9, FlipMath.toBlock(-1, 4, 0.5, 0, 0, 0), 1e-9);
    }
}
