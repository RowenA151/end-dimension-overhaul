package io.github.rowena151.endoverhaul.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CrabRulesTest {
    @Test
    void itsHouseComesApartAtEachSixth() {
        assertEquals(0, CrabRules.broken(1));
        int before = 0;
        for (int i = 100; i > 0; i--) {
            int now = CrabRules.broken(i / 100F);
            assertTrue(now >= before && now <= before + 1, "at " + i + "%: " + before + " then " + now);
            before = now;
        }
        assertEquals(CrabRules.PIECES, before);
        assertEquals(0, CrabRules.anger(0.7F));
        assertEquals(1, CrabRules.anger(0.5F));
        assertEquals(2, CrabRules.anger(0.2F));
    }

    @Test
    void aThrowComesDownWhereItIsMeantTo() {
        for (double far : new double[] {8, 17, 35}) for (double up : new double[] {-9, 0, 12}) {
            int ticks = CrabRules.flight(Math.hypot(far, up));
            double vx = CrabRules.launch(far, ticks, 0, 0.99), vy = CrabRules.launch(up, ticks, 0.05, 0.99), x = 0, y = 0;
            for (int i = 0; i < ticks; i++) {
                x += vx;
                y += vy;
                vx *= 0.99;
                vy = vy * 0.99 - 0.05;
            }
            assertEquals(far, x, 1e-6);
            assertEquals(up, y, 1e-6);
        }
    }

    @Test
    void theHouseIsOnItsBack() {
        // yaw 0 looks along +z
        assertTrue(CrabRules.behind(0, -5, 0));
        assertFalse(CrabRules.behind(0, 5, 0));
        assertFalse(CrabRules.behind(5, 0, 0));
        assertTrue(CrabRules.behind(5, 0, 90), "yaw 90 looks along -x, so +x is behind");
        assertFalse(CrabRules.behind(0, 0, 0));
    }

    @Test
    void theClawMovesWithoutAJump() {
        double[] at = CrabRules.claw(-1);
        for (double t = 0; t < 2; t += 0.05) {
            double[] now = CrabRules.claw(t);
            double d = Math.sqrt(Math.pow(now[0] - at[0], 2) + Math.pow(now[1] - at[1], 2) + Math.pow(now[2] - at[2], 2));
            assertTrue(d < 2, "it jumps " + d + " blocks at " + t);
            at = now;
        }
    }
}
