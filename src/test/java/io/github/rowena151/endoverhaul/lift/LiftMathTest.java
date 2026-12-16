package io.github.rowena151.endoverhaul.lift;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LiftMathTest {
    @Test
    void reachGrowsWithRodsUpToTheCap() {
        assertEquals(24, LiftMath.reach(24, 8, 0, 64));
        assertEquals(40, LiftMath.reach(24, 8, 2, 64));
        assertEquals(56, LiftMath.reach(24, 8, 4, 64));
        assertEquals(64, LiftMath.reach(24, 8, 6, 64));
        assertEquals(24, LiftMath.reach(24, 8, -3, 64));
        assertEquals(10, LiftMath.reach(24, 8, 1, 10));
    }

    @Test
    void heightStopsUnderTheFirstBlock() {
        assertEquals(24, LiftMath.height(24, 99));
        assertEquals(4, LiftMath.height(24, 5));
        assertEquals(0, LiftMath.height(24, 1));
    }

    @Test
    void targetRisesThenEasesToAHover() {
        double hover = LiftMath.hoverFeet(20, 1.8, 0.1);
        assertEquals(18.1, hover, 1e-9);
        assertEquals(0.4, LiftMath.targetSpeed(5, hover, 0.4, 0.2, 2.0, false), 1e-9);
        double near = LiftMath.targetSpeed(hover - 1, hover, 0.4, 0.2, 2.0, false);
        assertTrue(near > 0 && near < 0.4, "eases near the top: " + near);
        assertEquals(0.0, LiftMath.targetSpeed(hover, hover, 0.4, 0.2, 2.0, false), 1e-9);
        assertTrue(LiftMath.targetSpeed(hover + 0.5, hover, 0.4, 0.2, 2.0, false) < 0, "above the hover it settles back");
        assertEquals(-0.2, LiftMath.targetSpeed(5, hover, 0.4, 0.2, 2.0, true), 1e-9);
        assertEquals(0.4, LiftMath.targetSpeed(5, hover, 0.4, 0.2, 0.0, false), 1e-9);
    }

    @Test
    void stepEasesWithoutOvershoot() {
        assertEquals(0.05, LiftMath.step(0.0, 0.4, 0.05), 1e-9);
        assertEquals(0.4, LiftMath.step(0.38, 0.4, 0.05), 1e-9);
        assertEquals(-0.15, LiftMath.step(-0.1, -0.3, 0.05), 1e-9);
        double v = -0.8;
        for (int i = 0; i < 40; i++) v = LiftMath.step(v, 0.4, 0.05);
        assertEquals(0.4, v, 1e-9);
    }

    @Test
    void undoGravityInvertsVanillasTick() {
        double set = 0.3;
        double after = (set - 0.08) * 0.98;
        assertEquals(set, LiftMath.undoGravity(after, 0.08, 0.98), 1e-9);
    }

    @Test
    void drainAndLightColumns() {
        assertFalse(LiftMath.drains(0, 40));
        assertTrue(LiftMath.drains(40, 40));
        assertFalse(LiftMath.drains(41, 40));
        assertFalse(LiftMath.drains(40, 0));
        assertTrue(LiftMath.isLightColumn(3, 3));
        assertFalse(LiftMath.isLightColumn(2, 3));
        assertEquals(-0.15, LiftMath.slowFall(-1.2, 0.15), 1e-9);
        assertEquals(-0.1, LiftMath.slowFall(-0.1, 0.15), 1e-9);
        assertEquals(0.5, LiftMath.slowFall(0.5, 0.15), 1e-9);
    }
}
