package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The way a dragon comes down out of the sky (DragonGlide). */
class DragonGlideTest {
    private static final int PERCH = 70;

    /** A nest hollow in a rim 12 high out to 24 blocks, broken open to the north, and a tower 50 high due east. */
    private static int land(int x, int z) {
        if (Math.abs(x - 40) <= 3 && Math.abs(z) <= 3) return PERCH + 50;
        double d = Math.sqrt(x * x + z * z);
        if (d <= 4) return PERCH;
        if (d <= 24) return z < 0 && Math.abs(x) <= 3 ? PERCH : PERCH + 12;
        return PERCH - 10;
    }

    @Test
    void theCircleClearsEverythingUnderItAndKeepsUnderTheCloud() {
        int ring = DragonGlide.ringTop(DragonGlideTest::land, 0, 0, 40, 10);
        assertEquals(PERCH + 50, ring);
        assertEquals(PERCH + 80, DragonGlide.circleY(PERCH, 80, 300, ring, 6), 1e-9);
        assertEquals(PERCH + 70, DragonGlide.circleY(PERCH, 80, PERCH + 70, ring, 6), 1e-9);
        assertEquals(PERCH + 56, DragonGlide.circleY(PERCH, 80, PERCH + 20, ring, 6), 1e-9);
    }

    @Test
    void aStrayedDragonFindsItsCircleAgain() {
        double x = 10, z = 0;
        for (int i = 0; i < 600; i++) {
            double[] n = DragonGlide.circle(x, z, 0, 0, 56, 0.8, 1);
            assertTrue(Math.hypot(n[0] - x, n[1] - z) < 1.3, "it leapt");
            x = n[0];
            z = n[1];
        }
        assertEquals(56, Math.hypot(x, z), 1);
    }

    @Test
    void itPicksTheSideWhereItsBodyLiesInTheOpen() {
        double a = DragonGlide.bestBearing(DragonGlideTest::land, 0.5, 0.5, PERCH, 50, 7.5, 5, 2.3, 8);
        // nose out through the gap in the rim: it comes in from the south, facing north
        assertEquals(1, Math.abs(Math.sin(a)), 0.05); // or its tail: the gap takes either
        assertEquals(0, DragonGlide.yawFrom(Math.PI / 2), 1e-3);
        double[] f = DragonHull.forward(DragonGlide.yawFrom(0));
        assertEquals(-1, f[0], 1e-6); // in from the east it faces west
    }

    @Test
    void theWayDownKeepsOverTheTowerAndEndsOnThePerch() {
        for (double startY : new double[] {PERCH + 80, PERCH + 5}) {
            var path = DragonGlide.path(DragonGlideTest::land, 60, 0, 0, 0, PERCH, 8, 6);
            double d = 60, y = startY;
            int t = 0;
            for (; t < 3000 && (d > 0.5 || y > PERCH + 0.5); t++) {
                double[] m = DragonGlide.descend(path, d, y, PERCH, 0.8, 0.3);
                assertTrue(Math.abs(m[1]) <= 0.8 && m[0] >= 0 && m[0] <= 0.8, "motion " + m[0] + ", " + m[1]);
                d -= m[0];
                y += m[1];
                if (d > 1) for (int s = -8; s <= 8; s++) assertTrue(y >= land((int) Math.floor(d + s), 0), "in the land " + d + " out at " + y);
            }
            assertTrue(t < 1200, "from " + startY + " it took " + t + " ticks, now " + d + " out at " + y);
        }
    }
}
