package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The Void Kelp Forest's Bells (Dec 21): under big Kelp islands, a ring of long tendrils round a mostly open hollow. */
class KelpBellsTest {
    @Test
    void bellsHangUnderBigKelpIslandsAsAHollowRing() {
        ClusterLattice l = new ClusterLattice(20261214L, LatticeSettings.DEFAULT);
        Cluster c = l.nearestCluster(0, 0);
        int e = l.settings().endScale(), cx = c.centerX() * e, cz = c.centerZ() * e, cell = 256;
        Set<Long> seen = new HashSet<>();
        int deepSquares = 0, bells = 0, ring = 0, ringHung = 0, inner = 0, innerHung = 0;
        for (int a = 0; a < 16 && deepSquares < 30; a++) {
            double ang = a * Math.PI / 8;
            for (int d = 4000; d <= 24000 && deepSquares < 30; d += 512) {
                int x = cx + (int) (Math.cos(ang) * d), z = cz + (int) (Math.sin(ang) * d);
                int ci = Math.floorDiv(x, cell), cj = Math.floorDiv(z, cell);
                if (!seen.add(((long) ci << 32) ^ (cj & 0xFFFFFFFFL))) continue;
                if (EndBiomes.zone(l, ci * cell + cell / 2, cj * cell + cell / 2) != EndZones.Zone.DEEP) continue;
                deepSquares++;
                Optional<KelpBells.Bell> b = KelpBells.bell(l, ci, cj);
                if (b.isEmpty()) continue;
                bells++;
                KelpBells.Bell bl = b.get();
                assertTrue(bl.radius() >= 16, "a Bell on an island of radius " + bl.radius());
                assertTrue(ClusterIslandsDensity.height(l, (int) bl.x(), (int) bl.z()) > 0, "a Bell's middle is not land: " + bl);
                int r = (int) Math.ceil(bl.radius());
                for (int px = -r; px <= r; px++)
                    for (int pz = -r; pz <= r; pz++) {
                        int x2 = (int) Math.floor(bl.x()) + px, z2 = (int) Math.floor(bl.z()) + pz;
                        int len = KelpBells.length(l.seed(), bl, x2, z2);
                        if (len < 0) continue;
                        double rel = bl.rel(x2 + 0.5, z2 + 0.5);
                        if (rel >= 0.72) {
                            ring++;
                            if (len > 0) {
                                ringHung++;
                                assertTrue(len >= 22 && len <= 30, "a ring tendril " + len + " long");
                            }
                        } else {
                            inner++;
                            if (len > 0) {
                                innerHung++;
                                assertTrue(len >= 3 && len <= 7, "a hollow tendril " + len + " long");
                            }
                        }
                    }
            }
        }
        System.out.println("BELLS " + bells + " in " + deepSquares + " deep squares; ring " + ringHung + "/" + ring + ", hollow " + innerHung + "/" + inner);
        assertTrue(deepSquares >= 10, "found only " + deepSquares + " Kelp squares");
        assertTrue(bells >= deepSquares / 4, "only " + bells + " Bells in " + deepSquares + " Kelp squares");
        double rs = ringHung / (double) ring, is = innerHung / (double) inner;
        assertTrue(rs > 0.26 && rs < 0.38, "ring share " + rs);
        assertTrue(is > 0.06 && is < 0.14, "hollow share " + is);
    }

    @Test
    void deepTendrilsRunTowardTheDeepLayer() {
        long seed = 20261214L;
        int n = 0, deep = 0;
        for (int x = 0; x < 200; x++)
            for (int z = 0; z < 200; z++) {
                n++;
                int len = KelpBells.deepLength(seed, x, z);
                if (len == 0) continue;
                deep++;
                assertTrue(len >= 28 && len <= 40, "a deep tendril " + len + " long");
            }
        double share = deep / (double) n;
        assertTrue(share > 0.27 && share < 0.33, "deep share " + share);
    }
}
