package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.Test;

class EndZonesTest {
    private static final LatticeSettings S = LatticeSettings.DEFAULT;
    private static final EndZones.Rules R = EndZones.Rules.DEFAULT;
    private static final int E = S.endScale();

    private static EndZones.Zone zone(ClusterLattice l, double ox, double oz) {
        return EndZones.zone(l, ox * E, oz * E, R, EndZones.Sites.NONE);
    }

    @Test
    void wastesIsTheCommonestBiome() {
        for (long seed = 0; seed < 6; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            Random r = new Random(seed);
            int[] n = new int[EndZones.Zone.values().length];
            for (int i = 0; i < 4000; i++) n[zone(l, r.nextInt(60000) - 30000, r.nextInt(60000) - 30000).ordinal()]++;
            for (EndZones.Zone z : EndZones.Zone.values())
                if (z != EndZones.Zone.WASTES) assertTrue(n[EndZones.Zone.WASTES.ordinal()] > n[z.ordinal()], "seed " + seed + ": " + java.util.Arrays.toString(n));
            assertTrue(n[EndZones.Zone.GROVE.ordinal()] > 0 && n[EndZones.Zone.SHELF.ordinal()] > 0 && n[EndZones.Zone.DEEP.ordinal()] > 0,
                    "seed " + seed + ": " + java.util.Arrays.toString(n));
            assertEquals(0, n[EndZones.Zone.MARGIN.ordinal()], "no First sites, no Margin");
        }
    }

    @Test
    void groveIsPocketsNearNestsNeverAWholeDomain() {
        for (long seed = 0; seed < 10; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            Cluster c = l.cluster(0, 0);
            Random r = new Random(seed);
            int inner = 0, innerGrove = 0, outer = 0, outerGrove = 0;
            for (int i = 0; i < 3000; i++) {
                double a = r.nextDouble() * Math.PI * 2, f = 0.1 + r.nextDouble() * 1.4;
                double ox = c.centerX() + Math.cos(a) * f * c.domainRadius(), oz = c.centerZ() + Math.sin(a) * f * c.domainRadius();
                boolean grove = zone(l, ox, oz) == EndZones.Zone.GROVE;
                double p = EndZones.potential(l, ox, oz, R.shape());
                if (p <= 0) assertFalse(grove, "seed " + seed + ": Grove where no dragon's life reaches");
                if (f < 0.6 && l.domainsAround(ox, oz).stream().noneMatch(d -> d.isWild() && d.contains(ox, oz))) {
                    inner++;
                    if (grove) innerGrove++;
                } else if (f > 0.9 && f < 1.05 && p < 0.5) {
                    outer++;
                    if (grove) outerGrove++;
                }
            }
            double in = innerGrove / (double) inner, out = outerGrove / (double) Math.max(1, outer);
            assertTrue(in > 0.2 && in < 0.75, "seed " + seed + ": the Grove covers " + in + " of the domain's heart");
            assertTrue(in > out, "seed " + seed + ": no thicker near the nest (" + in + " vs " + out + ")");
        }
    }

    @Test
    void wildNestsGrowGrovePockets() {
        int nests = 0;
        for (long seed = 0; seed < 30 && nests < 5; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            for (Domain w : l.cluster(0, 0).domains()) {
                if (!w.isWild()) continue;
                nests++;
                int grove = 0;
                Random r = new Random(seed);
                for (int i = 0; i < 800; i++) {
                    double a = r.nextDouble() * Math.PI * 2, f = r.nextDouble() * 0.7;
                    if (zone(l, w.centerX() + Math.cos(a) * f * w.radius(), w.centerZ() + Math.sin(a) * f * w.radius()) == EndZones.Zone.GROVE) grove++;
                }
                assertTrue(grove > 40 && grove < 700, "seed " + seed + " " + w + ": " + grove + " of 800 Grove");
            }
        }
        assertTrue(nests > 0, "no wild nest in 30 seeds");
    }

    @Test
    void theEyrieStaysWastes() {
        for (long seed = 0; seed < 20; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            Cluster c = l.cluster(0, 0);
            for (int a = 0; a < 16; a++) {
                double ang = a * Math.PI / 8;
                double x = c.centerX() * E + Math.cos(ang) * (R.eyrieClear() - 2), z = c.centerZ() * E + Math.sin(ang) * (R.eyrieClear() - 2);
                assertEquals(EndZones.Zone.WASTES, EndZones.zone(l, x, z, R, EndZones.Sites.NONE), "seed " + seed);
            }
        }
    }

    @Test
    void theMarginRingsFirstSites() {
        ClusterLattice l = new ClusterLattice(4, S);
        double sx = 15000, sz = -15000;
        EndZones.Sites one = (x, z, reach) -> {
            double d = Math.hypot(x - sx, z - sz);
            return d <= reach ? d : Double.POSITIVE_INFINITY;
        };
        assertEquals(EndZones.Zone.MARGIN, EndZones.zone(l, sx, sz, R, one));
        assertEquals(EndZones.Zone.MARGIN, EndZones.zone(l, sx + R.marginRadius() * (1 - R.marginWobble()) - 1, sz, R, one));
        assertNotEquals(EndZones.Zone.MARGIN, EndZones.zone(l, sx + R.marginRadius() * (1 + R.marginWobble()) + 1, sz, R, one));
    }

