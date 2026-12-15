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
}
