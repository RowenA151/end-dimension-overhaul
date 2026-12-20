package io.github.rowena151.endoverhaul.chorus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChorusMixTest {
    @Test
    void unstableOnlyAtTheEdgeOfALivingDomain() {
        assertEquals(0, ChorusMix.unstableShare(0.0, false, 0.8, 0.5, 0.6));
        assertEquals(0, ChorusMix.unstableShare(0.8, false, 0.8, 0.5, 0.6));
        assertEquals(0.25, ChorusMix.unstableShare(0.9, false, 0.8, 0.5, 0.6), 1e-9);
        assertEquals(0.5, ChorusMix.unstableShare(1.0, false, 0.8, 0.5, 0.6), 1e-9);
        assertEquals(0.5, ChorusMix.unstableShare(1.4, false, 0.8, 0.5, 0.6), 1e-9);
    }

    @Test
    void deadDomainsGrowUnstableEverywhere() {
        assertEquals(0.6, ChorusMix.unstableShare(0.0, true, 0.8, 0.5, 0.6), 1e-9);
        assertEquals(0.6, ChorusMix.unstableShare(1.0, true, 0.8, 0.5, 0.6), 1e-9);
        assertEquals(0.9, ChorusMix.unstableShare(1.0, true, 0.8, 0.9, 0.6), 1e-9);
    }

    @Test
    void pickSplitsTheRoll() {
        int[] n = new int[3];
        for (int i = 0; i < 10000; i++) n[ChorusMix.pick(i / 10000.0, 0.2, 0.1)]++;
        assertEquals(2000, n[ChorusMix.UNSTABLE]);
        assertEquals(800, n[ChorusMix.STABLE]);
        assertEquals(7200, n[ChorusMix.PLAIN]);
        assertTrue(ChorusMix.pick(0.99, 0, 0) == ChorusMix.PLAIN);
    }
}
