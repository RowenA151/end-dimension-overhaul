package io.github.rowena151.endoverhaul.aberrant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AberrantRulesTest {
    /** The config defaults (aberrant.blinkBehind, blinkReach, blinkMinRange, blinkMaxRange, dazeDamageScale). */
    private static final double BEHIND = 1.4, REACH = 2.8, MIN = 3.5, MAX = 14.0, DAZE = 1.5;

    @Test
    void theMarkIsBehindThePlayer() {
        // Yaw 0 faces +Z: behind is -Z.
        double[] b = AberrantRules.behind(10, 20, 0.0F, BEHIND, 0);
        assertEquals(10.0, b[0], 1e-9);
        assertEquals(20.0 - BEHIND, b[1], 1e-9);
        // Yaw 90 faces -X: behind is +X.
        b = AberrantRules.behind(0, 0, 90.0F, BEHIND, 0);
        assertEquals(BEHIND, b[0], 1e-9);
        assertEquals(0.0, b[1], 1e-9);
        // Turned 180 it is in front, the last resort.
        b = AberrantRules.behind(0, 0, 0.0F, BEHIND, 180);
        assertEquals(BEHIND, b[1], 1e-9);
    }

    @Test
    void everyBearingIsTheSameDistanceAndBehindComesFirst() {
        assertEquals(0, AberrantRules.TURNS[0]);
        assertEquals(180, AberrantRules.TURNS[AberrantRules.TURNS.length - 1]);
        for (int turn : AberrantRules.TURNS) {
            double[] b = AberrantRules.behind(5, 5, 37.0F, BEHIND, turn);
            assertEquals(BEHIND, Math.hypot(b[0] - 5, b[1] - 5), 1e-9, "bearing " + turn);
        }
    }

    @Test
    void standingStillIsHitAndAStepAsideDodges() {
        // A player who stood still is where the mark was measured from: BEHIND blocks away, inside the reach.
        assertFalse(AberrantRules.dodged(BEHIND, 0, 0, REACH));
        // A step and a half forward and to the side is out of it.
        assertTrue(AberrantRules.dodged(BEHIND + 1.5, 0, 1.5, REACH));
        // Half a step is not.
        assertFalse(AberrantRules.dodged(BEHIND + 0.5, 0, 0.5, REACH));
        // Jumping does not dodge on its own.
        assertFalse(AberrantRules.dodged(BEHIND, 1.0, 0, REACH));
    }

    @Test
    void aWalkingPlayerCanDodgeInTheWindUp() {
        // Walking speed is about 4.3 blocks a second; in the 14-tick wind-up a player walks about 3 blocks.
        double walked = 4.317 * 14 / 20.0;
        assertTrue(AberrantRules.dodged(BEHIND + walked, 0, 0, REACH), "a player walking away for the whole wind-up was still hit");
        assertTrue(AberrantRules.dodged(BEHIND, 0, walked, REACH), "a player stepping sideways for the whole wind-up was still hit");
    }

    @Test
    void blinkRangeIsBetweenSwingingAndOutOfSight() {
        assertFalse(AberrantRules.inBlinkRange(2.0, MIN, MAX));
        assertTrue(AberrantRules.inBlinkRange(8.0, MIN, MAX));
        assertFalse(AberrantRules.inBlinkRange(20.0, MIN, MAX));
    }

    @Test
    void aDazedAberrantTakesMore() {
        assertEquals(6.0F, AberrantRules.damageTaken(4.0F, true, DAZE), 1e-6);
        assertEquals(4.0F, AberrantRules.damageTaken(4.0F, false, DAZE), 1e-6);
    }

    @Test
    void cooldownsRunOut() {
        assertFalse(AberrantRules.ready(1000, 900, 300));
        assertTrue(AberrantRules.ready(1200, 900, 300));
        assertTrue(AberrantRules.ready(0, Long.MIN_VALUE / 2, 300), "a fresh Aberrant is not ready");
    }

    @Test
    void theWailRises() {
        float start = AberrantRules.wailPitch(30, 30, 0.6F, 1.3F), mid = AberrantRules.wailPitch(15, 30, 0.6F, 1.3F),
                end = AberrantRules.wailPitch(0, 30, 0.6F, 1.3F);
        assertEquals(0.6F, start, 1e-6);
        assertTrue(mid > start && end > mid);
        assertEquals(1.3F, end, 1e-6);
    }

    @Test
    void howFarOffTheWalk() {
        assertEquals(2, AberrantRules.off(1, 2, 0, 0, 3, 0), 1e-9, "beside it");
        assertEquals(1, AberrantRules.off(4, 0, 0, 0, 3, 0), 1e-9, "past its end");
        assertEquals(1.5, AberrantRules.off(-1.5, 0, 0, 0, 3, 0), 1e-9, "short of it");
        assertEquals(5, AberrantRules.off(3, 4, 0, 0, 0, 0), 1e-9, "a single point");
    }

    /** It reckons with somebody's walk, but not past itself, and not with somebody who stands. */
    @Test
    void reckonsWhereAWalkerWillBe() {
        assertEquals(0, AberrantRules.ahead(9, 0, 0, 0, 14, 2.5)[0], 1e-9);
        assertEquals(3, AberrantRules.ahead(9, 0, 0, 0.25, 12, 2.5)[1], 1e-6, "across its view");
        assertEquals(-3, AberrantRules.ahead(9, 0, -0.25, 0, 12, 2.5)[0], 1e-6, "toward it");
        assertEquals(-2.5, AberrantRules.ahead(5, 0, -0.28, 0, 14, 2.5)[0], 1e-6, "stops before it");
        assertEquals(3, AberrantRules.ahead(5, 0, 0.25, 0, 12, 2.5)[0], 1e-6, "away from it");
        assertEquals(0, AberrantRules.ahead(2, 0, -0.25, 0, 12, 2.5)[0], 1e-6, "there already");
    }
}
