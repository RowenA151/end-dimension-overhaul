package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DragonCombatRulesTest {
    @Test
    void fightSizeIsAtLeastOneAndCapped() {
        assertEquals(1, DragonCombatRules.fightSize(0, 4));
        assertEquals(1, DragonCombatRules.fightSize(1, 4));
        assertEquals(3, DragonCombatRules.fightSize(3, 4));
        assertEquals(4, DragonCombatRules.fightSize(9, 4));
        assertEquals(1, DragonCombatRules.fightSize(5, 0), "a cap below one still counts the one fighting");
    }

    @Test
    void healthGrowsPerFighter() {
        assertEquals(1.0, DragonCombatRules.healthMultiplier(1, 0.35), 1e-9);
        assertEquals(1.35, DragonCombatRules.healthMultiplier(2, 0.35), 1e-9);
        assertEquals(2.05, DragonCombatRules.healthMultiplier(4, 0.35), 1e-9);
        assertEquals(1.0, DragonCombatRules.healthMultiplier(4, 0.0), 1e-9);
        assertEquals(1.0, DragonCombatRules.healthMultiplier(0, 0.35), 1e-9);
    }

    /** With the shipped defaults an Eyrie dragon's repeat kill (500) always pays more than a wild one (400), alone or not. */
    @Test
    void anEyrieDragonPaysMoreThanAWildOne() {
        for (int n = 1; n <= 4; n++) {
            int eyrie = DragonCombatRules.scaledXp(500, n, 0.5), wild = DragonCombatRules.scaledXp(400, n, 0.5);
            assertTrue(eyrie > wild, n + " fighters: Eyrie " + eyrie + " wild " + wild);
            if (n > 1) assertTrue(wild > DragonCombatRules.scaledXp(400, n - 1, 0.5), "more fighters, more XP");
        }
        assertEquals(1000, DragonCombatRules.scaledXp(500, 3, 0.5));
        assertEquals(0, DragonCombatRules.scaledXp(0, 3, 0.5));
        assertEquals(0, DragonCombatRules.extraScales(1, 1));
        assertEquals(3, DragonCombatRules.extraScales(4, 1));
    }

    @Test
    void unownedBlastsHitSofterAndNeedSomeoneToBlame() {
        assertEquals(5.0F, DragonCombatRules.unownedDamage(10.0F, true, true, 0.5, false), 1e-6);
        assertEquals(0.0F, DragonCombatRules.unownedDamage(10.0F, true, false, 0.5, false), 1e-6);
        assertEquals(5.0F, DragonCombatRules.unownedDamage(10.0F, true, false, 0.5, true), 1e-6);
        assertEquals(10.0F, DragonCombatRules.unownedDamage(10.0F, false, true, 0.5, false), 1e-6);
        assertEquals(10.0F, DragonCombatRules.unownedDamage(10.0F, true, true, 2.0, false), 1e-6, "a share above one is clamped");
    }
}
