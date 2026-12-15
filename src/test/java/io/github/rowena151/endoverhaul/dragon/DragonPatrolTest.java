package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DragonPatrolTest {
    @Test
    void aRingGoesRoundThePerchOnceAtItsRadius() {
        double[][] ring = DragonFlight.patrolRing(100, -50, 150, 8, 0.0, true, 100, -50, 10000, 0);
        assertEquals(8, ring.length);
        for (double[] p : ring) assertEquals(150.0, Math.hypot(p[0] - 100, p[1] + 50), 1e-6);
        // it ends where it started (one full loop), and the first step turns the chosen way
        assertArrayEquals(new double[] {250, -50}, ring[7], 1e-6);
        assertTrue(ring[0][1] > -50, "clockwise (seen from above, +z south) heads toward +z first");
        double[][] other = DragonFlight.patrolRing(100, -50, 150, 8, 0.0, false, 100, -50, 10000, 0);
        assertTrue(other[0][1] < -50);
    }

    @Test
    void waypointsStayInsideTheDomain() {
        // the perch sits 56 south of the domain's centre; a 200 ring would leave a 220 domain on the far side
        double[][] ring = DragonFlight.patrolRing(0, 56, 200, 12, 0.3, true, 0, 0, 220, 24);
        for (double[] p : ring) assertTrue(Math.hypot(p[0], p[1]) <= 196 + 1e-6, "waypoint " + p[0] + " " + p[1] + " outside the domain");
    }

    @Test
    void clampingLeavesInsidePointsAlone() {
        assertArrayEquals(new double[] {10, 20}, DragonFlight.clampInside(10, 20, 0, 0, 100, 10), 1e-9);
        assertArrayEquals(new double[] {90, 0}, DragonFlight.clampInside(300, 0, 0, 0, 100, 10), 1e-9);
        assertArrayEquals(new double[] {5, 5}, DragonFlight.clampInside(50, 5, 5, 5, 10, 20), 1e-9); // margin wider than the domain: the centre
    }

    @Test
    void patrolRadiusSpansItsRange() {
        assertEquals(120.0, DragonFlight.patrolRadius(120, 200, 0.0), 1e-9);
        assertEquals(160.0, DragonFlight.patrolRadius(200, 120, 0.5), 1e-9);
    }

    @Test
    void aPatrolKeepsOneUnbrokenRunRoundTheRing() {
        assertArrayEquals(new int[] {0, 4}, DragonFlight.contiguousRun(new boolean[] {true, true, true, true}));
        assertArrayEquals(new int[] {1, 2}, DragonFlight.contiguousRun(new boolean[] {false, true, true, false}));
        assertArrayEquals(new int[] {3, 3}, DragonFlight.contiguousRun(new boolean[] {true, true, false, true}), "a run may wrap round the ring");
        assertEquals(null, DragonFlight.contiguousRun(new boolean[] {true, false, true, false}), "two runs: the leg between crosses dead land");
        assertEquals(null, DragonFlight.contiguousRun(new boolean[] {false, false, false}));
    }

    @Test
    void legSamplesSpanTheLegAtMostAStepApart() {
        double[][] s = DragonFlight.legSamples(0, 0, 100, 0, 12);
        assertArrayEquals(new double[] {0, 0}, s[0], 1e-9);
        assertArrayEquals(new double[] {100, 0}, s[s.length - 1], 1e-9);
        for (int i = 1; i < s.length; i++) assertTrue(s[i][0] - s[i - 1][0] <= 12 + 1e-9);
        assertEquals(2, DragonFlight.legSamples(5, 5, 5, 5, 12).length, "a leg of no length still samples its end");
    }
}
