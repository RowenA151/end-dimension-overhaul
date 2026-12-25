package io.github.rowena151.endoverhaul.anim.grip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class StanceTest {
    private static final Stance.Build LOW = new Stance.Build(0.5, 0.5, 0.3, 1, 25, 0.5, 0.55, 0.3, 0.3);
    /** Front left and right, hind left and right. It looks to -z. */
    private static final double[][] FEET = {{0.25, -0.4}, {-0.25, -0.4}, {0.25, 0.4}, {-0.25, 0.4}};

    /** Two blocks of floor up to z 0, then a drop. */
    private static Surface ledge() {
        Surface s = new Surface();
        s.add(-5, -2, 0, 5, 0, 5);
        return s;
    }

    /** Stands at {@code z} looking north until it has settled. */
    private static Stance stand(Surface s, double x, double y, double z) {
        Stance st = new Stance(LOW, 4, 1);
        for (int i = 0; i < 120; i++) frame(st, s, x, y, z);
        return st;
    }

    private static void frame(Stance st, Surface s, double x, double y, double z) {
        st.body(s, x, y, z, 180, 1, true, 0.02);
        for (int f = 0; f < 4; f++) {
            Vector3d sole = new Vector3d(FEET[f][0], 0, FEET[f][1]);
            st.foot(f, s, sole, new Vector3d(FEET[f][0], 0.6, FEET[f][1]), sole, 0.7);
        }
        st.settle();
    }

    @Test
    void aFlatFloorLeavesTheClipsAlone() {
        assertFalse(stand(ledge(), 0, 0, 2).uneven());
    }

    @Test
    void itTipsOverABrinkAndDrawsItsFeetBack() {
        Stance st = stand(ledge(), 0, 0, 0.25);
        Vector3d nose = st.tilt().transform(new Vector3d(0, 0, -1));
        assertTrue(nose.y < -0.15, "its nose goes down over the drop: " + nose.y);
        assertFalse(st.hangs(0), "the edge is near enough to stand on");
        assertEquals(0.07, 0.25 - 0.4 + st.off(0).z, 0.01, "just inside the edge");
        assertEquals(0, st.off(2).length(), 0.01, "a foot with ground under it stays");
        assertTrue(stand(ledge(), 0, 0, 0.05).hangs(0), "too far out for its foot to come back");
    }

    @Test
    void aFootGoesDownASlabAndTheBodyWithIt() {
        Surface s = new Surface();
        s.add(-5, 0, -5, 0, 0.5, 5);
        s.add(0, -1, -5, 5, 0, 5);
        Stance st = stand(s, 0, 0.5, 0);
        assertEquals(-0.5, st.off(0).y, 0.01);
        assertEquals(0, st.off(1).y, 0.01);
        assertTrue(st.origin().y < -0.05, "it sinks so the lower foot reaches");
        assertTrue(st.origin().y >= -LOW.sink() - 0.01);
    }

    @Test
    void aStepUpIsTakenSmoothly() {
        Surface s = new Surface();
        s.add(-5, -1, -5, 5, 0, 5);
        s.add(-5, 0, -5, 5, 0.5, 0);
        Stance st = stand(s, 0, 0, 2);
        double last = 0, worst = 0;
        for (int i = 0; i < 150; i++) {
            double z = 2 - i * 0.02, y = z < 0.3 ? 0.5 : 0;
            frame(st, s, 0, y, z);
            worst = Math.max(worst, Math.abs(y + st.origin().y - last));
            last = y + st.origin().y;
        }
        assertTrue(worst < 0.16, "the body jumps " + worst);
        assertFalse(Math.abs(last - 0.5) > 0.03, "and is up there after");
    }

    @Test
    void aWallIsNoGround() {
        Surface s = ledge();
        s.add(-5, 0, 0, 5, 3, 1);
        assertTrue(Double.isNaN(s.floor(0, 0.5, 0.6, -1)));
        assertEquals(0, s.floor(0, 2, 0.6, -1));
        assertEquals(Double.NEGATIVE_INFINITY, s.floor(0, -1, 0.6, -1));
        assertFalse(s.ledge(new Vector3d(0, 0, -0.2), 0.6, -0.6, 0.05, 0.5, new Vector3d()), "nothing to stand on beside a wall's foot");
    }

    @Test
    void aLimbMovesItsEndAndKeepsItsBones() {
        Limb l = new Limb();
        Random r = new Random(5);
        for (int i = 0; i < 400; i++) {
            Vector3d hip = new Vector3d(0, 1.5, 0), knee = new Vector3d(r.nextGaussian() * 0.1, 0.8, -0.05 - r.nextDouble() * 0.3), end = new Vector3d(r.nextGaussian() * 0.1, 0.1, 0.1);
            double most = hip.distance(knee) + knee.distance(end);
            Vector3d to = new Vector3d(r.nextGaussian(), r.nextGaussian() - 1, r.nextGaussian()).normalize(most * (0.45 + 0.5 * r.nextDouble())).add(hip);
            l.solve(hip, knee, end, to, new Vector3d(1, 0, 0));
            Vector3d at = l.knee.transform(new Vector3d(end).sub(knee)).add(knee);
            l.hip.transform(at.sub(hip)).add(hip);
            assertEquals(0, at.distance(to), 0.03);
            l.solve(hip, knee, end, end, new Vector3d(1, 0, 0));
            assertEquals(0, l.knee.angle() + l.hip.angle(), 1.0E-6, "a foot that stays where it is changes nothing");
        }
    }

    @Test
    void aSoftBodySlumpsWhereNothingHoldsIt() {
        Sag sag = new Sag();
        for (int i = 0; i < 60; i++) sag.update(ledge(), 0, 0, 0, 180, 1, 0.5, 0.3, true, 0.05);
        assertTrue(sag.any());
        assertEquals(0, sag.at(0, 0.4), 0.01);
        assertTrue(sag.at(0, -0.5) > 0.9 && sag.at(0, -0.15) < sag.at(0, -0.4));
        for (int i = 0; i < 100; i++) sag.update(ledge(), 0, 0, 3, 180, 1, 0.5, 0.3, true, 0.05);
        assertFalse(sag.any());
    }

    @Test
    void aBodyInPlatesCurlsOnDownPastAnEdge() {
        Surface s = ledge();
        Grip g = new Grip(new Grip.Build(0.17, 0.45, 0.14, 0.05, 50, 0.8), 0, 3);
        double[] at = {-0.15, -0.35, -0.55}, turn = new double[3];
        for (int i = 0; i < 100; i++) {
            g.body(s, new Grip.Body(0, 0, 0, 180, 1, 0, 0, 0, true, false), 0.02);
            double before = 0;
            for (int j = 0; j < 3; j++) before = turn[j] = before + g.bend(j, s, new Vector3d(0, 0, at[j]), 0.26, before, Math.toRadians(34));
        }
        assertTrue(turn[2] > turn[1] && turn[1] > 0 && turn[2] > Math.toRadians(35), "each part lower than the one before it");
        assertTrue(turn[2] < Math.toRadians(90));
    }
}
