package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** A Dragon Egg on a Heart seeds a slain domain's life back: from what it has now, evenly, up to 1. */
class DomainSeedTest {
    private static final long FULL = 5 * 24000L;

    @Test
    void climbsEvenlyFromNothingToFull() {
        assertEquals(0.0, DomainLife.seedAdvance(0, 0, 0, FULL));
        assertEquals(0.5, DomainLife.seedAdvance(0, 0, FULL / 2, FULL), 1e-9);
        assertEquals(1.0, DomainLife.seedAdvance(0.5, 0, FULL / 2, FULL), 1e-9);
        assertEquals(1.0, DomainLife.seedAdvance(0.9, 0, FULL, FULL));
    }

    @Test
    void startsFromTheFadeLeftSoLifeNeverDips() {
        // A day after the kill (a third of a 3-day fade gone), the egg starts from two thirds, not from nothing.
        assertEquals(2 / 3.0 + 0.1, DomainLife.seedAdvance(0, 2 / 3.0, FULL / 10, FULL), 1e-9);
        // A kept seed above the fade carries on from itself.
        assertEquals(0.4 + 0.1, DomainLife.seedAdvance(0.4, 0.2, FULL / 10, FULL), 1e-9);
    }

    @Test
    void strengthIsTheMoreOfFadeAndSeed() {
        assertEquals(0.7, DomainLife.seeded(0.7, 0.3));
        assertEquals(0.3, DomainLife.seeded(0.0, 0.3));
        assertEquals(1.0, DomainLife.seeded(0.2, 1.5));
        assertEquals(0.0, DomainLife.seeded(-1, 0));
    }

    @Test
    void oddInputsAreSafe() {
        assertEquals(1.0, DomainLife.seedAdvance(0, 0, 10, 0));
        assertEquals(0.3, DomainLife.seedAdvance(0.3, 0, -5, FULL));
    }
}
