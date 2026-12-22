package io.github.rowena151.endoverhaul.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DrifterLeapTest {
    /** The config defaults (drifters.breachHeight, drifters.leapForward, drifters.leapGravity). */
    private static final double HEIGHT = 125.0, FORWARD = 1.25, GRAVITY = 0.04, POWER = DrifterLeap.launchFor(HEIGHT, GRAVITY);

    @Test
    void aFullChargeIsATrueLeap() {
        DrifterLeap.Arc arc = DrifterLeap.arc(POWER, FORWARD, GRAVITY);
        // The void-tear sea lies about a hundred blocks under the islands' tops: a full charge reaches them.
        assertTrue(arc.height() >= 120 && Math.abs(arc.height() - HEIGHT) < 1.0, "a full leap clears only " + arc.height() + " blocks");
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
        // Vanilla's bar sinks back to about 80 when jump is held on past full: that is still a full charge.
        for (int bar = 80; bar <= 100; bar++) assertEquals(1.0, DrifterLeap.charge(bar), 1.0E-9);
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

    /** Flies a glide level or tipped for {@code ticks} from {@code v}; returns {x, y, z speed, height, distance}. */
    private static double[] fly(double[] v, double dive, int ticks) {
        double y = 0, along = 0;
        for (int t = 0; t < ticks; t++) {
            v = DrifterLeap.glide(v[0], v[1], v[2], 0.0, dive, 0.5, 2.0, 1.8);
            assertTrue(v[1] <= 0, "a glide climbed: " + v[1]);
            y += v[1];
            along += v[2];
        }
        return new double[] {v[0], v[1], v[2], y, along};
    }

    @Test
    void aFallIsAGlideTheRiderTips() {
        double[] level = fly(new double[] {0, 0, 0.5}, 0.0, 400), down = fly(new double[] {0, 0, 0.5}, 1.0, 400), up = fly(new double[] {0, 0, 0.5}, -1.0, 400);
        assertEquals(2.0, level[4] / -level[3], 0.1);
        assertTrue(down[2] > level[2] * 1.5 && down[1] < level[1] * 2, "a dive is not faster and steeper");
        assertTrue(up[2] < level[2], "nose up spends no speed");
        // Pulled up out of a dive, the speed it gathered carries it nearly flat for a while; held up for good, it goes no further than level.
        double[] pulled = fly(new double[] {0, 0, 0.9}, -1.0, 20);
        assertTrue(pulled[4] / -pulled[3] > 3.0, "pulling up out of a dive does not flatten it: " + pulled[4] / -pulled[3]);
        assertTrue(up[4] / -up[3] < 2.0, "holding the nose up for good out-glides level flight");
        // Something falling fast eases into the glide: no snap.
        double[] caught = DrifterLeap.glide(0, -2.0, 0, 0, 0, 0.5, 2.0, 1.8);
        assertTrue(caught[1] < -1.5, "the glide snaps");
        assertEquals(0.0, DrifterLeap.dive(10), 1.0E-9);
        assertEquals(1.0, DrifterLeap.dive(90), 1.0E-9);
        assertEquals(-1.0, DrifterLeap.dive(-60), 1.0E-9);
    }
}