    @Test
    void theEyrieStaysWastesEvenWhereAMarginReaches() {
        ClusterLattice l = new ClusterLattice(4, S);
        Cluster c = l.cluster(0, 0);
        double sx = c.centerX() * E + 60, sz = c.centerZ() * E; // a First site just off the Eyrie
        EndZones.Sites one = (x, z, reach) -> {
            double d = Math.hypot(x - sx, z - sz);
            return d <= reach ? d : Double.POSITIVE_INFINITY;
        };
        assertEquals(EndZones.Zone.WASTES, EndZones.zone(l, c.centerX() * E, c.centerZ() * E, R, one));
        assertEquals(EndZones.Zone.WASTES, EndZones.zone(l, sx, sz, R, one));
        assertEquals(EndZones.Zone.MARGIN, EndZones.zone(l, sx + 75, sz, R, one)); // past the clearing, inside the Margin
    }

    @Test
    void groveStaysInsideTheDomains() {
        for (long seed = 0; seed < 6; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            Cluster c = l.cluster(0, 0);
            Random r = new Random(seed);
            int strip = 0;
            for (int i = 0; i < 6000; i++) {
                double a = r.nextDouble() * Math.PI * 2, f = 0.9 + r.nextDouble() * 0.2;
                double ox = c.centerX() + Math.cos(a) * f * c.domainRadius(), oz = c.centerZ() + Math.sin(a) * f * c.domainRadius();
                if (l.domainAt(ox, oz).isPresent()) continue;
                strip++;
                assertNotEquals(EndZones.Zone.GROVE, zone(l, ox, oz), "seed " + seed + ": Grove past the domain's edge at " + f);
                assertTrue(EndZones.groveDepth(l, ox * E, oz * E, R, EndZones.Sites.NONE) <= 0);
            }
            assertTrue(strip > 0);
        }
    }

    @Test
    void deepWastesAreKelpWithShelfPatchesAndTheShelfLeadsUpToThem() {
        ClusterLattice l = new ClusterLattice(3, S);
        Random r = new Random(3);
        int near = 0, nearShelf = 0, deep = 0, kelp = 0, mid = 0, midShelf = 0;
        for (int i = 0; i < 20000; i++) {
            double ox = r.nextInt(40000) - 20000, oz = r.nextInt(40000) - 20000;
            double past = EndZones.pastAnyEdge(l, ox, oz);
            EndZones.Zone z = zone(l, ox, oz);
            if (z == EndZones.Zone.GROVE) continue;
            if (past < R.shelfStart() - R.deepWobble()) {
                near++;
                if (z == EndZones.Zone.SHELF || z == EndZones.Zone.DEEP) nearShelf++;
            } else if (past > R.deep() + R.deepWobble()) {
                deep++;
                if (z == EndZones.Zone.DEEP) kelp++;
                else assertEquals(EndZones.Zone.SHELF, z);
            } else if (past > R.shelfStart() + 20 && past < R.deep() - R.deepWobble()) {
                mid++;
                if (z == EndZones.Zone.SHELF) midShelf++;
            }
        }
        assertEquals(0, nearShelf, "Shelf or Kelp near a domain");
        assertTrue(kelp > deep / 2 && kelp < deep, kelp + " of " + deep + " deep columns are Kelp Forest");
        assertTrue(midShelf > 0 && midShelf < mid, midShelf + " of " + mid + " outer columns are Shelf");
    }

    @Test
    void sameSeedSameBiomes() {
        ClusterLattice a = new ClusterLattice(77, S), b = new ClusterLattice(77, S);
        Random r = new Random(1);
        for (int i = 0; i < 500; i++) {
            double x = r.nextInt(80000) - 40000, z = r.nextInt(80000) - 40000;
            assertEquals(zone(a, x, z), zone(b, x, z));
        }
    }

    @Test
    void groveDepthIsPositiveExactlyInTheGrove() {
        ClusterLattice l = new ClusterLattice(5, S);
        Random r = new Random(5);
        Cluster c = l.cluster(0, 0);
        for (int i = 0; i < 3000; i++) {
            double x = (c.centerX() + r.nextInt(2000) - 1000) * E, z = (c.centerZ() + r.nextInt(2000) - 1000) * E;
            boolean grove = EndZones.zone(l, x, z, R, EndZones.Sites.NONE) == EndZones.Zone.GROVE;
            double d = EndZones.groveDepth(l, x, z, R, EndZones.Sites.NONE);
            assertEquals(grove, d > 0, "at " + x + "," + z);
            assertTrue(d <= R.groveScale() * 0.5 + 1e-6);
        }
    }
}
