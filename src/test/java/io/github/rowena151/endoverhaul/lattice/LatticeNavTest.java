package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class LatticeNavTest {
    private static final LatticeNav.Params P = new LatticeNav.Params(51.2, 0.64, 1.28, 6, 64, 60);

    /** Minecraft yaw that looks from (x, z) toward (tx, tz). */
    private static float yawTo(double x, double z, double tx, double tz) {
        return (float) Math.toDegrees(Math.atan2(-(tx - x), tz - z));
    }

    @Test
    void lookingAtAGateCarriesYouThereAndArrives() {
        var home = new LatticeGates.Gate(0, 0, 0, 0);
        var far = new LatticeGates.Gate(4, 0, 200_000, 3_000);
        var s = LatticeNav.State.at(home);
        int ticks = 0;
        LatticeGates.Gate arrived = null;
        while (arrived == null && ticks < 20 * 60 * 10) {
            var st = LatticeNav.step(s, yawTo(s.x(), s.z(), far.x(), far.z()), 0, List.of(home, far), P);
            s = st.state();
            arrived = st.arrived();
            ticks++;
        }
        assertEquals(far, arrived);
        // About 1,024 End blocks a second once at speed: 200,000 blocks in a little over 3 minutes.
        assertTrue(ticks > 20 * 190 && ticks < 20 * 210, "took " + ticks + " ticks");
    }

    @Test
    void cruiseMakesAFarGateASecondsTrip() {
        var cruise = new LatticeNav.Params(51.2, 0.64, 1.28, 6, 64, 60, 60);
        var home = new LatticeGates.Gate(0, 0, 0, 0);
        var far = new LatticeGates.Gate(4, 0, 48_000, 3_000);
        var s = LatticeNav.State.at(home);
        int ticks = 0;
        LatticeGates.Gate arrived = null;
        while (arrived == null && ticks < 20 * 60) {
            var st = LatticeNav.step(s, yawTo(s.x(), s.z(), far.x(), far.z()), 0, List.of(home, far), cruise);
            s = st.state();
            arrived = st.arrived();
            ticks++;
        }
        assertEquals(far, arrived);
        assertTrue(ticks < 20 * 15, "took " + ticks + " ticks");
    }

    @Test
    void lookingAwaySlowsAndNeverArrivesAtTheEntryOnTheWayOut() {
        var home = new LatticeGates.Gate(0, 0, 0, 0);
        var far = new LatticeGates.Gate(4, 0, 100_000, 0);
        var s = LatticeNav.State.at(home);
        for (int i = 0; i < 100; i++) {
            var st = LatticeNav.step(s, yawTo(s.x(), s.z(), far.x(), far.z()), 0, List.of(home, far), P);
            assertNull(st.arrived(), "arrived at the entry gate while leaving it");
            s = st.state();
        }
        double fast = s.speed();
        assertTrue(fast > 40);
        for (int i = 0; i < 10; i++) s = LatticeNav.step(s, yawTo(s.x(), s.z(), far.x(), far.z()) + 90, 0, List.of(home, far), P).state();
        assertTrue(s.speed() < fast, "looking away did not slow");
        assertTrue(LatticeNav.step(s, yawTo(s.x(), s.z(), far.x(), far.z()), -80, List.of(far), P).aimed() == null, "looking up steered");
        // Coming back to the entry after leaving it does arrive.
        var back = LatticeNav.State.at(home);
        back = new LatticeNav.State(5000, 0, -1, 0, 51.2, true, 0, 0);
        LatticeGates.Gate got = null;
        for (int i = 0; i < 200 && got == null; i++) {
            var st = LatticeNav.step(back, yawTo(back.x(), back.z(), 0, 0), 0, List.of(home), P);
            back = st.state();
            got = st.arrived();
        }
        assertEquals(home, got);
    }

    @Test
    void atSpeedYouStreamPastGatesYouAreNotLookingAt() {
        var home = new LatticeGates.Gate(0, 0, 0, 0);
        var mid = new LatticeGates.Gate(1, 0, 50_000, 20);
        var far = new LatticeGates.Gate(2, 0, 100_000, 0);
        var s = LatticeNav.State.at(home);
        LatticeGates.Gate arrived = null;
        for (int i = 0; i < 20 * 200 && arrived == null; i++) {
            var st = LatticeNav.step(s, yawTo(s.x(), s.z(), far.x(), far.z()), 0, List.of(home, mid, far), P);
            s = st.state();
            arrived = st.arrived();
        }
        assertEquals(far, arrived, "stopped at a gate on the way");
        // Coasting slowly past a gate does stop there.
        var slow = new LatticeNav.State(49_990, 0, 1, 0, 5, true, 0, 0);
        var st = LatticeNav.step(slow, 90, 0, List.of(mid), P); // looking west, away
        assertEquals(mid, st.arrived());
    }

    @Test
    void segmentDistanceCatchesAFastPass() {
        assertEquals(10, LatticeNav.segmentDistance(-100, 0, 100, 0, 0, 10), 1e-9);
        assertEquals(Math.hypot(50, 10), LatticeNav.segmentDistance(-100, 0, -50, 0, 0, 10), 1e-9);
    }

    /**
     * Rowen: "not allow you to properly target a exit constellation". A gaze on any part of a constellation as drawn,
     * pitch and all, locks its gate; a lock holds through a glance just past its edge; empty sky locks nothing.
     */
    @Test
    void aimingAtAnyStarOfAConstellationLocksItsGate() {
        var sky = LatticeSky.Params.DEFAULT;
        var s = new LatticeNav.State(0, 0, 0, 1, 0, false, 0, 0);
        var near = new LatticeGates.Gate(0, 0, 0, 30_000);
        var other = new LatticeGates.Gate(0, 1, 40_000, 0);
        var visible = java.util.List.of(near, other);
        var cs = LatticeSky.constellations(0, 0, java.util.List.of(new int[] {near.x(), near.z()}, new int[] {other.x(), other.z()}), 0, 0, 0, 0, false, sky);
        var c = cs.get(0);
        assertTrue(c.radiusDegrees() > 6, "a near gate's constellation is wider than the old yaw cone");
        // Its furthest star from the centre: under the old yaw-only aim this could fall outside the cone.
        LatticeSky.Star edge = c.stars().get(0);
        double worst = -1;
        for (var st : c.stars()) {
            double cos = st.dir().x() * c.centre().x() + st.dir().y() * c.centre().y() + st.dir().z() * c.centre().z();
            if (1 - cos > worst) {
                worst = 1 - cos;
                edge = st;
            }
        }
        assertEquals(near, LatticeNav.aimSky(s, edge.dir().x(), edge.dir().y(), edge.dir().z(), visible, sky, 6, null));
        // Straight up (well away from every band) and straight back: nothing.
        assertNull(LatticeNav.aimSky(s, 0, 1, 0, visible, sky, 6, null));
        // A glance just past the edge keeps a held lock but would not make a new one.
        double reach = Math.toRadians(c.radiusDegrees() + 9);
        var d = c.centre();
        double pl = Math.hypot(d.x(), d.z()), px = -d.z() / pl, pz = d.x() / pl; // horizontal, at right angles to the centre
        double ex = d.x() * Math.cos(reach) + px * Math.sin(reach), ey = d.y() * Math.cos(reach), ez = d.z() * Math.cos(reach) + pz * Math.sin(reach);
        assertNull(LatticeNav.aimSky(s, ex, ey, ez, visible, sky, 6, null));
        assertEquals(near, LatticeNav.aimSky(s, ex, ey, ez, visible, sky, 6, near));
    }

    /** Review: from the entry gate itself, a look at its own constellation must not lock it (0/0 heading, NaN trip). */
    @Test
    void theGateUnderfootNeverLocks() {
        var sky = LatticeSky.Params.DEFAULT;
        var entry = new LatticeGates.Gate(0, 0, 0, 0);
        var s = LatticeNav.State.at(entry);
        var cs = LatticeSky.constellations(s.x(), s.z(), java.util.List.of(new int[] {0, 0}), 0, 0, 0, 0, false, sky);
        var c = cs.get(0).centre();
        assertNull(LatticeNav.aimSky(s, c.x(), c.y(), c.z(), java.util.List.of(entry), sky, 6, entry));
        var step = LatticeNav.step(s, entry, java.util.List.of(entry), P);
        assertFalse(Double.isNaN(step.state().x()), "aiming at the gate underfoot gave a NaN position");
    }
    /** Smoke seed 4: a lock on a gate on the way held on after the look moved onto the far gate's constellation. */
    @Test
    void lookingInsideAnotherConstellationTakesTheLockFromAHeldNeighbour() {
        var sky = LatticeSky.Params.DEFAULT;
        var s = new LatticeNav.State(0, 0, 0, 1, 0, true, 0, 0);
        // Two gates almost in a line: the near one is drawn wide, the far one small beside it.
        var near = new LatticeGates.Gate(0, 0, 1_500, 20_000);
        var far = new LatticeGates.Gate(0, 1, 4_000, 90_000);
        var visible = java.util.List.of(near, far);
        var cs = LatticeSky.constellations(0, 0, java.util.List.of(new int[] {near.x(), near.z()}, new int[] {far.x(), far.z()}), 0, 0, 0, 0, false, sky);
        var c = cs.get(1).centre();
        assertEquals(far, LatticeNav.aimSky(s, c.x(), c.y(), c.z(), visible, sky, 6, near));
        assertEquals(far, LatticeNav.aimSky(s, c.x(), c.y(), c.z(), visible, sky, 6, null));
    }
}
