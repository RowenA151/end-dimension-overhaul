package io.github.rowena151.endoverhaul.custodian;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CustodianRulesTest {
    @Test
    void shutPlatesTakeAShareAndOpenOnesTakeItAll() {
        assertEquals(0.3, CustodianRules.damageShare(false, 0.3), 1e-9);
        assertEquals(1.0, CustodianRules.damageShare(true, 0.3), 1e-9);
        assertEquals(1.0, CustodianRules.damageShare(false, 4), 1e-9);
    }

    @Test
    void itBlinksOnlyUnwatchedUnpinnedRestedAndFarEnough() {
        assertTrue(CustodianRules.mayBlink(true, false, false, 100, 60, 8, 3.5));
        assertFalse(CustodianRules.mayBlink(true, true, false, 100, 60, 8, 3.5), "watched");
        assertFalse(CustodianRules.mayBlink(true, false, true, 100, 60, 8, 3.5), "pinned");
        assertFalse(CustodianRules.mayBlink(true, false, false, 10, 60, 8, 3.5), "cooling down");
        assertFalse(CustodianRules.mayBlink(true, false, false, 100, 60, 2, 3.5), "already close");
        assertFalse(CustodianRules.mayBlink(false, false, false, 100, 60, 8, 3.5), "no target");
    }

    @Test
    void watchedOrPinnedItWalksSlowly() {
        assertEquals(0.35, CustodianRules.speedShare(true, false, 0.35), 1e-9);
        assertEquals(0.35, CustodianRules.speedShare(false, true, 0.35), 1e-9);
        assertEquals(1.0, CustodianRules.speedShare(false, false, 0.35), 1e-9);
    }

    @Test
    void itsRoomIsABoxAndNothingBeyondItIsItsBusiness() {
        assertTrue(CustodianRules.within(0, 1, 0, -4, 0, -4, 5, 4, 5, 0));
        assertFalse(CustodianRules.within(0, -0.1, 0, -4, 0, -4, 5, 4, 5, 0), "the floor below");
        assertFalse(CustodianRules.within(5.5, 1, 0, -4, 0, -4, 5, 4, 5, 0), "behind the wall");
        assertTrue(CustodianRules.within(5.5, 1, 0, -4, 0, -4, 5, 4, 5, 4), "within the margin it follows to");
    }

    @Test
    void itMendsOnlyLongAfterTheLastOfThem() {
        assertFalse(CustodianRules.mends(0, 200));
        assertFalse(CustodianRules.mends(199, 200));
        assertTrue(CustodianRules.mends(200, 200));
    }

    @Test
    void itComesLooseOverItsCitysDecay() {
        long days = 10 * 24000L;
        assertEquals(0, CustodianRules.loosening(false, false, 999999, days), 1e-9);
        assertEquals(0.5, CustodianRules.loosening(true, false, days / 2, days), 1e-9);
        assertEquals(1, CustodianRules.loosening(true, false, days * 3, days), 1e-9);
        assertEquals(1, CustodianRules.loosening(true, true, 0, days), 1e-9);
        assertEquals(0, CustodianRules.platesShed(0, 8));
        assertEquals(4, CustodianRules.platesShed(0.5, 8));
        assertEquals(7, CustodianRules.platesShed(0.999, 8), "the last plate holds until the end");
        assertEquals(8, CustodianRules.platesShed(1, 8));
    }

    @Test
    void onlyItsTargetsGazeHoldsItShut() {
        assertTrue(CustodianRules.watched(true, true, true, false));
        assertFalse(CustodianRules.watched(true, false, true, false), "a friend's gaze held it shut");
        assertTrue(CustodianRules.watched(true, false, true, true), "anyWatcherShuts: any gaze holds it");
        assertTrue(CustodianRules.watched(false, false, true, false), "on its round anyone's gaze stills it");
        assertFalse(CustodianRules.watched(false, false, false, false));
    }

    @Test
    void coopHealthScalesPerFighterUpToTheCap() {
        assertEquals(1.0, CustodianRules.healthMultiplier(1, 0.5, 4), 1e-9);
        assertEquals(1.0, CustodianRules.healthMultiplier(0, 0.5, 4), 1e-9, "nobody counted is one");
        assertEquals(2.0, CustodianRules.healthMultiplier(3, 0.5, 4), 1e-9);
        assertEquals(2.5, CustodianRules.healthMultiplier(9, 0.5, 4), 1e-9, "capped at maxFighters");
        assertEquals(1.0, CustodianRules.healthMultiplier(4, 0.0, 4), 1e-9, "0 turns scaling off");
    }
}
