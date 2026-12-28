package io.github.rowena151.endoverhaul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.dragon.DragonFightPlan;
import io.github.rowena151.endoverhaul.fx.RayMath;
import org.junit.jupiter.api.Test;

class RayMathTest {
    @Test
    void aBeamStandsWholeThenThinsOut() {
        assertEquals(0, RayMath.left(-1, 10, 5));
        assertEquals(1, RayMath.left(0, 10, 5));
        assertEquals(1, RayMath.left(10, 10, 5));
        assertEquals(0.4, RayMath.left(13, 10, 5), 1e-9);
        assertEquals(0, RayMath.left(15, 10, 5), 1e-9);
        assertEquals(0, RayMath.left(11, 10, 0));
    }

    /** The arm that is drawn lies in the middle of the one that burns, at every age and whichever way it turns. */
    @Test
    void anArmIsDrawnWhereItBurns() {
        for (double turn : new double[] {4.5, -4.5}) for (int age = 0; age < 80; age += 7) for (int arm = 0; arm < 2; arm++) {
            double burns = RayMath.angle(30, turn, age), drawn = Math.toRadians(RayMath.angle(30 + 180.0 * arm, turn, age));
            for (double d : new double[] {3.5, 12, 26}) {
                double x = -Math.sin(drawn), z = Math.cos(drawn);
                assertTrue(DragonFightPlan.onArm(x * d, z * d, 0, 0, burns, 2, 2.5, 3, 27), "arm " + arm + " at " + d + ", age " + age);
                assertTrue(DragonFightPlan.onArm(x * d + z * 1.2, z * d - x * 1.2, 0, 0, burns, 2, 2.5, 3, 27), "its edge does not burn");
                assertTrue(!DragonFightPlan.onArm(x * d + z * 1.4, z * d - x * 1.4, 0, 0, burns, 2, 2.5, 3, 27), "it burns past its edge");
            }
        }
    }

    @Test
    void offALine() {
        double[] a = {0, 0, 0}, b = {10, 0, 0};
        assertEquals(3, RayMath.off(new double[] {5, 3, 0}, a, b), 1e-9);
        assertEquals(5, RayMath.off(new double[] {13, 4, 0}, a, b), 1e-9);
        assertEquals(5, RayMath.off(new double[] {3, 4, 0}, a, a), 1e-9);
    }
}
