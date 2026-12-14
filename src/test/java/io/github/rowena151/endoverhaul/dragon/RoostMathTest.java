package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RoostMathTest {
    @Test
    void stormQuickensAsCrystalsFall() {
        assertEquals(600, DragonArena.stormInterval(10, 10, 600, 100));
        assertEquals(100, DragonArena.stormInterval(0, 10, 600, 100));
        int last = Integer.MAX_VALUE;
        for (int c = 10; c >= 0; c--) {
            int i = DragonArena.stormInterval(c, 10, 600, 100);
            assertTrue(i <= last, "storm slowed as crystal " + c + " fell");
            last = i;
        }
        assertEquals(100, DragonArena.stormInterval(3, 0, 600, 100));
        assertEquals(600, DragonArena.stormInterval(99, 10, 600, 100));
    }

    @Test
    void roostIsACircleAroundThePerch() {
        assertTrue(DragonArena.inRoost(100, 100, 100, 100, 80));
        assertTrue(DragonArena.inRoost(180, 100, 100, 100, 80));
        assertFalse(DragonArena.inRoost(160, 160, 100, 100, 80));
    }
}
