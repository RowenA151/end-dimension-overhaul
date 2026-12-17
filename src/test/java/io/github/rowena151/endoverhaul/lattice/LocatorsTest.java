package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LocatorsTest {
    private static final long SEED = 20261214L;
    private static final ClusterLattice LATTICE = new ClusterLattice(SEED, LatticeSettings.DEFAULT);
    private static final LatticeGates GATES = new LatticeGates(LATTICE, 48000, 10000, 3000, 29_000_000);
    private static final FirstWellSites WELLS = new FirstWellSites(LATTICE, GATES, 256, 6, 0.55, 256, 96, 29_000_000);

    private static java.util.Optional<Locators.Target> locate(boolean travel, double x, double z, double ignore) {
        return Locators.nearest(travel, x, z, ignore, GATES, 400000, g -> true, WELLS, 4096, s -> true);
    }

    @Test
    void travelOffAimsAtTheNearestWell() {
        var well = WELLS.near(0, 0, 200000).get(0);
        double x = well.x() + 150, z = well.z() - 40;
        var want = WELLS.near(x, z, 4096).get(0);
        var got = locate(false, x, z, 0).orElseThrow();
        assertEquals(Locators.Kind.WELL, got.kind());
        assertEquals(want.x(), got.x());
        assertEquals(want.z(), got.z());
        // A locator built by a well passes over it to the next one.
        var on = locate(false, want.x(), want.z(), 96).orElseThrow();
        assertNotEquals(Locators.Target.of(want), on);
        assertTrue(on.distance(want.x(), want.z()) >= 96);
    }

    @Test
    void travelOnAimsAtTheNearestGateAndSkipsOnesThatDoNotStand() {
        var gates = GATES.near(0, 0, 400000);
        assertTrue(gates.size() >= 2);
        assertEquals(Locators.Target.of(gates.get(0)), locate(true, 0, 0, 0).orElseThrow());
        var sealed = gates.get(0);
        var next = Locators.nearest(true, 0, 0, 0, GATES, 400000, g -> !g.equals(sealed), WELLS, 4096, s -> true).orElseThrow();
        assertEquals(Locators.Target.of(gates.get(1)), next);
        assertEquals(Locators.Kind.GATE, next.kind());
    }

    @Test
    void nothingInReachIsEmpty() {
        assertTrue(Locators.nearest(false, 0, 0, 0, GATES, 400000, g -> true, WELLS, 4096, s -> false).isEmpty());
        assertTrue(Locators.nearest(true, 0, 0, 0, GATES, 10, g -> true, WELLS, 4096, s -> true).isEmpty());
    }
}
