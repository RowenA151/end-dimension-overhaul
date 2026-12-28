package io.github.rowena151.endoverhaul.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VaultGuardsTest {
    private static final VaultGuards RULES = new VaultGuards(0.8, 1, 2, 6);

    @Test
    void neverOpensWithEveryGuardThere() {
        for (int most = 1; most <= 40; most++) assertFalse(RULES.opens(most, most), most + " guards and an open vault");
        assertTrue(RULES.opens(0, 0), "a vault nobody guards stays shut");
    }

    @Test
    void oneLeftOverDoesNotHoldIt() {
        for (int most = 2; most <= 5; most++) {
            assertTrue(RULES.opens(most, 1), "one of " + most + " holds it");
            if (most > 2) assertFalse(RULES.opens(most, 2), "two of " + most + " do not hold it");
        }
        for (int most = 6; most <= 40; most++) assertTrue(RULES.opens(most, 2), "two of " + most + " hold it");
        assertFalse(RULES.opens(6, 3));
    }

    @Test
    void fourFifthsIsEnoughHoweverMany() {
        assertTrue(RULES.opens(20, 4));
        assertFalse(RULES.opens(20, 5));
        assertTrue(new VaultGuards(0.8, 0, 0, 6).opens(5, 1));
        // everything must die if the settings say so
        VaultGuards all = new VaultGuards(1, 0, 0, 6);
        assertFalse(all.opens(8, 1));
        assertTrue(all.opens(8, 0));
    }

    @Test
    void itTellsHowManyMoreMustFall() {
        assertEquals(1, RULES.toFall(1, 1));
        assertEquals(1, RULES.toFall(2, 2));
        assertEquals(4, RULES.toFall(5, 5));
        assertEquals(1, RULES.toFall(6, 3));
        assertEquals(12, RULES.toFall(20, 16));
        assertEquals(0, RULES.toFall(20, 4));
    }
}
