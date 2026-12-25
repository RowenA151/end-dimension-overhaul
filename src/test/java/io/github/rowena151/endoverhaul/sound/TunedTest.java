package io.github.rowena151.endoverhaul.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TunedTest {
    @Test
    void fiveStepsAreAnOctave() {
        assertEquals(1, Tuned.step(0));
        assertEquals(2, Tuned.step(5), 1e-5);
        assertEquals(0.5F, Tuned.step(-5), 1e-5);
        assertEquals(Tuned.step(3) / 2, Tuned.step(-2), 1e-5);
    }

    /** No two notes of the scale are a semitone or a tritone apart, in any octave: those are what clang. */
    @Test
    void anyTwoNotesSoundWellTogether() {
        for (int i = -5; i <= 5; i++)
            for (int j = i + 1; j <= 5; j++) {
                long apart = Math.floorMod(Math.round(12 * Math.log(Tuned.step(j) / Tuned.step(i)) / Math.log(2)), 12);
                assertTrue(apart != 1 && apart != 6 && apart != 11, i + " and " + j);
            }
    }

    @Test
    void theCreaturesAreReal() {
        assertTrue(Tuned.is("chime_crawler"));
        assertTrue(SmallTable.of("chime_crawler") != null);
    }
}
