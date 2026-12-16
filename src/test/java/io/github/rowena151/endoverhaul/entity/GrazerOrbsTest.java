package io.github.rowena151.endoverhaul.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GrazerOrbsTest {
    @Test
    void anOrbIsAStumpThenSwellsOverTheLastFifthOfItsTime() {
        int total = 6000;
        assertEquals(GrazerOrbs.FULL, GrazerOrbs.stage(0, total));
        assertEquals(0, GrazerOrbs.stage(total, total));
        assertEquals(0, GrazerOrbs.stage(1200, total));
        assertEquals(1, GrazerOrbs.stage(1199, total));
        assertEquals(9, GrazerOrbs.stage(1, total));
        int last = 0;
        for (int left = total; left >= 0; left--) {
            int s = GrazerOrbs.stage(left, total);
            assertTrue(s >= last, "the stage went back at " + left);
            last = s;
        }
        // A very short regrow time still ends whole.
        assertEquals(0, GrazerOrbs.stage(1, 1));
        assertEquals(GrazerOrbs.FULL, GrazerOrbs.stage(0, 1));
    }

    @Test
    void theDrawnSizeGrowsWithTheStage() {
        assertEquals(GrazerOrbs.STUMP_SCALE, GrazerOrbs.scale(0), 1.0E-6);
        assertEquals(1.0F, GrazerOrbs.scale(GrazerOrbs.FULL), 1.0E-6);
        for (int s = 1; s <= GrazerOrbs.FULL; s++) assertTrue(GrazerOrbs.scale(s) > GrazerOrbs.scale(s - 1));
    }

    @Test
    void stagesPackThreeToAnInt() {
        int packed = GrazerOrbs.ALL_INTACT;
        assertEquals(3, GrazerOrbs.intact(packed));
        packed = GrazerOrbs.with(packed, GrazerOrbs.RIGHT, 4);
        assertEquals(2, GrazerOrbs.intact(packed));
        assertEquals(GrazerOrbs.FULL, GrazerOrbs.unpack(packed, GrazerOrbs.LEFT));
        assertEquals(4, GrazerOrbs.unpack(packed, GrazerOrbs.RIGHT));
        assertEquals(GrazerOrbs.FULL, GrazerOrbs.unpack(packed, GrazerOrbs.TOP));
        assertEquals(GrazerOrbs.ALL_INTACT, GrazerOrbs.with(packed, GrazerOrbs.RIGHT, GrazerOrbs.FULL));
    }

    @Test
    void orbsRegrowOneAtATimeFirstBrokenFirst() {
        assertEquals(-1, GrazerOrbs.next(new int[] {0, 0, 0}));
        assertEquals(1, GrazerOrbs.next(new int[] {0, 500, 0}));
        assertEquals(2, GrazerOrbs.next(new int[] {6000, 0, 3000}));
        assertEquals(0, GrazerOrbs.next(new int[] {6000, 0, 6000}));
    }

    @Test
    void aHitTakesTheWholeOrbNearestIt() {
        double[][] orbs = {{1, 1, -1}, {-1, 1, -1}, {0, 1.3, -1.3}};
        boolean[] all = {true, true, true};
        // Looking north from the south-east, at the left orb.
        assertEquals(GrazerOrbs.LEFT, GrazerOrbs.nearest(orbs, all, new double[] {1.2, 1, 3}, new double[] {0, 0, -1}));
        assertEquals(GrazerOrbs.RIGHT, GrazerOrbs.nearest(orbs, all, new double[] {-1.1, 1, 3}, new double[] {0, 0, -2}));
        // The left one is gone: the next nearest the line.
        assertEquals(GrazerOrbs.TOP, GrazerOrbs.nearest(orbs, new boolean[] {false, true, true}, new double[] {1.2, 1, 3}, new double[] {0, 0, -1}));
        // A missile: nearest the point it struck. An orb behind the attacker's back is not "on the line".
        assertEquals(GrazerOrbs.TOP, GrazerOrbs.nearest(orbs, all, new double[] {0, 1.5, -1.5}, null));
        // Standing by the right orb and looking straight away from the top one: the top orb lies on the line, but behind.
        assertEquals(GrazerOrbs.RIGHT, GrazerOrbs.nearest(orbs, all, new double[] {-0.6, 1.0, -0.6}, new double[] {-0.6, -0.3, 0.7}));
        assertEquals(-1, GrazerOrbs.nearest(orbs, new boolean[3], new double[] {0, 0, 0}, null));
    }
}
