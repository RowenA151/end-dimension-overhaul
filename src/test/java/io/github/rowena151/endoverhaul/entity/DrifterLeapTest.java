package io.github.rowena151.endoverhaul.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DrifterLeapTest {
    /** The config defaults (drifters.leapPower, drifters.leapForward). */
    private static final double POWER = 1.5, FORWARD = 1.25;

    @Test
    void aFullChargeIsATrueLeap() {
        DrifterLeap.Arc arc = DrifterLeap.arc(POWER, FORWARD);
        assertTrue(arc.height() >= 12, "a full leap clears only " + arc.height() + " blocks");
        assertTrue(arc.distance() >= 30, "a full leap carries only " + arc.distance() + " blocks");
        assertTrue(arc.ticks() > 30 && arc.ticks() < 60, "a full leap is in the air " + arc.ticks() + " ticks");
    }

    @Test
    void theChargeScalesTheLeap() {
        assertEquals(0.4, DrifterLeap.charge(1), 0.01);
        assertEquals(1.0, DrifterLeap.charge(100), 1.0E-9);
        assertEquals(1.0, DrifterLeap.charge(500), 1.0E-9);
        double tap = DrifterLeap.charge(1), half = DrifterLeap.charge(50);
        DrifterLeap.Arc small = DrifterLeap.arc(POWER * tap, FORWARD * tap), mid = DrifterLeap.arc(POWER * half, FORWARD * half), full = DrifterLeap.arc(POWER, FORWARD);
        assertTrue(small.height() > 1 && small.height() < mid.height() && mid.height() < full.height(), "heights do not grow with the charge");
        assertTrue(small.distance() < mid.distance() && mid.distance() < full.distance(), "distances do not grow with the charge");
    }

    @Test
    void noLaunchNoFlight() {
        DrifterLeap.Arc none = DrifterLeap.arc(0, 0);
        assertEquals(0, none.ticks());
        assertEquals(0.0, none.height());
    }
}
