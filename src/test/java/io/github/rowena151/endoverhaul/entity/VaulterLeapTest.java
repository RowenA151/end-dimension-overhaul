package io.github.rowena151.endoverhaul.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VaulterLeapTest {
    /** The config defaults (vaulter.leapJumpMultiple, leapForward, airDrag, glideFallSpeed, chargeTicks). */
    private static final double MULTIPLE = 5.0, FORWARD = 0.5, DRAG = 0.98, GLIDE = 0.16;
    private static final int CHARGE_TICKS = 30;

    @Test
    void aNormalJumpIsAboutABlockAndAQuarter() {
        double h = VaulterLeap.height(VaulterLeap.NORMAL_JUMP);
        assertTrue(h > 1.2 && h < 1.3, "a normal jump reaches " + h);
        assertEquals(h, VaulterLeap.height(VaulterLeap.launchFor(h)), 1.0E-6);
    }

    @Test
    void aFullChargeLeapsAboutFiveNormalJumps() {
        double normal = VaulterLeap.height(VaulterLeap.NORMAL_JUMP);
        double full = VaulterLeap.height(VaulterLeap.up(1.0, MULTIPLE));
        assertEquals(5.0, full / normal, 0.01);
        assertEquals(normal, VaulterLeap.height(VaulterLeap.up(0.0, MULTIPLE)), 1.0E-6);
    }

    @Test
    void theChargeScalesTheLeap() {
        double prevH = 0, prevD = 0;
        for (double c = 0.0; c <= 1.0001; c += 0.25) {
            VaulterLeap.Flight f = VaulterLeap.flight(VaulterLeap.up(c, MULTIPLE), VaulterLeap.forward(c, FORWARD), DRAG, GLIDE);
            assertTrue(f.height() > prevH && f.distance() > prevD, "charge " + c + " does not leap higher and further");
            prevH = f.height();
            prevD = f.distance();
        }
    }

    @Test
    void itGlidesDownAfterTheTop() {
        double up = VaulterLeap.up(1.0, MULTIPLE);
        VaulterLeap.Flight glide = VaulterLeap.flight(up, FORWARD, DRAG, GLIDE), drop = VaulterLeap.flight(up, FORWARD, DRAG, 100.0);
        assertTrue(glide.ticks() > drop.ticks() * 1.5, "the glide is not slow: " + glide.ticks() + " vs " + drop.ticks() + " ticks");
        assertTrue(glide.distance() > 12 && glide.distance() < 30, "a full leap carries " + glide.distance() + " blocks");
        assertEquals(-GLIDE, VaulterLeap.glide(-1.0, GLIDE), 1.0E-9);
        assertEquals(0.3, VaulterLeap.glide(0.3, GLIDE), 1.0E-9);
    }

    @Test
    void theNubsLightOneByOne() {
        int last = 0;
        for (int t = 0; t <= CHARGE_TICKS; t++) {
            int lit = VaulterLeap.litNubs(VaulterLeap.charge(t, CHARGE_TICKS), Vaulter.NUBS);
            assertTrue(lit == last || lit == last + 1, "nubs jumped from " + last + " to " + lit);
            last = lit;
        }
        assertEquals(Vaulter.NUBS, last);
        assertEquals(0, VaulterLeap.litNubs(0.0, Vaulter.NUBS));
        assertEquals(1.0, VaulterLeap.charge(500, CHARGE_TICKS), 1.0E-9);
    }

    @Test
    void aGlideTurnsToItsHeadingWithoutGainingOrLosingSpeed() {
        double vx = 0, vz = 0.5; // south
        double yaw = Math.PI / 2; // west: -x
        for (int i = 0; i < 60; i++) {
            double[] v = VaulterLeap.steer(vx, vz, yaw, 0.07);
            assertEquals(0.5, Math.hypot(v[0], v[1]), 1.0E-9);
            assertTrue(v[0] <= vx + 1.0E-12, "it turned away from its heading");
            vx = v[0];
            vz = v[1];
        }
        assertEquals(-0.5, vx, 0.01);
        assertEquals(0.0, vz, 0.02);
        double[] off = VaulterLeap.steer(0.1, 0.5, yaw, 0.0), still = VaulterLeap.steer(0, 0, yaw, 1.0);
        assertEquals(0.1, off[0]);
        assertEquals(0.0, still[0]);
    }
}
