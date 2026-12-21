package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Wyrm Clutch sites: seeded, in a domain's rim band, found the same from every side and by their own chunk. */
class ClutchSitesTest {
    private static final ClutchSites.Settings S = ClutchSites.Settings.DEFAULT;

    @Test
    void sitesLieInTheRimBandAndAreStable() {
        ClusterLattice l = new ClusterLattice(42, LatticeSettings.DEFAULT);
        int e = l.settings().endScale(), found = 0;
        for (int ci = -40; ci <= 40; ci++)
            for (int cj = -40; cj <= 40; cj++) {
                ClutchSites.Site s = ClutchSites.inCell(l, ci, cj, S);
                if (s == null) continue;
                found++;
                assertEquals(s, ClutchSites.inCell(l, ci, cj, S));
                Domain d = l.nearestEdgeDomain((s.x() + 0.5) / e, (s.z() + 0.5) / e);
                double f = d.distance((s.x() + 0.5) / e, (s.z() + 0.5) / e) / d.radius();
                assertTrue(f >= S.inner() && f <= S.outer(), "site at fraction " + f);
                assertEquals(ci, ClutchSites.cell(s.x(), S.spacing()));
                assertEquals(s, ClutchSites.inChunk(l, s.x() >> 4, s.z() >> 4, S));
                assertTrue(ClutchSites.near(l, s.x() + 20, s.z() - 15, 40, S).contains(s));
                assertFalse(ClutchSites.near(l, s.x() + 60, s.z(), 40, S).contains(s));
            }
        assertTrue(found > 0, "no clutch in 81x81 cells");
    }

    @Test
    void offMeansNone() {
        ClusterLattice l = new ClusterLattice(7, LatticeSettings.DEFAULT);
        ClutchSites.Settings off = new ClutchSites.Settings(false, 448, 1, 0, 4);
        for (int i = -5; i <= 5; i++) assertNull(ClutchSites.inCell(l, i, i, off));
        assertTrue(ClutchSites.near(l, 0, 0, 5000, off).isEmpty());
    }
}
