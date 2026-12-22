package io.github.rowena151.endoverhaul.skylayer;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The sky layer's places and shapes (docs/22): pure, so the whole layout is checked without a world. */
class SkyLayoutTest {
    private static final SkyLayout.Params P = SkyLayout.Params.DEFAULT;
    private static final int TOP = 447;

    private static ClusterLattice lattice(long seed) {
        return new ClusterLattice(seed, LatticeSettings.DEFAULT);
    }

    @Test
    void biomesGoByHeight() {
        ClusterLattice l = lattice(20261214L);
        Cluster c = l.cluster(0, 0);
        int e = l.settings().endScale();
        int x = c.centerX() * e, z = c.centerZ() * e;
        assertNull(SkyLayout.biomeAt(l, P, x, P.biomeBottom() - 1, z), "under the sky layer the surface biome stands");
        assertEquals(SkyLayout.Biome.HIGH_ROOST, SkyLayout.biomeAt(l, P, x, P.biomeBottom(), z));
        assertEquals(SkyLayout.Biome.HIGH_ROOST, SkyLayout.biomeAt(l, P, x, TOP, z), "the Roost holds its column to the top");
        // well inside the domain, past the Roost: the Shoals below the cradle band, the Wyrm Cradle in it
        int r = SkyLayout.roostRadius(l, P, c);
        int ox = x + r + 200;
        assertTrue(SkyLayout.inDomain(l, ox, z));
        assertEquals(SkyLayout.Biome.STARWARD_SHOALS, SkyLayout.biomeAt(l, P, ox, P.cradleBottom() - 4, z));
        assertEquals(SkyLayout.Biome.WYRM_CRADLE, SkyLayout.biomeAt(l, P, ox, P.cradleBottom() + 4, z));
    }

    @Test
    void roostCragsStandInTheirFootprintClearOfThePerch() {
        for (long seed : new long[] {1, 2, 3, 20261214L, -77}) {
            ClusterLattice l = lattice(seed);
            for (int i = -1; i <= 1; i++)
                for (int j = -1; j <= 1; j++) {
                    Cluster c = l.cluster(i, j);
                    SkyLayout.Roost r = SkyLayout.roost(l, P, c);
                    assertTrue(r.crags().size() >= Math.min(P.cragsMin(), 3) && r.crags().size() <= P.cragsMax(), "crag count " + r.crags().size());
                    assertTrue(r.crags().get(0).main());
                    for (SkyLayout.Crag g : r.crags()) {
                        double d = Math.hypot(g.x() - r.x(), g.z() - r.z());
                        assertTrue(d + g.radius() <= r.radius(), "crag inside the footprint");
                        assertTrue(d - g.radius() >= P.roostClear() - 1, "no crag over the Eyrie's inner " + P.roostClear());
                        assertTrue(g.top() >= P.cragTopMin() && g.top() <= P.cragTopMax());
                        for (SkyLayout.Crag o : r.crags())
                            if (o != g) assertTrue(Math.hypot(g.x() - o.x(), g.z() - o.z()) >= g.radius() + o.radius(), "crags apart");
                    }
                    for (int g = 1; g < r.crags().size(); g++) {
                        SkyLayout.Crag c1 = r.crags().get(g);
                        double near = r.crags().subList(0, g).stream().mapToDouble(o -> Math.hypot(o.x() - c1.x(), o.z() - c1.z()) - o.radius() - c1.radius()).min().orElse(0);
                        assertTrue(near <= P.cragGapMax() + 2, "a crag stands alone, " + near + " blocks from the group");
                    }
                    for (SkyLayout.Link k : r.links()) assertTrue(r.crags().contains(k.a()) && r.crags().contains(k.b()), "a causeway joins two crags");
                    assertTrue(r.thermals().size() >= Math.min(P.thermalsMin(), r.crags().size() - 1) && r.thermals().size() <= P.thermalsMax());
                    assertEquals(r, SkyLayout.roost(lattice(seed), P, lattice(seed).cluster(i, j)), "same seed, same Roost");
                }
        }
    }

