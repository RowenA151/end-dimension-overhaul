package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WellRipplesTest {
    private static final WellRipples.Settings SET = new WellRipples.Settings(19, 7, 3, 2);

    @Test
    void ringsStandRoundTheWellAndNowhereElse() {
        for (long seed = 0; seed < 30; seed++) {
            WellRipples r = new WellRipples(SET, seed);
            int[] up = new int[3];
            for (int x = -50; x <= 50; x++)
                for (int z = -50; z <= 50; z++) {
                    int h = r.halves(x, z);
                    assertTrue(h >= 0 && h <= 4, "height " + h);
                    double d = Math.hypot(x, z);
                    if (d < SET.from() - WellRipples.RAGGED || d > SET.reach()) assertEquals(0, h, "a ring at " + d + " from the well");
                    if (h > 0) up[(int) Math.floor(r.ring(x, z))]++;
                }
            for (int k = 0; k < 3; k++) assertTrue(up[k] > 60, "ring " + k + " has " + up[k] + " columns, seed " + seed);
        }
    }

    @Test
    void theWaysInStayOpen() {
        for (long seed = 0; seed < 30; seed++) {
            double way = seed * 0.7;
            WellRipples r = new WellRipples(SET, seed, way, way + 2);
            for (double d = 5; d < 50; d += 0.5) assertEquals(0, r.halves(Math.cos(way) * d, Math.sin(way) * d), "a ring across the way in");
        }
    }

    @Test
    void aCrestIsFoundAlongItsAngle() {
        WellRipples r = new WellRipples(SET, 5);
        for (double t = -3; t < 3; t += 0.1) assertEquals(1.5, r.ring(Math.cos(t) * r.distance(1.5, t), Math.sin(t) * r.distance(1.5, t)), 1e-9);
    }

    @Test
    void ringsCanBeClimbed() { // a step up is a block at most, so nobody is walled out
        for (long seed = 0; seed < 30; seed++) {
            WellRipples r = new WellRipples(SET, seed);
            for (int x = -45; x <= 45; x++)
                for (int z = -45; z <= 45; z++) assertTrue(r.halves(x + 1, z) - r.halves(x, z) <= 3, "a wall at " + x + ", " + z);
        }
    }
}
