package io.github.rowena151.endoverhaul.fray;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class FrayRulesTest {
    private static final UUID A = new UUID(0, 1), B = new UUID(0, 2);

    @Test
    void aStrangersBlowTurnsItUnlessItIsBusy() {
        assertTrue(FrayRules.turns(false, 100, FrayRules.NEVER, 60));
        assertFalse(FrayRules.turns(true, 100, 60, 60), "it traded blows two seconds ago");
        assertTrue(FrayRules.turns(true, 120, 60, 60));
    }

    @Test
    void itTiresOfAFoeItCannotReach() {
        assertFalse(FrayRules.tired(300, 100, 200));
        assertTrue(FrayRules.tired(301, 100, 200));
    }

    @Test
    void nobodyDiesOfAQuarrel() {
        assertEquals(4, FrayRules.spared(4, 20));
        assertEquals(2, FrayRules.spared(500, 3));
        assertEquals(0, FrayRules.spared(5, 1));
        assertEquals(0, FrayRules.spared(5, 0.5F), "it is never healed by a blow");
    }

    @Test
    void theLoserGivesWay() {
        assertFalse(FrayRules.yields(17, 40, 0.4));
        assertTrue(FrayRules.yields(16, 40, 0.4));
        assertTrue(FrayRules.yields(2, 4, 0.4), "a small one at its last two points");
    }

    @Test
    void theLastHandInItCounts() {
        assertNull(FrayRules.hand(null, FrayRules.NEVER, null, FrayRules.NEVER, 5, 200));
        assertEquals(A, FrayRules.hand(A, 100, B, 90, 200, 200));
        assertEquals(B, FrayRules.hand(A, 90, B, 100, 200, 200));
        assertEquals(B, FrayRules.hand(A, 0, B, 100, 250, 200), "A's hand was too long ago");
        assertEquals(A, FrayRules.hand(A, 100, null, FrayRules.NEVER, 300, 200));
        assertNull(FrayRules.hand(A, 100, null, FrayRules.NEVER, 301, 200));
    }

    @Test
    void onlyAHardFlingCrashes() {
        assertEquals(0, FrayRules.crash(0.7, 0.8, 3, 4, 8));
        assertEquals(3, FrayRules.crash(0.8, 0.8, 3, 4, 8), 1e-9);
        assertEquals(5, FrayRules.crash(1.3, 0.8, 3, 4, 8), 1e-9);
        assertEquals(8, FrayRules.crash(9, 0.8, 3, 4, 8), 1e-9);
    }

    @Test
    void aKnockAddsToHalfOfWhatItMovedAt() {
        assertEquals(0.4, FrayRules.flung(0, 0, 0.4, 2, 0), 1e-9);
        assertEquals(0.7, FrayRules.flung(-0.4, 0, 0.5, 1, 0), 1e-9);
        assertEquals(0, FrayRules.flung(1, 0, 0, 1, 0));
    }
}