    /** Every block the shapes put in the chunks round (x, z), radius {@code n} chunks. */
    private static Map<SkyShapes.Mat, Integer> fill(ClusterLattice l, int x, int z, int n, int[] yRange) {
        Map<SkyShapes.Mat, Integer> count = new EnumMap<>(SkyShapes.Mat.class);
        for (int cx = (x >> 4) - n; cx <= (x >> 4) + n; cx++)
            for (int cz = (z >> 4) - n; cz <= (z >> 4) + n; cz++) {
                int x0 = cx << 4, z0 = cz << 4;
                for (SkyShapes.Shape s : SkyLayout.shapesNear(l, P, x0, z0))
                    s.fill(x0, z0, (bx, by, bz, m) -> {
                        assertTrue(bx >= x0 && bx < x0 + 16 && bz >= z0 && bz < z0 + 16, "a shape writes only inside its chunk");
                        yRange[0] = Math.min(yRange[0], by);
                        yRange[1] = Math.max(yRange[1], by);
                        count.merge(m, 1, Integer::sum);
                    });
            }
        return count;
    }

    @Test
    void theRoostFillsWithPerchBonesAndStormglass() {
        ClusterLattice l = lattice(20261214L);
        Cluster c = l.cluster(0, 0);
        SkyLayout.Roost r = SkyLayout.roost(l, P, c);
        int[] y = {Integer.MAX_VALUE, Integer.MIN_VALUE};
        var count = fill(l, r.x(), r.z(), r.radius() / 16 + 2, y);
        assertTrue(count.getOrDefault(SkyShapes.Mat.END_STONE, 0) > 5000, "crags " + count);
        assertTrue(count.getOrDefault(SkyShapes.Mat.OBSIDIAN, 0) > 100, "obsidian bands and the perch");
        assertTrue(count.getOrDefault(SkyShapes.Mat.END_STONE_BRICKS, 0) > 40, "the nest");
        assertTrue(count.getOrDefault(SkyShapes.Mat.BONE, 0) > 40, "the Old Bones");
        assertEquals(P.nestScalePiles(), count.getOrDefault(SkyShapes.Mat.SCALE_PILE, 0) + count.getOrDefault(SkyShapes.Mat.SCALE_HEAP, 0), "scales in the nest");
        assertTrue(count.getOrDefault(SkyShapes.Mat.STORMGLASS, 0) > 4, "Stormglass on the rims " + count);
        assertTrue(y[0] >= P.biomeBottom() && y[1] <= TOP, "all in the sky layer: " + y[0] + ".." + y[1]);
    }

    @Test
    void halosLieOutInTheWastesWithAFixedStar() {
        ClusterLattice l = lattice(20261214L);
        int found = 0;
        for (int i = -12; i <= 12; i++)
            for (int j = -12; j <= 12; j++) {
                SkyLayout.Halo h = SkyLayout.halo(l, P, i, j);
                if (h == null) continue;
                found++;
                int e = l.settings().endScale();
                for (Domain d : l.domainsAround(h.x() / (double) e, h.z() / (double) e))
                    assertTrue(d.distance(h.x() / (double) e, h.z() / (double) e) >= d.radius() * P.haloClear(), "a Halo out past every domain");
                if (found <= 3) {
                    int[] y = {Integer.MAX_VALUE, Integer.MIN_VALUE};
                    var count = fill(l, h.x(), h.z(), 4, y);
                    assertEquals(1, count.getOrDefault(SkyShapes.Mat.FIXED_STAR, 0), "one Fixed Star");
                    assertTrue(count.getOrDefault(SkyShapes.Mat.END_ROD, 0) > 10, "its crown");
                    assertTrue(y[0] >= P.biomeBottom() && y[1] <= TOP);
                    assertEquals(SkyLayout.Biome.HALO, SkyLayout.biomeAt(l, P, h.x(), h.y(), h.z()));
                    int[] land = SkyLayout.haloLanding(h);
                    assertNotNull(SkyLayout.haloAt(l, P, land[0], land[2], 0), "the lock lands in the Halo");
                }
            }
        assertTrue(found > 20, "Halos over the wild Wastes: " + found);
    }

    @Test
    void openSkyHasShoalsAndCradleRocks() {
        ClusterLattice l = lattice(20261214L);
        Cluster c = l.cluster(0, 0);
        int e = l.settings().endScale();
        int x = c.centerX() * e + SkyLayout.roostRadius(l, P, c) + 600, z = c.centerZ() * e;
        int[] y = {Integer.MAX_VALUE, Integer.MIN_VALUE};
        var count = fill(l, x, z, 20, y);
        assertTrue(count.getOrDefault(SkyShapes.Mat.WYRM_EGG, 0) > 0, "brood rocks over the domain " + count);
        assertTrue(y[0] >= P.biomeBottom() && y[1] <= TOP);
    }

