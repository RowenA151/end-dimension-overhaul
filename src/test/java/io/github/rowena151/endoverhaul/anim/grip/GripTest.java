package io.github.rowena151.endoverhaul.anim.grip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class GripTest {
    private static final Grip.Build BUILD = new Grip.Build(0.35, 1.0, 0.42, 0.16);
    private static final double LEG = 1.6;
    private final Vector3d[] rest = new Vector3d[6], hips = new Vector3d[6];
    private final int[] group = {0, 1, 1, 0, 0, 1};

    GripTest() {
        for (int i = 0; i < 6; i++) {
            int side = i % 2 == 0 ? -1 : 1;
            rest[i] = new Vector3d(side * 0.9, 0, -0.7 + 0.6 * (i / 2));
            hips[i] = new Vector3d(side * 0.2, 0.34, -0.2 + 0.15 * (i / 2));
        }
    }

    /** A floor under y 0, and a block two high whose west face is at x 2. */
    private static Surface edge() {
        Surface s = new Surface();
        s.add(-10, -1, -10, 10, 0, 10);
        s.add(2, 0, -10, 5, 2, 10);
        return s;
    }

    private void step(Grip g, Surface s, double x, double y, double vx, double vy, boolean climbing) {
        g.body(s, new Grip.Body(x, y, 0, -90, 1, vx, vy, 0, true, climbing), 0.02);
        g.feet(s, rest, hips, rest, group, LEG);
    }

    @Test
    void aFlatFloorAndAFlatWallLeaveTheClipsAlone() {
        Surface s = edge();
        Grip g = new Grip(BUILD, 6, 0);
        for (int i = 0; i < 100; i++) step(g, s, -5 + i * 0.02, 0, 1, 0, false);
        assertEquals(0, g.rough(), 0.01);
        assertEquals(0, g.origin().y, 1.0E-6);
        Surface wall = new Surface();
        wall.add(2, -20, -10, 5, 20, 10);
        g = new Grip(BUILD, 6, 0);
        for (int i = 0; i < 100; i++) step(g, wall, 1.3, i * 0.02, 0, 1, true);
        assertEquals(0, g.rough(), 0.01);
        assertEquals(2, g.origin().x, 0.01, "it should lie on the wall");
        assertEquals(1, g.toWorld(new Vector3d(0, 0, -1), new Vector3d()).sub(g.origin()).y, 0.01, "head up the wall");
    }

    @Test
    void itRoundsATopEdgeSmoothlyWithItsFeetOnTheBlock() {
        Surface s = edge();
        Grip g = new Grip(BUILD, 6, 0);
        Vector3d last = null, up = new Vector3d(), foot = new Vector3d(), near = new Vector3d();
        double worst = 0;
        int held = 0, all = 0;
        for (int i = 0; i < 260; i++) {
            // up the face, then in over the top
            double y = Math.min(2, i * 0.02), x = 1.3 + Math.max(0, i - 100) * 0.02;
            step(g, s, x, y, i < 100 ? 0 : 1, i < 100 ? 1 : 0, i < 100);
            g.tilt().transform(up.set(0, 1, 0));
            if (last != null) worst = Math.max(worst, Math.toDegrees(last.angle(up)));
            last = new Vector3d(up);
            if (i < 60 || i > 200) continue;
            for (int f = 0; f < 6; f++) {
                all++;
                g.toWorld(g.foot(f, foot), foot);
                s.nearest(foot, near);
                if (near.distance(foot) < 0.2) held++; // on it, or in the middle of a step
            }
        }
        assertTrue(worst < 8, "the lean jumps " + worst + " degrees in a frame");
        assertEquals(1, last.y, 0.01, "flat again on top");
        assertTrue(held > 0.95 * all, held + " of " + all + " feet at the block");
    }

    @Test
    void aStandingFootStaysPut() {
        Surface s = edge();
        Grip g = new Grip(BUILD, 6, 0);
        for (int i = 0; i < 200; i++) step(g, s, 2.2, 2, 0, 0, false); // on the brink
        assertTrue(g.rough() > 0.9, "feet over the edge need holds");
        Vector3d a = new Vector3d(), b = new Vector3d();
        for (int f = 0; f < 6; f++) {
            g.toWorld(g.foot(f, a), a);
            step(g, s, 2.2, 2, 0, 0, false);
            g.toWorld(g.foot(f, b), b);
            assertEquals(0, a.distance(b), 1.0E-6);
        }
    }

    @Test
    void nothingRoundItLeavesItUpright() {
        Surface none = new Surface();
        Grip g = new Grip(BUILD, 6, 0);
        for (int i = 0; i < 50; i++) {
            g.body(none, new Grip.Body(0, 50, 0, 0, 1, 0, -5, 0, false, false), 0.02);
            g.feet(none, rest, hips, rest, group, LEG);
        }
        assertEquals(50, g.origin().y, 1.0E-6);
        assertEquals(0, g.rough(), 1.0E-6);
    }

    @Test
    void aSolvedLegPutsItsFootOnTheSpot() {
        LegSolver l = new LegSolver();
        Random r = new Random(3);
        for (int i = 0; i < 500; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            double thigh = 0.62 * side, shinX = 0.95 * side, shinY = -0.1;
            Vector3d foot = new Vector3d(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize(0.45 + r.nextDouble());
            l.solve(thigh, shinX, shinY, foot, new Vector3d(0.5 * side, 1, 0));
            Vector3d knee = new Vector3d(thigh, 0, 0);
            Vector3d at = new Vector3d(shinX, shinY, 0).rotateZ(l.knee).add(knee);
            l.hip.transform(at);
            assertEquals(0, at.distance(foot), 1.0E-6);
            assertTrue(l.hip.transform(knee).y >= Math.min(0, foot.y) - 0.62, "the knee points down");
        }
    }

    @Test
    void raysStopAtTheNearestFace() {
        Surface s = edge();
        assertEquals(1.5, s.ray(new Vector3d(0.5, 1, 0), new Vector3d(1, 0, 0), 5), 1.0E-9);
        assertEquals(-1, s.ray(new Vector3d(0.5, 1, 0), new Vector3d(1, 0, 0), 1));
        assertEquals(-1, s.ray(new Vector3d(0.5, 1, 0), new Vector3d(0, 1, 0), 9));
        assertFalse(s.out(new Vector3d(0, 5, 0), 1, 1, new Vector3d()));
    }
}
