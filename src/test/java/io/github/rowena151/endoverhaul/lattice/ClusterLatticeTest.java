package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.Test;

class ClusterLatticeTest {
    private static final LatticeSettings S = LatticeSettings.DEFAULT;

    @Test
    void deterministicPerSeed() {
        ClusterLattice a = new ClusterLattice(42, S), b = new ClusterLattice(42, S), c = new ClusterLattice(43, S);
        for (int i = -5; i <= 5; i++)
            for (int j = -5; j <= 5; j++) assertEquals(a.cluster(i, j), b.cluster(i, j));
        assertNotEquals(a.cluster(3, 3), c.cluster(3, 3));
    }

    @Test
    void spawnClusterIsNearOrigin() {
        for (long seed = 0; seed < 500; seed++) {
            Cluster c = new ClusterLattice(seed, S).cluster(0, 0);
            double d = c.distance(0, 0);
            assertTrue(d >= S.spawnMinDistance() - 1 && d <= S.spawnMaxDistance() + 1, "seed " + seed + " spawn cluster at " + d);
            assertEquals(new CellPos(0, 0), new ClusterLattice(seed, S).cellAt(c.centerX(), c.centerZ()));
        }
    }

    @Test
    void centersStayInTheirCells() {
        ClusterLattice l = new ClusterLattice(7, S);
        for (int i = -20; i <= 20; i++)
            for (int j = -20; j <= 20; j++) {
                Cluster c = l.cluster(i, j);
                assertEquals(new CellPos(i, j), l.cellAt(c.centerX(), c.centerZ()));
            }
    }

    @Test
    void satellitesWithinBounds() {
        ClusterLattice l = new ClusterLattice(99, S);
        for (int i = -15; i <= 15; i++)
            for (int j = -15; j <= 15; j++) {
                Cluster c = l.cluster(i, j);
                int n = c.satellites().size();
                assertTrue(n >= S.minSatellites() && n <= S.maxSatellites());
                for (Satellite s : c.satellites()) {
                    double d = Math.hypot(s.x() - c.centerX(), s.z() - c.centerZ());
                    assertTrue(d >= S.satelliteMinDistance() - 1 && d <= S.satelliteMaxDistance() + 1, "satellite at " + d);
                    assertTrue(c.inDomain(s.x(), s.z()));
                }
                assertTrue(c.domainRadius() <= S.satelliteMaxDistance() + S.domainMargin() + 1);
            }
    }

    @Test
    void domainsNeverOverlap() {
        for (long seed = 0; seed < 50; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            for (int i = -4; i <= 4; i++)
                for (int j = -4; j <= 4; j++) {
                    Cluster a = l.cluster(i, j);
                    for (int di = 0; di <= 1; di++)
                        for (int dj = -1; dj <= 1; dj++) {
                            if (di == 0 && dj <= 0) continue;
                            Cluster b = l.cluster(i + di, j + dj);
                            assertTrue(a.distance(b.centerX(), b.centerZ()) > a.domainRadius() + b.domainRadius(),
                                    "seed " + seed + " overlap " + a.cell() + " " + b.cell());
                        }
                }
        }
    }

    @Test
    void nearestMatchesBruteForce() {
        ClusterLattice l = new ClusterLattice(1234, S);
        Random r = new Random(5);
        for (int n = 0; n < 2000; n++) {
            double x = (r.nextDouble() - 0.5) * 80_000, z = (r.nextDouble() - 0.5) * 80_000;
            Cluster fast = l.nearestCluster(x, z);
            Cluster slow = l.clustersAround(x, z, 3).get(0);
            assertEquals(slow.cell(), fast.cell());
            Satellite s = l.nearestSatellite(x, z);
            long best = Long.MAX_VALUE;
            for (Cluster c : l.clustersAround(x, z, 3))
                for (Satellite t : c.satellites()) best = Math.min(best, t.distanceSq(x, z));
            assertEquals(best, s.distanceSq(x, z));
        }
    }

    @Test
    void domainLookup() {
        ClusterLattice l = new ClusterLattice(8, S);
        Cluster c = l.cluster(2, -3);
        assertEquals(c.cell(), l.domainAt(c.centerX() + 10, c.centerZ()).orElseThrow().cell());
        // Halfway between two neighbouring clusters is always Wastes.
        Cluster d = l.cluster(3, -3);
        assertTrue(l.domainAt((c.centerX() + d.centerX()) / 2.0, (c.centerZ() + d.centerZ()) / 2.0).isEmpty());
    }

    @Test
    void settingsRejectOverlappingDomains() {
        assertThrows(IllegalArgumentException.class, () -> new LatticeSettings(2000, 0.2, 100, 200, 4, 9, 250, 750, 250, 8));
        assertEquals(4000, new LatticeSettings(4000, 0.2, 600, 1200, 4, 9, 250, 500, 250, 8).clusterSpacing());
        assertEquals(6000 >> 4, S.spacingChunks());
    }
}