    @Test
    void thermalsRiseThroughOpenSky() {
        for (long seed : new long[] {20261214L, 4, 7}) {
            ClusterLattice l = lattice(seed);
            for (int i = -2; i <= 2; i++) {
                SkyLayout.Roost r = SkyLayout.roost(l, P, l.cluster(i, 1));
                for (int[] t : r.thermals())
                    for (int cx = (t[0] - 1) >> 4; cx <= (t[0] + 1) >> 4; cx++)
                        for (int cz = (t[1] - 1) >> 4; cz <= (t[1] + 1) >> 4; cz++)
                            for (SkyShapes.Shape s : SkyLayout.shapesNear(l, P, cx * 16, cz * 16))
                                s.fill(cx * 16, cz * 16, (x, y, z, m) -> assertFalse(Math.abs(x - t[0]) <= 1 && Math.abs(z - t[1]) <= 1,
                                        () -> m + " at " + x + "," + y + "," + z + " blocks a thermal"));
            }
        }
    }

    @Test
    void shoalsLieInChainsAHopApart() {
        ClusterLattice l = lattice(20261214L);
        int chains = 0, islets = 0, crystals = 0;
        for (int i = -40; i <= 40; i++)
            for (int j = -40; j <= 40; j++) {
                List<SkyLayout.Rock> c = SkyLayout.shoals(l, P, i, j);
                if (c.isEmpty()) continue;
                chains++;
                islets += c.size();
                for (SkyLayout.Rock r : c) {
                    crystals += r.extra();
                    assertTrue(r.top() >= P.shoalTopMin() && r.top() <= P.shoalTopMax(), "islet top " + r.top());
                    if (r.extra() > 0) assertFalse(SkyLayout.inDomain(l, r.x(), r.z()), "a Drift Crystal lies still over a domain");
                }
            }
        assertTrue(chains > 1500, "chains " + chains);
        assertTrue(islets > chains * 4, islets + " islets in " + chains + " chains");
        assertTrue(crystals > 500, "crystals " + crystals);
    }

    /** What a sky dragon circles (docs/22): the nest and crags over an Eyrie, a Halo, brood rocks, the larger islets; none out of range. */
    @Test
    void dragonsFindIslandsToCircle() {
        ClusterLattice l = lattice(20261214L);
        Cluster c = l.cluster(0, 0);
        SkyLayout.Roost r = SkyLayout.roost(l, P, c);
        List<int[]> near = SkyLayout.landmarks(l, P, r.nest()[0], r.nest()[2], 128);
        assertTrue(near.stream().anyMatch(n -> n[3] == SkyLayout.NEST && n[0] == r.nest()[0] && n[1] == r.nest()[1] && n[2] == r.nest()[2]), "no nest among them");
        SkyLayout.Crag m = r.crags().get(0);
        assertTrue(near.stream().anyMatch(n -> n[0] == m.x() && n[1] == m.top() && n[3] == m.radius()), "no main crag among them");
        for (int[] n : near) {
            assertTrue(Math.hypot(n[0] - r.nest()[0], n[2] - r.nest()[2]) <= 128, "one out of range");
            assertTrue(n[1] >= P.biomeBottom() && n[1] <= TOP, "one out of the sky at y " + n[1]);
        }
        boolean halo = false;
        for (int i = -4; i <= 4 && !halo; i++)
            for (int j = -4; j <= 4 && !halo; j++) {
                SkyLayout.Halo h = SkyLayout.halo(l, P, i, j);
                if (h == null) continue;
                halo = true;
                assertTrue(SkyLayout.landmarks(l, P, h.x() + 30, h.z(), 64).stream().anyMatch(n -> n[0] == h.x() && n[2] == h.z() && n[1] == h.y()), "a Halo is not among them");
            }
        assertTrue(halo, "no Halo near the origin to look at");
        // Out in the Shoals most spots have an islet within a dragon's reach.
        int some = 0;
        for (int i = 0; i < 40; i++) if (!SkyLayout.landmarks(l, P, 40_000 + i * 311, -9_000 + i * 97, 128).isEmpty()) some++;
        assertTrue(some > 24, "islands within reach of " + some + " of 40 spots");
    }

    @Test
    void anEmptyChunkCostsNothing() {
        ClusterLattice l = lattice(5);
        List<Integer> sizes = new ArrayList<>();
        int empty = 0;
        for (int i = 0; i < 400; i++) {
            int n = SkyLayout.shapesNear(l, P, 100_000 + i * 16 * 7, -50_000 + i * 16 * 3).size();
            sizes.add(n);
            if (n == 0) empty++;
        }
        assertTrue(empty > 250, "most chunks have nothing in their sky: " + empty + " of 400");
    }
}
