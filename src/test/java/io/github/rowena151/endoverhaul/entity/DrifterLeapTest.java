package io.github.rowena151.endoverhaul.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DrifterLeapTest {
    /** The config defaults (drifters.breachPower, drifters.leapForward, drifters.leapGravity). */
    private static final double POWER = 3.0, FORWARD = 1.25, GRAVITY = 0.04;

    @Test
    void aFullChargeIsATrueLeap() {
        DrifterLeap.Arc arc = DrifterLeap.arc(POWER, FORWARD, GRAVITY);
        // The void-tear sea lies about a hundred blocks under the islands' tops: a full charge reaches them.
        assertTrue(arc.height() >= 100, "a full leap clears only " + arc.height() + " blocks");
        assertTrue(arc.distance() >= 40, "a full leap carries only " + arc.distance() + " blocks");
        assertTrue(arc.ticks() > 100 && arc.ticks() < 200, "a full leap is in the air " + arc.ticks() + " ticks");
    }

    @Test
    void theChargeScalesTheLeap() {
        assertEquals(0.4, DrifterLeap.charge(1), 0.01);
        assertEquals(1.0, DrifterLeap.charge(100), 1.0E-9);
        assertEquals(1.0, DrifterLeap.charge(500), 1.0E-9);
        double tap = DrifterLeap.charge(1), half = DrifterLeap.charge(50);
        DrifterLeap.Arc small = DrifterLeap.arc(POWER * tap, FORWARD * tap, GRAVITY), mid = DrifterLeap.arc(POWER * half, FORWARD * half, GRAVITY), full = DrifterLeap.arc(POWER, FORWARD, GRAVITY);
        assertTrue(small.height() > 1 && small.height() < mid.height() && mid.height() < full.height(), "heights do not grow with the charge");
        assertTrue(small.distance() < mid.distance() && mid.distance() < full.distance(), "distances do not grow with the charge");
    }

    @Test
    void noLaunchNoFlight() {
        DrifterLeap.Arc none = DrifterLeap.arc(0, 0, GRAVITY);
        assertEquals(0, none.ticks());
        assertEquals(0.0, none.height());
    }

    @Test
    void aLeapKeepsTheSpeedItWasGoingAt() {
        double carry = 0.43; // a sprinting rider's cruise
        DrifterLeap.Arc still = DrifterLeap.arc(POWER, FORWARD, GRAVITY), moving = DrifterLeap.arc(POWER, FORWARD, GRAVITY, carry);
        assertEquals(still.ticks(), moving.ticks());
        assertEquals(still.distance() + carry * still.ticks(), moving.distance(), 1.0E-6);
        double v = carry + FORWARD;
        for (int t = 0; t < 500; t++) {
            double next = DrifterLeap.keep(v, carry);
            assertTrue(next >= carry && next <= v, "tick " + t + ": " + next);
            v = next;
        }
        assertEquals(carry, DrifterLeap.keep(carry, carry), 1.0E-12);
    }
}
