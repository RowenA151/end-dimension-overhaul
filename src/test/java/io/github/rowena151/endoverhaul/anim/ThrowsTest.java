package io.github.rowena151.endoverhaul.anim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ThrowsTest {
    private static Throws of(double speed, double forward, long sinceDown) {
        return Throws.of(speed, forward, sinceDown, 0.5, 80);
    }

    @Test
    void aPlainHitStaggersAndASprintingOnePutsDown() {
        assertEquals(Throws.LIGHT, of(0.4, -0.4, 1000));
        assertEquals(Throws.HARD, of(0.7, -0.7, 1000));
        assertEquals(Throws.HARD, of(0.7, 0, 1000)); // from the side
        assertEquals(Throws.NONE, of(0.03, -0.03, 1000));
    }

    @Test
    void whatResistsIsPutDownLess() {
        assertEquals(Throws.LIGHT, of(0.7 * 0.6, -0.7 * 0.6, 1000));
    }

    @Test
    void itIsNotPutDownAgainAtOnce() {
        assertEquals(Throws.LIGHT, of(0.7, -0.7, 79));
        assertEquals(Throws.HARD, of(0.7, -0.7, 80));
    }

    @Test
    void fromBehindItPitchesForwardAndItsOwnPaceIsNoThrow() {
        assertEquals(Throws.FORWARD, of(0.4, 0.4, 1000));
        assertEquals(Throws.NONE, of(0.1, 0.1, 1000));
    }

    @Test
    void nothingPutsItDownWhenSwitchedOff() {
        assertEquals(Throws.LIGHT, Throws.of(2, -2, 1000, 0, 80));
    }
}
