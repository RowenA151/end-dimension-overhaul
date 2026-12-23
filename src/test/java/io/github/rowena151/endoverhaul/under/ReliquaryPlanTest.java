package io.github.rowena151.endoverhaul.under;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ReliquaryPlanTest {
    private static ReliquaryPlan plan(int dir, int side, int bays, ReliquaryPlan.Ground g, long seed) {
        return new ReliquaryPlan(100, -20, -300, dir, side, bays, 11, 3, g, seed);
    }

    @Test
    void theFrameTurnsBothWays() {
        for (int dir = 0; dir < 4; dir++)
            for (int side = -1; side <= 1; side += 2) {
                ReliquaryPlan p = plan(dir, side, 6, ReliquaryPlan.Ground.STEPS, 5);
                for (int u = -30; u <= 30; u += 7)
                    for (int v = ReliquaryPlan.BACK; v <= p.front(); v += 5) {
                        assertEquals(u, p.u(p.wx(u, v), p.wz(u, v)));
                        assertEquals(v, p.v(p.wx(u, v), p.wz(u, v)));
                    }
            }
    }

    @Test
    void theWorkIsOldestAtTheWellAndTheRoomsFitTheirFrame() {
        for (int bays = 4; bays <= 10; bays++) {
            ReliquaryPlan p = plan(0, 1, bays, ReliquaryPlan.Ground.STEPS, bays);
            for (int v = 1; v < p.hall(); v++) assertTrue(p.age(v) <= p.age(v - 1), "newer toward the well at " + v);
            assertTrue(p.last() - 8 >= -p.left(), "the last ones' room reaches out of the frame");
            assertTrue(p.fallenBay() > 0 && p.fallenBay() < bays - 1, "the fallen bay is at an end");
            for (int v = 1; v <= p.hall(); v++) assertTrue(Math.abs(p.gallery(v) - p.gallery(v - 1)) <= 1, "a drop in the rubble at " + v);
        }
    }

    @Test
    void everyFloorIsWalkableFromEachDoorToTheWell() {
        for (var g : ReliquaryPlan.Ground.values())
            for (long seed = 0; seed < 40; seed++) {
                ReliquaryPlan p = plan(1, -1, 6, g, ReliquaryPlan.mix(seed + 1));
                for (int[] d : new int[][] {{0, -1}, {0, 1}, {1, 0}, {-1, 0}}) {
                    int was = p.hallFloor(d[0] * 3, d[1] * 3);
                    for (int k = 4; k <= p.r(); k++) {
                        int f = p.hallFloor(d[0] * k, d[1] * k);
                        assertTrue(f != Integer.MIN_VALUE, "tears across the way in " + g);
                        assertTrue(Math.abs(f - was) <= 1, "a jump of more than one in " + g);
                        was = f;
                    }
                }
            }
    }
}
