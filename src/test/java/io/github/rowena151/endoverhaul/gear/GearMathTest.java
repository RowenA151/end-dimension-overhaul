package io.github.rowena151.endoverhaul.gear;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GearMathTest {
    @Test
    void aSlackChainPullsNothingAndATautOneOnlyBackToItsLength() {
        assertNull(GearMath.pull(1, 1, 1, 2, 1));
        assertArrayEquals(new double[] {-1, 0, 0}, GearMath.pull(3, 0, 0, 2, 5), 1e-9);
        assertArrayEquals(new double[] {0, -0.5, 0}, GearMath.pull(0, 20, 0, 2, 0.5), 1e-9);
    }

    @Test
    void speedAwayFromTheStakeGoesAndTheRestStays() {
        assertArrayEquals(new double[] {0, 0.2, 0}, GearMath.noFurther(new double[] {0.5, 0.2, 0}, new double[] {1, 0, 0}), 1e-9);
        assertArrayEquals(new double[] {-0.5, 0.2, 0}, GearMath.noFurther(new double[] {-0.5, 0.2, 0}, new double[] {1, 0, 0}), 1e-9);
    }

    @Test
    void theChainWindsInToItsSlack() {
        double l = 10;
        for (int i = 0; i < 100; i++) l = GearMath.wind(l, 2, 0.35);
        assertEquals(2, l);
    }

    @Test
    void aShieldRestsOnlyWhileItIsDown() {
        assertTrue(GearMath.rested(Long.MIN_VALUE / 2, 0, 20));
        assertTrue(GearMath.rested(100, 121, 20));
        assertFalse(GearMath.rested(100, 120, 20));
        assertTrue(GearMath.rested(100, 101, 0));
    }

    @Test
    void aShotIsMetInTimeOnlyAsTheShieldGoesUp() {
        assertTrue(GearMath.inTime(5, 10));
        assertTrue(GearMath.inTime(10, 10));
        assertFalse(GearMath.inTime(11, 10));
    }

    @Test
    void aReturnedArrowComesDownNearItsShooter() {
        for (double dist : new double[] {4, 12, 24}) {
            double[] v = GearMath.lob(dist, 1, 0, 1.5, 0.05);
            assertEquals(1.5, Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]), 1e-9);
            double x = 0, y = 0, vx = v[0], vy = v[1];
            while (x < dist) {
                x += vx;
                y += vy;
                vx *= 0.99;
                vy = vy * 0.99 - 0.05;
            }
            assertEquals(1, y, 1.2, "at " + dist);
        }
    }
}
