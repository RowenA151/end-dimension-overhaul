package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DragonHullTest {
    private static final DragonHull.Dims FULL = new DragonHull.Dims(12.5, 7.5, 4.6, 3.6);

    @Test
    void theHullSpansItsLengthAlongItsHeading() {
        // yaw 0 flies toward -z (vanilla's dragon heading)
        double[][] boxes = DragonHull.boxes(0, 10, 0, 0, FULL);
        double[] all = DragonHull.bounds(boxes, 0);
        assertEquals(-7.5, all[2], 1e-9, "the nose end");
        assertEquals(5.0, all[5], 1e-9, "the tail end of the body");
        assertEquals(-2.3, all[0], 1e-9);
        assertEquals(2.3, all[3], 1e-9);
        assertEquals(10, all[1], 1e-9, "it stands on its feet");
        assertEquals(13.6, all[4], 1e-9);
    }

    @Test
    void theHullTurnsWithIt() {
        // yaw 90 flies toward +x
        double[] all = DragonHull.bounds(DragonHull.boxes(0, 0, 0, 90, FULL), 0);
        assertEquals(7.5, all[3], 1e-9);
        assertEquals(-5.0, all[0], 1e-9);
    }

    @Test
    void neighbouringBoxesOverlapSoNoCornerSlipsBetween() {
        double[][] boxes = DragonHull.boxes(0, 0, 0, 37, FULL);
        assertTrue(boxes.length >= 3);
        for (int i = 1; i < boxes.length; i++) assertTrue(DragonHull.intersects(boxes[i - 1], boxes[i]), "gap between box " + (i - 1) + " and " + i);
    }

    @Test
    void aSmallerDragonHasASmallerHull() {
        double[] all = DragonHull.bounds(DragonHull.boxes(0, 0, 0, 0, FULL.scaled(0.6)), 0);
        assertEquals(-4.5, all[2], 1e-9);
        assertEquals(3.6 * 0.6, all[4], 1e-9);
    }

    @Test
    void probesStartAtNoseAndWingTips() {
        double[][] p = DragonHull.probeOrigins(0, 0, 0, 0, FULL, 14, 2, 3);
        assertEquals(3, p.length);
        assertEquals(-7.5, p[0][2], 1e-9);
        assertEquals(7, p[1][0], 1e-9, "right wing (yaw 0: +x)");
        assertEquals(-7, p[2][0], 1e-9);
        assertEquals(1, DragonHull.probeOrigins(0, 0, 0, 0, FULL, 14, 2, 1).length);
    }

    @Test
    void probesLookAlongItsFlightOrItsFace() {
        double[] h = DragonHull.probeHeading(3, 4, 0, 0.05);
        assertEquals(0.6, h[0], 1e-9);
        assertEquals(0.8, h[1], 1e-9);
        h = DragonHull.probeHeading(0, 0, 0, 0.05);
        assertEquals(-1, h[1], 1e-9);
    }

    @Test
    void aClearSkyNeverSteers() {
        assertEquals(DragonHull.Steer.NONE, DragonHull.steer(1, 1, 1, 1, 0.12, 0.25, 6));
    }

    @Test
    void aWallAheadPullsItUpHarderTheCloserItIs() {
        var far = DragonHull.steer(0.8, 1, 1, 1, 0.12, 0.25, 6);
        var near = DragonHull.steer(0.2, 1, 1, 1, 0.12, 0.25, 6);
        assertTrue(far.lift() > 0);
        assertTrue(near.lift() > far.lift());
        assertTrue(near.brake() > far.brake());
        assertEquals(0, near.turn(), "a wall it can climb over is not turned from");
        assertFalse(near.tuck());
    }

    @Test
    void aWallTooTallTurnsItTowardTheClearerSide() {
        var s = DragonHull.steer(0.3, 1, 0.4, 0.3, 0.12, 0.25, 6);
        assertTrue(s.turn() > 0, "turns right, where there is room");
        s = DragonHull.steer(0.3, 0.4, 1, 0.3, 0.12, 0.25, 6);
        assertTrue(s.turn() < 0, "turns left");
    }

    @Test
    void aWingTipHitTucksTheWings() {
        var s = DragonHull.steer(1, 0.5, 1, 1, 0.12, 0.25, 6);
        assertTrue(s.tuck());
        assertTrue(s.turn() < 0, "eases away from the right wing's side");
    }

    @Test
    void onlyAFastRamIntoAWallStaggers() {
        assertTrue(DragonHull.staggers(true, 1.0, 0, 0.1, 0, 0.6));
        assertFalse(DragonHull.staggers(false, 1.0, 0, 0.1, 0, 0.6), "not ramming");
        assertFalse(DragonHull.staggers(true, 0.5, 0, 0.0, 0, 0.6), "too slow");
        assertFalse(DragonHull.staggers(true, 1.0, 0, 0.9, 0, 0.6), "only grazed");
    }

    @Test
    void aWedgedDragonCountsUpAndProgressClearsIt() {
        assertEquals(1, DragonHull.stuckTicks(0, 1.0, 0.0, 0.1));
        assertEquals(0, DragonHull.stuckTicks(5, 1.0, 0.9, 0.1));
        assertEquals(4, DragonHull.stuckTicks(5, 0.0, 0.0, 0.1), "hovering in place eases off");
    }
}
