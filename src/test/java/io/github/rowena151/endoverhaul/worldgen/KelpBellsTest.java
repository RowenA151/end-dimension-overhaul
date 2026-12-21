package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.config.KelpBellConfig;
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
    /**
     * Since biomes anywhere (Dec 21) the Kelp Forest is noise patches over all the land, so whether a square's biggest
     * island lies in one is chance: the test walks squares out from the spawn Eyrie (two seeds) until it has found enough
     * Bells, and checks each stands on a big island in the Kelp Forest and hangs a hollow ring.
     */
    @Test
    void bellsHangUnderBigKelpIslandsAsAHollowRing() {
        int want = 15;
        for (long seed : new long[] {20261214L, 2L}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            Cluster c = l.nearestCluster(0, 0);
            int e = l.settings().endScale(), cx = c.centerX() * e, cz = c.centerZ() * e, cell = KelpBellConfig.cell();
            Set<Long> seen = new HashSet<>();
            int squares = 0, bells = 0, ring = 0, ringHung = 0, inner = 0, innerHung = 0;
            for (int d = 4000; d <= 40000 && bells < want; d += cell)
                for (int a = 0; a < 32 && bells < want; a++) {
                    double ang = a * Math.PI / 16;
                    int x = cx + (int) (Math.cos(ang) * d), z = cz + (int) (Math.sin(ang) * d);
                    int ci = Math.floorDiv(x, cell), cj = Math.floorDiv(z, cell);
                    if (!seen.add(((long) ci << 32) ^ (cj & 0xFFFFFFFFL))) continue;
                    squares++;
                    Optional<KelpBells.Bell> b = KelpBells.bell(l, ci, cj);
                    if (b.isEmpty()) continue;
                    bells++;
                    KelpBells.Bell bl = b.get();
                    assertTrue(bl.radius() >= KelpBellConfig.minRadius(), "a Bell on an island of radius " + bl.radius());
                    assertTrue(ClusterIslandsDensity.height(l, (int) bl.x(), (int) bl.z()) > 0, "a Bell's middle is not land: " + bl);
                    assertTrue(EndBiomes.zone(l, bl.x(), bl.z()) == EndZones.Zone.DEEP, "a Bell outside the Kelp Forest: " + bl);
                    assertTrue(bl.x() >= ci * cell && bl.x() < (ci + 1) * cell && bl.z() >= cj * cell && bl.z() < (cj + 1) * cell, "a Bell outside its square: " + bl);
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
            System.out.println("BELLS seed " + seed + ": " + bells + " in " + squares + " squares; ring " + ringHung + "/" + ring + ", hollow " + innerHung + "/" + inner);
            assertTrue(bells >= want, "only " + bells + " Bells in " + squares + " squares (seed " + seed + ")");
            double rs = ringHung / (double) ring, is = innerHung / (double) inner;
            assertTrue(rs > 0.26 && rs < 0.38, "ring share " + rs + " (seed " + seed + ")");
            assertTrue(is > 0.06 && is < 0.14, "hollow share " + is + " (seed " + seed + ")");
        }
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
