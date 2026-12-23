package io.github.rowena151.endoverhaul.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The Waypost's stair (Ribbons landmark, Dec 21): walkable from the bottom door to the lantern, doors on edge cells. */
class WaypostLayoutTest {
    @Test
    void stairClimbsOneBlockPerCellWithHeadroom() {
        for (int door = 0; door < 4; door++)
            for (int upper = 6; upper <= 44; upper++) for (int lift = 4; lift <= 12; lift++) {
                WaypostLayout l = new WaypostLayout(door, upper, lift);
                assertEquals(upper + lift, l.lantern);
                for (int k = 0; k < l.steps(); k++) {
                    int[] a = l.cell(k), b = l.cell(k + 1);
                    assertEquals(1, Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]), "steps " + k + " and " + (k + 1) + " not side by side");
                    assertEquals(k, l.stepY(k));
                    assertTrue(l.headroom(k), "no headroom over step " + k + " (door " + door + ", upper " + upper + ")");
                }
                // the last step's top is the lantern's floor
                assertEquals(l.lantern, l.stepY(l.steps() - 1) + 1);
                // which it leads out onto, with half the ring still floored round the anchor
                int[] out = l.cell(l.steps());
                assertTrue(l.lanternFloor(out[0], out[1], l.lantern - 1), "the last step leads onto nothing");
                assertEquals(4, java.util.Arrays.stream(WaypostLayout.RING).filter(c -> l.lanternFloor(c[0], c[1], l.lantern - 1)).count());
                // doors through mid-wall: edge cells only
                int[] lo = l.lowerDoor(), up = l.upperDoor();
                assertEquals(1, Math.abs(lo[0]) + Math.abs(lo[1]));
                assertEquals(1, Math.abs(up[0]) + Math.abs(up[1]));
                // the upper door is within a block of the upper walk, under the lantern
                assertTrue(Math.abs(l.upperSill() + 1 - upper) <= 1 || upper < 8, "upper door at " + (l.upperSill() + 1) + " for walk " + upper);
                assertTrue(l.upperSill() + 4 <= l.lantern, "upper door runs into the lantern");
            }
    }

    @Test
    void bottomDoorFollowsTheSeed() {
        assertEquals(0, new WaypostLayout(0, 28, 5).lowerDoor()[0]);
        assertEquals(-1, new WaypostLayout(0, 28, 5).lowerDoor()[1]);
        assertEquals(1, new WaypostLayout(1, 28, 5).lowerDoor()[0]);
    }

    @Test
    void lampsLightTheWholeStairFromTheWalls() {
        for (int door = 0; door < 4; door++)
            for (int upper = 12; upper <= 44; upper++) {
                WaypostLayout l = new WaypostLayout(door, upper, 5);
                var lamps = l.lamps(6);
                assertTrue(lamps.size() >= (l.lantern - 8) / 6, lamps.size() + " lamps to " + l.lantern);
                int last = 0;
                for (int[] p : lamps) {
                    assertTrue(Math.max(Math.abs(p[0]), Math.abs(p[2])) == 2, "a lamp is not in the wall");
                    assertTrue(p[1] - last <= 14 && p[1] < l.lantern, "dark from " + last + " to " + p[1]);
                    last = p[1];
                }
            }
    }
}
