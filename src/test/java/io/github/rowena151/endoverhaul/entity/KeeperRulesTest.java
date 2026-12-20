package io.github.rowena151.endoverhaul.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class KeeperRulesTest {
    @Test
    void meleeStaysInsideItsSpread() {
        assertEquals(12 * 0.85, KeeperRules.melee(12, 0.15, 0.0), 1e-5);
        assertEquals(12.0, KeeperRules.melee(12, 0.15, 0.5), 1e-5);
        assertEquals(12 * 1.15, KeeperRules.melee(12, 0.15, 1.0), 1e-5);
        for (int i = 0; i < 100; i++) {
            float d = KeeperRules.melee(12, 0.15, i / 100.0);
            assertTrue(d >= 10.2F - 1e-4 && d <= 13.8F + 1e-4, "blow " + d);
        }
        assertEquals(12.0, KeeperRules.melee(12, 0.0, 0.9), 1e-5, "no spread");
        assertEquals(0.0, KeeperRules.melee(12, 5.0, 0.0), 1e-5, "spread clamped to 1, never negative");
    }

    @Test
    void noBlowSkipsAPhase() {
        // guard: a blow stops just inside Unbound, above the Bared threshold
        assertEquals(31F, KeeperRules.floor(KeeperRules.GUARD, 120F, 0.25, 0.15), 1e-4);
        // unbound: a blow stops at the last phase's floor, so the Bared Eye is fought
        assertEquals(18F, KeeperRules.floor(KeeperRules.UNBOUND, 120F, 0.25, 0.15), 1e-4);
        assertEquals(30F, KeeperRules.floor(KeeperRules.UNBOUND, 120F, 0.25, 0.9), 1e-4, "never above the Bared threshold");
        assertEquals(1F, KeeperRules.floor(KeeperRules.UNBOUND, 120F, 0.25, 0.0), 1e-4, "at least 1");
        assertEquals(0F, KeeperRules.floor(KeeperRules.BARED, 120F, 0.25, 0.15), 1e-4);
        assertEquals(0F, KeeperRules.floor(KeeperRules.DORMANT, 120F, 0.25, 0.15), 1e-4);
    }

    @Test
    void healthGrowsWithFightersUpToTheCap() {
        assertEquals(1.0, KeeperRules.healthMultiplier(1, 0.5, 4), 1e-9);
        assertEquals(1.0, KeeperRules.healthMultiplier(0, 0.5, 4), 1e-9);
        assertEquals(1.5, KeeperRules.healthMultiplier(2, 0.5, 4), 1e-9);
        assertEquals(2.5, KeeperRules.healthMultiplier(4, 0.5, 4), 1e-9);
        assertEquals(2.5, KeeperRules.healthMultiplier(9, 0.5, 4), 1e-9, "capped");
        assertEquals(1.0, KeeperRules.healthMultiplier(3, 0.0, 4), 1e-9, "scaling off");
    }

    @Test
    void everyFighterGetsAKey() {
        assertEquals(1, KeeperRules.keys(0, true, 4), "no fighter near: one key for anyone");
        assertEquals(3, KeeperRules.keys(3, true, 4));
        assertEquals(4, KeeperRules.keys(7, true, 4));
        assertEquals(1, KeeperRules.keys(3, false, 4));
    }
}
