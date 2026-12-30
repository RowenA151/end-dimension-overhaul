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
    void everySatelliteHasOneDungeonGateAndAtMostOneMore() {
        ClusterLattice l = new ClusterLattice(20261214L, LatticeSettings.DEFAULT);
        int e = l.settings().endScale();
        int[] byCount = new int[RiftExtras.MAX + 1];
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++) {
                Cluster c = l.cluster(i, j);
                for (Satellite s : c.satellites()) {
                    List<RiftExtras.Extra> xs = RiftExtras.plan(l, s, S, LAND, CLEAR);
                    assertEquals(xs, RiftExtras.plan(l, s, S, LAND, CLEAR), "the plan is not deterministic");
                    assertTrue(xs.size() >= 1 && xs.size() <= RiftExtras.MAX, "count " + xs.size());
                    byCount[xs.size()]++;
                    double satFromEyrie = Math.hypot(s.x() - c.centerX(), s.z() - c.centerZ()) * e;
                    Set<Long> spots = new HashSet<>();
                    for (RiftExtras.Extra x : xs) {
                        assertEquals(x.n() == 1, x.kind() == RiftExtras.Kind.DUNGEON, x.ref() + " is a " + x.kind());
                        if (x.n() == 1) {
                            double out = Math.hypot(x.farX() - s.x() * (double) e, x.farZ() - s.z() * (double) e);
                            assertEquals(S.distance(), out, S.wobble() / 2.0 + 2, "blocks to its dungeon");
                        }
                        // Past the satellite from the Eyrie (more than one node).
                        assertTrue(Math.hypot(x.farX() - c.centerX() * (double) e, x.farZ() - c.centerZ() * (double) e) > satFromEyrie - 200,
                                "gate " + x.ref() + " leads back toward the Eyrie");
                        // Waystones stand on the ring round the room, each on its own spot.
                        assertEquals(S.ring(), Math.hypot(x.nearX() - s.x() * (double) e, x.nearZ() - s.z() * (double) e), 1.5);
                        assertTrue(spots.add(((long) x.nearX() << 32) ^ x.nearZ()), "two waystones share a spot");
                        assertEquals(x, RiftExtras.fromRef(l, x.ref(), S, LAND, CLEAR));
                        assertNotEquals(x.pair(l.seed()), RiftLattice.pairId(l.seed(), s));
                    }
                }
            }
        assertTrue(byCount[1] > 0 && byCount[2] > 0, java.util.Arrays.toString(byCount));
    }

    @Test
    void withDungeonsOffTheFirstLeadsToAShrineOrACrypt() {
        RiftExtras.Settings old = new RiftExtras.Settings(1, 320, 40, S.spread(), S.targetChance(), S.ring(), S.clearance(), S.tries());
        Set<RiftExtras.Kind> kinds = new HashSet<>();
        for (long seed = 0; seed < 6; seed++) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            for (Satellite s : l.cluster(1, 0).satellites()) kinds.add(RiftExtras.plan(l, s, old, LAND, CLEAR).get(0).kind());
        }
        assertEquals(Set.of(RiftExtras.Kind.SHRINE, RiftExtras.Kind.CRYPT), kinds);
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
        for (RiftExtras.Extra x : RiftExtras.plan(l, s, S, LAND, (x, z) -> false)) assertTrue(x.kind().setOnUse(), x.kind().name());
        RiftExtras.Settings off = new RiftExtras.Settings(0, 320, 80, 0.8, 0, 15, 96, 10, 96, 0, 40);
        assertTrue(RiftExtras.plan(l, s, off, LAND, CLEAR).isEmpty());
        RiftExtras.Settings all = new RiftExtras.Settings(1, 320, 80, 0.8, 1, 15, 96, 10);
        assertEquals(2, RiftExtras.plan(l, s, all, LAND, CLEAR).size());
    }

    @Test
    void aboutAThirdOfSatellitesHaveAWayToAKeeper() {
        int sats = 0, routes = 0;
        for (long seed : new long[] {1L, 20261214L, -9L}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            for (int i = -3; i <= 3; i++)
                for (int j = -3; j <= 3; j++)
                    for (Satellite s : l.cluster(i, j).satellites()) {
                        sats++;
                        if (RiftExtras.plan(l, s, S, LAND, CLEAR).stream().anyMatch(x -> x.kind() == RiftExtras.Kind.TARGET)) routes++;
                    }
        }
        assertEquals(S.targetChance(), routes / (double) sats, 0.06, routes + " of " + sats + " satellites");
    }

    @Test
    void wellGatesAreTheSecondOnSatellitesWithNoKeeperGate() {
        // w5 (the way out of the domain): a satellite with no Keeper's gate has a Well gate about
        // wellChance of the time; its planned far point lies wellBeyond past the domain's edge, along the satellite's bearing.
        int open = 0, wells = 0;
        for (long seed : new long[] {1L, 20261214L, 42L, -9L}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            int e = l.settings().endScale();
            for (int i = -4; i <= 4; i++)
                for (int j = -4; j <= 4; j++) {
                    Cluster c = l.cluster(i, j);
                    for (Satellite s : c.satellites()) {
                        List<RiftExtras.Extra> xs = RiftExtras.plan(l, s, S, LAND, CLEAR);
                        assertEquals(xs, RiftExtras.plan(l, s, S, LAND, CLEAR), "the plan is not deterministic");
                        boolean keeper = xs.stream().anyMatch(x -> x.kind() == RiftExtras.Kind.TARGET);
                        long n = xs.stream().filter(x -> x.kind() == RiftExtras.Kind.WELL).count();
                        assertTrue(n <= 1, "two Well gates on one satellite");
                        if (keeper) {
                            assertEquals(0, n, "a Well gate on a satellite with a Keeper gate");
                            continue;
                        }
                        open++;
                        if (n == 0) continue;
                        wells++;
                        RiftExtras.Extra w = xs.get(xs.size() - 1);
                        assertEquals(RiftExtras.Kind.WELL, w.kind(), "the Well gate is not the last");
                        double out = Math.hypot(w.farX() - c.centerX() * (double) e, w.farZ() - c.centerZ() * (double) e);
                        assertEquals((c.domainRadius() + S.wellBeyond()) * (double) e, out, 2.0, "the Well gate's far point is not past the domain's edge");
                    }
                }
        }
        assertTrue(open > 400, "too few satellites: " + open);
        assertEquals(S.wellChance(), wells / (double) open, 0.1, wells + " Well gates on " + open + " satellites with no Keeper gate");
        // Turned off, there are none.
        RiftExtras.Settings off = new RiftExtras.Settings(S.chance(), S.distance(), S.wobble(), S.spread(), S.targetChance(), S.ring(), S.clearance(), S.tries(),
                S.targetBeyond(), 0.0, S.wellBeyond());
        ClusterLattice l = new ClusterLattice(1L, LatticeSettings.DEFAULT);
        for (Satellite s : l.cluster(0, 0).satellites())
            for (RiftExtras.Extra x : RiftExtras.plan(l, s, off, LAND, CLEAR)) assertNotEquals(RiftExtras.Kind.WELL, x.kind());
    }
}
