package io.github.rowena151.endoverhaul.rift;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RiftExtrasTest {
    private static final RiftExtras.Settings S = RiftExtras.Settings.DEFAULT;
    private static final RiftExtras.Land LAND = (x, z) -> true;
    private static final RiftExtras.Clear CLEAR = (x, z) -> true;

    @Test
    void everySatelliteHasOneToFourGatesFartherOutThanItself() {
        ClusterLattice l = new ClusterLattice(20261214L, LatticeSettings.DEFAULT);
        int e = l.settings().endScale();
        int[] byCount = new int[RiftExtras.MAX + 1];
        int targets = 0;
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++) {
                Cluster c = l.cluster(i, j);
                for (Satellite s : c.satellites()) {
                    List<RiftExtras.Extra> xs = RiftExtras.plan(l, s, S, LAND, CLEAR);
                    assertTrue(xs.size() >= 1 && xs.size() <= RiftExtras.MAX, "count " + xs.size());
                    byCount[xs.size()]++;
                    double satFromEyrie = Math.hypot(s.x() - c.centerX(), s.z() - c.centerZ()) * e;
                    Set<Long> spots = new HashSet<>();
                    double last = 0;
                    for (RiftExtras.Extra x : xs) {
                        double out = Math.hypot(x.farX() - s.x() * (double) e, x.farZ() - s.z() * (double) e);
                        // Each further one is further out, and past the satellite from the Eyrie (more than one node).
                        assertTrue(out > last, "gate " + x.n() + " is not further out");
                        last = out;
                        assertTrue(Math.hypot(x.farX() - c.centerX() * (double) e, x.farZ() - c.centerZ() * (double) e) > satFromEyrie - 200,
                                "gate " + x.ref() + " leads back toward the Eyrie");
                        // Waystones stand on the ring round the room, each on its own spot.
                        double ring = Math.hypot(x.nearX() - s.x() * (double) e, x.nearZ() - s.z() * (double) e);
                        assertEquals(S.ring(), ring, 1.5);
                        assertTrue(spots.add(((long) x.nearX() << 32) ^ x.nearZ()), "two waystones share a spot");
                        if (x.kind() == RiftExtras.Kind.TARGET) {
                            targets++;
                            assertEquals(xs.size(), x.n(), "only the farthest leads to a target");
                        }
                        assertEquals(x, RiftExtras.fromRef(l, x.ref(), S, LAND, CLEAR));
                        assertNotEquals(x.pair(l.seed()), RiftLattice.pairId(l.seed(), s));
                    }
                }
            }
        // Each further gate is rarer.
        assertTrue(byCount[1] > byCount[2] && byCount[2] > byCount[3], java.util.Arrays.toString(byCount));
        assertTrue(targets > 0, "no gate leads to a target");
    }

    @Test
    void kindsAlternateAndPlansAreStable() {
        ClusterLattice l = new ClusterLattice(42L, LatticeSettings.DEFAULT);
        for (Satellite s : l.cluster(1, 0).satellites()) {
            List<RiftExtras.Extra> a = RiftExtras.plan(l, s, S, LAND, CLEAR), b = RiftExtras.plan(l, s, S, LAND, CLEAR);
            assertEquals(a, b);
            for (int k = 1; k < a.size(); k++) {
                RiftExtras.Extra x = a.get(k), prev = a.get(k - 1);
                if (x.kind() != RiftExtras.Kind.TARGET && prev.kind() != RiftExtras.Kind.TARGET) assertNotEquals(prev.kind(), x.kind());
            }
        }
    }

    @Test
    void noLandNoGateAndChancesTurnThemOff() {
        ClusterLattice l = new ClusterLattice(7L, LatticeSettings.DEFAULT);
        Satellite s = l.cluster(0, 0).satellites().get(0);
        // With ground only under the satellite's own point the gates still stand (their shrines hang over the void);
        // with none there (its arrival room may not generate) there are none; off every clear site, none but a target
        // (which needs no site of its own); with no chance, none at all.
        int e = l.settings().endScale(), px = s.x() * e, pz = s.z() * e;
        assertFalse(RiftExtras.plan(l, s, S, (x, z) -> x == px && z == pz, CLEAR).isEmpty());
        assertTrue(RiftExtras.plan(l, s, S, (x, z) -> false, CLEAR).isEmpty());
        for (RiftExtras.Extra x : RiftExtras.plan(l, s, S, LAND, (x, z) -> false)) assertEquals(RiftExtras.Kind.TARGET, x.kind());
        RiftExtras.Settings off = new RiftExtras.Settings(new double[] {0, 1, 1, 1}, 320, 256, 0.8, 0.35, 15, 96, 10);
        assertTrue(RiftExtras.plan(l, s, off, LAND, CLEAR).isEmpty());
        RiftExtras.Settings all = new RiftExtras.Settings(new double[] {1, 1, 1, 1}, 320, 256, 0.8, 0.0, 15, 96, 10);
        assertEquals(4, RiftExtras.plan(l, s, all, LAND, CLEAR).size());
    }

    @Test
    void aboutAThirdOfSatellitesHaveAWayToAKeeper() {
        // A lone gate may lead to a Keeper too, so the route shows up on about targetChance of satellites (not just those
        // with two or more gates).
        int sats = 0, routes = 0, lone = 0;
        for (long seed : new long[] {1L, 20261214L, -9L}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            for (int i = -3; i <= 3; i++)
                for (int j = -3; j <= 3; j++)
                    for (Satellite s : l.cluster(i, j).satellites()) {
                        List<RiftExtras.Extra> xs = RiftExtras.plan(l, s, S, LAND, CLEAR);
                        sats++;
                        if (xs.stream().anyMatch(x -> x.kind() == RiftExtras.Kind.TARGET)) {
                            routes++;
                            if (xs.size() == 1) lone++;
                        }
                    }
        }
        double share = routes / (double) sats;
        assertEquals(S.targetChance(), share, 0.06, routes + " of " + sats + " satellites");
        assertTrue(lone > 0, "a lone gate never leads to a Keeper");
    }
}
