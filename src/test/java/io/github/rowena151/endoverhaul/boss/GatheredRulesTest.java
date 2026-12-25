package io.github.rowena151.endoverhaul.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GatheredRulesTest {
    @Test
    void aFaceGoesOutAtEachSeventh() {
        assertEquals(0, GatheredRules.out(1));
        assertEquals(0, GatheredRules.out(0.9F));
        assertEquals(1, GatheredRules.out(6 / 7F));
        assertEquals(6, GatheredRules.out(1 / 7F));
        assertEquals(6, GatheredRules.out(0), "the great one only goes out with it");
    }

    @Test
    void itRestsLessTheFewerItIs() {
        assertEquals(40, GatheredRules.rest(40, 0));
        assertEquals(20, GatheredRules.rest(40, 6));
    }

    @Test
    void anArmTakesWhatIsInItsWay() {
        assertTrue(GatheredRules.grasped(9.5, 1.5, 9.5, 1.7), "at the hand");
        assertTrue(GatheredRules.grasped(4, 0.5, 9.5, 1.7), "along the arm");
        assertFalse(GatheredRules.grasped(4, 1.5, 9.5, 1.7), "beside the arm");
        assertFalse(GatheredRules.grasped(-2, 0, 9.5, 1.7), "behind it");
        assertFalse(GatheredRules.grasped(12, 0, 9.5, 1.7), "out of reach");
    }

    /** Vanilla's own milestones (Player.getXpNeededForNextLevel added up). */
    @Test
    void levelsAreCountedInPoints() {
        int sum = 0;
        for (int level = 0; level < 60; level++) {
            assertEquals(sum, GatheredRules.points(level, 0), "level " + level);
            sum += level >= 30 ? 112 + (level - 30) * 9 : level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
        }
        assertEquals(50, GatheredRules.kept(100, 0.5));
        assertEquals(100, GatheredRules.kept(100, 7));
    }
}
