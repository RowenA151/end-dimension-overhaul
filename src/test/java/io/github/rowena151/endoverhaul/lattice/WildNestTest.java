package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Satellite counts weighted toward 5..7, and wild dragon nests placed clear of every other domain. */
class WildNestTest {
    private static final LatticeSettings S = LatticeSettings.DEFAULT;

    @Test
    void satelliteCountsAreThreeToSevenAndMostlyThreeToFive() {
        // Change plan, Dec 20 (Rowen): fewer satellites per Eyrie, 3 to 7, almost all 3 to 5.
        int[] hist = new int[17];
        for (long seed = 0; seed < 20; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            for (int i = -10; i <= 10; i++)
                for (int j = -10; j <= 10; j++) hist[l.cluster(i, j).satellites().size()]++;
        }
        int total = 0, low = 0;
        for (int n = 0; n < hist.length; n++) {
            if (n < 3 || n > 7) assertEquals(0, hist[n], "count " + n);
            total += hist[n];
            if (n >= 3 && n <= 5) low += hist[n];
        }
        assertTrue(hist[3] > 0 && hist[7] > 0, "both ends occur");
        assertTrue(low > total * 0.9, "3..5 make almost all clusters: " + low + "/" + total);
        assertTrue(hist[4] > hist[6] && hist[6] > hist[7]);
    }

    @Test
    void weightsFollowTheSettings() {
        assertEquals(1.0, S.satelliteWeight(3));
        assertEquals(1.0, S.satelliteWeight(5));
        assertEquals(0.15, S.satelliteWeight(6), 1e-9);
        assertEquals(0.0225, S.satelliteWeight(7), 1e-9);
        assertEquals(0.0, S.satelliteWeight(8));
    }

    @Test
    void aboutHalfTheClustersHaveWildNestsAndNoneHasMoreThanTwo() {
        int with = 0, total = 0;
        for (long seed = 0; seed < 10; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            for (int i = -8; i <= 8; i++)
                for (int j = -8; j <= 8; j++) {
                    List<Domain> w = l.cluster(i, j).wild();
                    assertTrue(w.size() <= S.wildMax());
                    if (!w.isEmpty()) with++;
                    total++;
                }
        }
        double share = with / (double) total;
        assertTrue(share > 0.35 && share < 0.55, "share with nests " + share);
    }

    @Test
    void wildDomainsAreClearOfEveryOtherDomainAndOwnedByTheirCluster() {
        for (long seed = 0; seed < 10; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            for (int i = -6; i <= 6; i++)
                for (int j = -6; j <= 6; j++) {
                    Cluster c = l.cluster(i, j);
                    for (Domain w : c.wild()) {
                        assertTrue(w.isWild());
                        assertEquals(c.domain(w.wild()), w);
                        assertEquals(c.cell(), l.nearestCluster(w.centerX(), w.centerZ()).cell(), "nest lies in its own cluster's island field");
                        assertEquals(w, l.domainAt(w.centerX(), w.centerZ()).orElseThrow());
                        for (Domain o : l.domainsAround(w.centerX(), w.centerZ())) {
                            if (o.equals(w)) continue;
                            assertTrue(o.distance(w.centerX(), w.centerZ()) - o.radius() >= w.radius(), "wild " + w + " too close to " + o);
                            assertNotEquals(o.key(), w.key());
                        }
                    }
                }
        }
    }

    @Test
    void mainDomainKeyIsTheCellKey() {
        Cluster c = new ClusterLattice(3, S).cluster(1, -2);
        assertEquals(c.cell().key(), c.main().key());
        assertNotEquals(Domain.key(c.cell(), 1), Domain.key(c.cell(), 2));
    }

    @Test
    void olderSettingsHaveNoWildNests() {
        ClusterLattice l = new ClusterLattice(5, new LatticeSettings(4000, 0.2, 600, 1200, 4, 9, 250, 750, 250, 8));
        for (int i = -5; i <= 5; i++)
            for (int j = -5; j <= 5; j++) assertTrue(l.cluster(i, j).wild().isEmpty());
    }
}
