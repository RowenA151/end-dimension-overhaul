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

    private static DrifterLeap.Trim trim(double tuck, double brake) {
        return new DrifterLeap.Trim(1.0, tuck, brake, 0.8);
    }

    /** From {x, y, z speed}, {@code ticks} of a trimmed glide: {speed along, height gained, highest point}. */
    private static double[] trimmed(double[] v, double dive, DrifterLeap.Trim trim, int ticks) {
        double y = 0, top = 0;
        for (int t = 0; t < ticks; t++) {
            v = DrifterLeap.glide(v[0], v[1], v[2], 0.0, dive, 0.5, 2.0, 1.8, trim);
            y += v[1];
            top = Math.max(top, y);
        }
        return new double[] {v[2], y, top, v[1]};
    }

    @Test
    void aRiderPlungesSwoopsAndBrakes() {
        double[] dive = trimmed(new double[] {0, -0.25, 0.5}, 1.0, trim(1, 0), 30), plunge = trimmed(new double[] {0, -0.25, 0.5}, 1.0, trim(1.7, 0), 30);
        assertTrue(plunge[0] > dive[0] * 1.3 && plunge[1] < dive[1] * 1.5, "a plunge is hardly faster than a dive: " + plunge[0] + ", " + plunge[1]);
        // Nose up out of it, it climbs, but never back to where the dive began: a rider cannot stay up for ever.
        double[] swoop = trimmed(new double[] {0, plunge[3], plunge[0]}, -1.0, trim(1, 0), 80);
        assertTrue(swoop[0] < 0.6, "it keeps its speed as it climbs");
        double[] caught = trimmed(new double[] {0, 0, plunge[0]}, -1.0, trim(1, 0), 80);
        assertTrue(caught[2] > 2.0, "pulling up wins no height: " + caught[2]);
        for (int d = 5; d <= 60; d += 5)
            for (double tuck : new double[] {1.0, 1.7})
                for (double tip : new double[] {0.0, 0.3, 1.0}) {
                    double[] down = trimmed(new double[] {0, -0.25, 0.5}, tip, trim(tuck, 0), d), up = trimmed(new double[] {0, down[3], down[0]}, -1.0, trim(1, 0), 80);
                    assertTrue(down[1] + up[2] < 0, "after " + d + " ticks down at " + tip + " it swoops above where it began: " + (down[1] + up[2]));
                }
        double[] braked = trimmed(new double[] {0, -0.25, 0.5}, 0.0, trim(1, 0.7), 40), level = trimmed(new double[] {0, -0.25, 0.5}, 0.0, trim(1, 0), 40);
        // Still holding sprint from the run-up, looking ahead: the long glide, not a plunge.
        assertEquals(level[1], trimmed(new double[] {0, -0.25, 0.5}, 0.0, trim(1.7, 0), 40)[1], 1.0E-9);
        assertTrue(braked[0] < level[0] * 0.65 && braked[1] >= level[1] - 0.5, "braking does not slow it: " + braked[0]);
    }

    /** With Aileron: the lean lengthens a level glide and holds on to a dive's speed, but still never wins back a dive's height. */
    @Test
    void aGlideLeansTowardsAnElytras() {
        double lean = 0.35;
        double[] own = trimmed(new double[] {0, -0.25, 0.5}, 0.0, trim(1, 0), 100), leant = leant(new double[] {0, -0.25, 0.5}, 0.0, trim(1, 0), 100, lean);
        assertTrue(leant[1] > own[1] * 0.9 && leant[1] < -5, "a leant level glide sinks " + leant[1] + ", its own " + own[1]);
        double[] fast = {0, -0.6, 1.4}, kept = leant(fast, 0.0, trim(1, 0), 40, lean);
        assertTrue(kept[0] > trimmed(fast, 0.0, trim(1, 0), 40)[0] + 0.03, "it keeps no more of a dive's speed: " + kept[0]);
        for (int d = 5; d <= 60; d += 5)
            for (double tuck : new double[] {1.0, 1.7})
                for (double pitch : new double[] {0, 30, 45, 80})
                    for (double up : new double[] {-20, -40, -60}) {
                        double[] down = leant(new double[] {0, -0.25, 0.5}, pitch, trim(tuck, 0), d, lean), top = leant(new double[] {0, down[3], down[0]}, up, trim(1, 0), 120, lean);
                        assertTrue(down[1] + top[2] < 0, "after " + d + " ticks down at " + pitch + " it swoops at " + up + " above where it began: " + (down[1] + top[2]));
                    }
    }

    /** Not even at the most lean the config allows, the fastest cruise a leap can carry and a saddle: diving and pulling up in turn never climbs. */
    @Test
    void aLeantGlideCannotClimbByDivingAgainAndAgain() {
        for (double lean : new double[] {0.35, 0.7})
            for (double cruise : new double[] {0.5, 1.0, 1.4})
                for (int down = 5; down <= 60; down += 5)
                    for (int up = 5; up <= 80; up += 5)
                        for (double dive : new double[] {10, 20, 30, 45, 60})
                            for (double nose : new double[] {-10, -20, -30, -45, -60}) {
                                double[] v = {0, -0.2, cruise};
                                double y = 0, settled = 0;
                                for (int cycle = 0; cycle < 12; cycle++) {
                                    if (cycle == 4) settled = y;
                                    for (int t = 0; t < down + up; t++) {
                                        double pitch = t < down ? dive : nose;
                                        v = DrifterLeap.lean(DrifterLeap.glide(v[0], v[1], v[2], 0.0, DrifterLeap.dive(pitch), cruise, 2.0, 1.8, new DrifterLeap.Trim(1.7, t < down ? 1.7 : 1.0, 0.0, 0.8)),
                                                DrifterLeap.elytra(v[0], v[1], v[2], 0.0, Math.toRadians(pitch), 1.7), lean);
                                        y += v[1];
                                    }
                                }
                                assertTrue(y < settled, "lean " + lean + ", cruise " + cruise + ": " + down + " ticks at " + dive + " and " + up + " at " + nose + " climb " + (y - settled));
                            }
    }

    /** As {@link #trimmed}, for a look at {@code pitch} degrees, leant towards an elytra's flight. */
    private static double[] leant(double[] v, double pitch, DrifterLeap.Trim trim, int ticks, double lean) {
        double y = 0, top = 0;
        for (int t = 0; t < ticks; t++) {
            v = DrifterLeap.lean(DrifterLeap.glide(v[0], v[1], v[2], 0.0, DrifterLeap.dive(pitch), 0.5, 2.0, 1.8, trim), DrifterLeap.elytra(v[0], v[1], v[2], 0.0, Math.toRadians(pitch), 1.0), lean);
            y += v[1];
            top = Math.max(top, y);
        }
        return new double[] {v[2], y, top, v[1]};
    }

    @Test
    void aSwimmerGoesWhereItsRiderLooks() {
        assertEquals(0.0, DrifterLeap.slant(8), 1.0E-9);
        assertEquals(Math.toRadians(60), DrifterLeap.slant(60), 1.0E-9);
        assertEquals(-Math.toRadians(40), DrifterLeap.slant(-40), 1.0E-9);
        for (double p = 0; p < 89; p++) assertTrue(DrifterLeap.slant(p + 1) >= DrifterLeap.slant(p) && DrifterLeap.slant(p + 1) - DrifterLeap.slant(p) < 0.04, "a jump at " + p);
    }
}
