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
        int offered = r.aerie().form() == SkyAerie.Form.HANGING_RIBCAGE ? 2 : 0; // laid at the dead elder's jaws
        assertEquals(P.nestScalePiles() + offered, count.getOrDefault(SkyShapes.Mat.SCALE_PILE, 0) + count.getOrDefault(SkyShapes.Mat.SCALE_HEAP, 0), "scales in the nest");
        assertTrue(count.getOrDefault(SkyShapes.Mat.STORMGLASS, 0) > 4, "Stormglass on the rims " + count);
        assertTrue(y[0] >= P.biomeBottom() && y[1] <= TOP, "all in the sky layer: " + y[0] + ".." + y[1]);
    }

    @Test
    void halosAlongAWayAreTheNearestToIt() {
        ClusterLattice l = lattice(20261214L);
        var near = SkyLayout.halosAlong(l, P, 20000, 20000, 32000, 15000, 8192, 6);
        assertEquals(6, near.size(), "enough Fixed Stars by any way");
        double last = 0;
        for (var h : near) {
            double d = SkyLayout.offWay(h.x(), h.z(), 20000, 20000, 32000, 15000);
            assertTrue(d >= last && d <= 8192, "nearest first, in range");
            last = d;
        }
        for (int i = 0; i <= 32; i++)
            for (int j = 0; j <= 32; j++) {
                SkyLayout.Halo h = SkyLayout.halo(l, P, i, j);
                if (h != null && !near.contains(h)) assertTrue(SkyLayout.offWay(h.x(), h.z(), 20000, 20000, 32000, 15000) >= last, "none nearer was missed");
            }
        assertTrue(SkyLayout.halosAlong(l, P, 20000, 20000, 32000, 15000, 8192, 0).isEmpty());
    }

    @Test
    void aHalosRingsSwellIntoIslets() {
        ClusterLattice l = lattice(20261214L);
        int halos = 0;
        for (int i = -12; i <= 12; i++)
            for (int j = -12; j <= 12; j++) {
                SkyLayout.Halo h = SkyLayout.halo(l, P, i, j);
                if (h == null) continue;
                halos++;
                for (int k = 0; k < 2; k++) {
                    double most = 0, last = SkyShapes.swell(h, P.dressing(), k, -Math.PI);
                    for (int q = 1; q <= 720; q++) {
                        double w = SkyShapes.swell(h, P.dressing(), k, -Math.PI + q * Math.PI / 360);
                        assertTrue(w >= 0 && w <= P.dressing().haloSwell(), "a ring swells by " + w);
                        assertTrue(Math.abs(w - last) < 1, "an islet ends in a wall at " + h + " ring " + k + " bearing " + q);
                        most = Math.max(most, w);
                        last = w;
                    }
                    if (k == 1) assertTrue(most > 2, "ring 1 of " + h + " has no islet: " + most);
                }
                assertEquals(0, SkyShapes.swell(h, P.dressing(), 0, SkyShapes.spoke(h)), "the landing stays as narrow as the ring");
            }
        assertTrue(halos > 5, halos + " Halos");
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
                    assertNotNull(SkyLayout.haloAt(l, P, land[0], land[2], 0), "a trip to the star lands in the Halo");
                }
            }
        assertTrue(found > 20, "Halos over the wild Wastes: " + found);
    }

    /** Whether a player gets from one end of a way to the other over its blocks: steps of one, leaps over three blocks, drops of four. */
    private static boolean crosses(java.util.Set<List<Integer>> world, SkyWays.Way w) {
        SkyWays.Spot from = w.path().get(0), to = w.path().get(w.path().size() - 1);
        java.util.ArrayDeque<List<Integer>> open = new java.util.ArrayDeque<>();
        java.util.Set<List<Integer>> seen = new java.util.HashSet<>();
        open.add(List.of((int) Math.round(from.x()), (int) Math.round(from.y()), (int) Math.round(from.z())));
        while (!open.isEmpty()) {
            List<Integer> at = open.poll();
            if (Math.hypot(at.get(0) - to.x(), at.get(2) - to.z()) < 2) return true;
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++) {
                    double far = Math.hypot(dx, dz);
                    if (far == 0 || far > 4.5) continue;
                    for (int dy = -4; dy <= (far < 4.2 ? 1 : 0); dy++) {
                        List<Integer> next = List.of(at.get(0) + dx, at.get(1) + dy, at.get(2) + dz);
                        if (!world.contains(next) || world.contains(up(next, 1)) || world.contains(up(next, 2)) || !seen.add(next)) continue;
                        open.add(next);
                    }
                }
        }
        return false;
    }

    private static List<Integer> up(List<Integer> at, int by) {
        return List.of(at.get(0), at.get(1) + by, at.get(2));
    }

    /** Bones along a way's middle stretch that hang on to no stone, however far they are followed. */
    private static int loose(Map<List<Integer>, SkyShapes.Mat> world, SkyWays.Way w) {
        java.util.Set<List<Integer>> done = new java.util.HashSet<>();
        int out = 0;
        for (SkyWays.Spot s : w.path().subList(w.path().size() / 5, w.path().size() * 4 / 5))
            for (int dx = -5; dx <= 5; dx++)
                for (int dz = -5; dz <= 5; dz++)
                    for (int dy = 0; dy <= 8; dy++) {
                        List<Integer> first = List.of((int) Math.round(s.x()) + dx, (int) Math.round(s.y()) + dy, (int) Math.round(s.z()) + dz);
                        if (!bone(world.get(first)) || !done.add(first)) continue;
                        boolean held = false;
                        java.util.ArrayDeque<List<Integer>> open = new java.util.ArrayDeque<>(List.of(first));
                        while (!open.isEmpty()) {
                            List<Integer> at = open.poll();
                            for (int c = 0; c < 27; c++) {
                                List<Integer> next = List.of(at.get(0) + c % 3 - 1, at.get(1) + c / 3 % 3 - 1, at.get(2) + c / 9 - 1);
                                SkyShapes.Mat m = world.get(next);
                                if (bone(m) && done.add(next)) open.add(next);
                                held |= m == SkyShapes.Mat.END_STONE || m == SkyShapes.Mat.BREATH_MOSS || m == SkyShapes.Mat.END_STONE_BRICKS;
                            }
                        }
                        if (!held) out++;
                    }
        return out;
    }

    private static boolean bone(SkyShapes.Mat m) {
        return m == SkyShapes.Mat.BONE || m == SkyShapes.Mat.BONE_X || m == SkyShapes.Mat.BONE_Z;
    }

    /** The Cradle's ways join most nests to a neighbour, can be walked but for leaps of a few blocks, and hold a hollow a Wyrm fits. */
    @Test
    void waysWindFromNestToNest() {
        int rocks = 0, joined = 0, ways = 0, nooks = 0, breaks = 0, crossed = 0, hanging = 0;
        for (long seed : new long[] {1, 4, 77, 20261214L}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            Cluster c = l.cluster(0, 0);
            int e = l.settings().endScale(), ci = Math.floorDiv(c.centerX() * e, P.cradleCell()), cj = Math.floorDiv(c.centerZ() * e, P.cradleCell());
            java.util.Set<SkyLayout.Rock> all = new java.util.HashSet<>(), met = new java.util.HashSet<>();
            for (int i = ci - 9; i <= ci + 9; i++)
                for (int j = cj - 9; j <= cj + 9; j++) {
                    SkyLayout.Rock r = SkyLayout.cradleRock(l, P, i, j);
                    if (r != null) all.add(r);
                    for (SkyWays.Way w : SkyWays.from(l, P, i, j)) {
                        ways++;
                        met.add(w.a());
                        met.add(w.b());
                        SkyWays.Spot last = null, edge = null;
                        for (SkyWays.Spot s : w.path()) {
                            assertTrue(s.y() >= P.cradleBottom() + 4, "a way sinks out of the Cradle at " + s);
                            if (last != null) assertTrue(Math.abs(Math.round(s.y()) - Math.round(last.y())) <= 1, "a step too high at " + s);
                            if (!s.gap() && last != null && last.gap()) {
                                breaks++;
                                assertTrue(edge != null && Math.hypot(s.x() - edge.x(), s.z() - edge.z()) <= 5, "a break too wide at " + s);
                            }
                            if (!s.gap()) edge = s;
                            last = s;
                        }
                        if (ways % 4 != 0) continue;
                        int[] a = w.cot();
                        var world = world(l, a[0], a[2], 7);
                        hanging += loose(world, w);
                        java.util.Set<List<Integer>> solid = new java.util.HashSet<>(world.keySet());
                        solid.removeIf(at -> world.get(at) == SkyShapes.Mat.BREATHBLOOM || VINES.contains(world.get(at)));
                        if (crosses(solid, w)) crossed++;
                        else System.out.println("not crossed: seed " + seed + " " + w.a() + " to " + w.b());
                        if (io.github.rowena151.endoverhaul.entity.WyrmNook.size((dx, dy, dz) -> world.containsKey(List.of(a[0] + dx, a[1] + dy, a[2] + dz))) == 1) nooks++;
                    }
                }
            rocks += all.size();
            all.retainAll(met);
            joined += all.size();
        }
        System.out.println("ways " + ways + ", " + joined + " of " + rocks + " nests joined, " + breaks + " breaks, nooks " + nooks + ", crossed " + crossed + ", loose ribs " + hanging);
        assertTrue(joined >= rocks * 0.6, joined + " of " + rocks + " nests have a way");
        assertTrue(breaks >= ways, breaks + " breaks in " + ways + " ways");
        assertEquals(ways / 4, crossed, "ways that can be walked from nest to nest");
        assertEquals(0, hanging, "ribs over nothing");
        assertTrue(nooks >= ways / 4 * 0.9, nooks + " hollows a Wyrm fits in " + ways / 4 + " ways");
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
        int chains = 0, islets = 0, crystals = 0, hops = 0, easy = 0;
        for (int i = -40; i <= 40; i++)
            for (int j = -40; j <= 40; j++) {
                List<SkyLayout.Rock> c = SkyLayout.shoals(l, P, i, j);
                if (c.isEmpty()) continue;
                chains++;
                islets += c.size();
                for (int k = 1; k < c.size(); k++) {
                    SkyLayout.Rock from = c.get(k - 1), to = c.get(k);
                    double[] hop = SkyShapes.hop(from, to);
                    hops++;
                    int rise = Math.abs(SkyShapes.isletTop(from, (int) hop[1], (int) hop[2]) - SkyShapes.isletTop(to, (int) hop[3], (int) hop[4]));
                    if (hop[0] >= P.shoalGapMin() - 1 && hop[0] <= P.shoalGapMax() + 1 && rise <= 5) easy++;
                }
                for (SkyLayout.Rock r : c) {
                    crystals += r.extra();
                    assertTrue(r.top() >= P.shoalTopMin() && r.top() <= P.shoalTopMax(), "islet top " + r.top());
                    if (r.extra() > 0) assertFalse(SkyLayout.inDomain(l, r.x(), r.z()), "a Drift Crystal lies still over a domain");
                }
            }
        System.out.println("shoal hops: " + easy + " of " + hops + " in reach");
        assertTrue(easy > hops * 0.95, easy + " of " + hops + " hops in reach");
        assertTrue(chains > 1500, "chains " + chains);
        assertTrue(islets > chains * 4, islets + " islets in " + chains + " chains");
        assertTrue(crystals > 500, "crystals " + crystals);
    }

    /** The Shoals show the way (docs/22): every islet noses toward the nearest Halo's star, its nose standing higher than its tail. */
    @Test
    void isletsNoseTowardTheNearestStar() {
        ClusterLattice l = lattice(20261214L);
        int seen = 0;
        for (int i = -30; i <= 30; i++)
            for (int j = -30; j <= 30; j++)
                for (SkyLayout.Rock r : SkyLayout.shoals(l, P, i, j)) {
                    SkyLayout.Halo star = null;
                    int ci = Math.floorDiv(r.x(), P.haloCell()), cj = Math.floorDiv(r.z(), P.haloCell());
                    for (int a = ci - 9; a <= ci + 9; a++)
                        for (int b = cj - 9; b <= cj + 9; b++) {
                            SkyLayout.Halo h = SkyLayout.halo(l, P, a, b);
                            if (h != null && (star == null || Math.hypot(h.x() - r.x(), h.z() - r.z()) < Math.hypot(star.x() - r.x(), star.z() - r.z()))) star = h;
                        }
                    double off = Math.hypot(star.x() - r.x(), star.z() - r.z());
                    if (off < 600) continue; // close by, a chain's stones see their star at different bearings
                    seen++;
                    double turn = Math.abs(Math.IEEEremainder(r.head() - Math.atan2(star.z() - r.z(), star.x() - r.x()), Math.PI * 2));
                    if (turn > 0.35) { // a chain half way between two stars may take the other one
                        SkyLayout.Halo near = star;
                        boolean other = false;
                        for (int a = ci - 9; a <= ci + 9 && !other; a++)
                            for (int b = cj - 9; b <= cj + 9 && !other; b++) {
                                SkyLayout.Halo h = SkyLayout.halo(l, P, a, b);
                                other = h != null && h != near && Math.hypot(h.x() - r.x(), h.z() - r.z()) < off + 2 * SkyLayout.CHAIN_REACH
                                        && Math.abs(Math.IEEEremainder(r.head() - Math.atan2(h.z() - r.z(), h.x() - r.x()), Math.PI * 2)) < 0.35;
                            }
                        assertTrue(other, "an islet noses " + turn + " off its star at " + r);
                    }
                    double c = Math.cos(r.head()), s = Math.sin(r.head());
                    int nose = SkyShapes.isletTop(r, r.x() + (int) Math.round(c * r.radius()), r.z() + (int) Math.round(s * r.radius()));
                    int tail = SkyShapes.isletTop(r, r.x() - (int) Math.round(c * r.radius()), r.z() - (int) Math.round(s * r.radius()));
                    assertTrue(nose > tail, "nose at " + nose + ", tail at " + tail + " of " + r);
                }
        assertTrue(seen > 3000, seen + " islets");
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

    /** The blocks of every shape within {@code r} chunks of (x, z), later shapes over earlier ones, as the feature lays them. */
    private static Map<List<Integer>, SkyShapes.Mat> world(ClusterLattice l, int x, int z, int r) {
        Map<List<Integer>, SkyShapes.Mat> out = new java.util.HashMap<>();
        for (int i = -r; i <= r; i++)
            for (int j = -r; j <= r; j++) {
                int x0 = ((x >> 4) + i) << 4, z0 = ((z >> 4) + j) << 4;
                for (SkyShapes.Shape s : SkyLayout.shapesNear(l, P, x0, z0)) s.fill(x0, z0, (bx, by, bz, m) -> out.put(List.of(bx, by, bz), m));
            }
        return out;
    }

    private static final java.util.Set<SkyShapes.Mat> VINES = java.util.EnumSet.of(SkyShapes.Mat.VINE, SkyShapes.Mat.VINE_RIPE, SkyShapes.Mat.VINE_TIP);

    /** Everything that hangs, stands or is poured on an island is held where it is, and a stalk keeps to its chunk. Returns how much of each there is. */
    private static Map<SkyShapes.Mat, Integer> held(ClusterLattice l, int cx, int cz, int r) {
        return held(world(l, cx, cz, r + 1), cx, cz, r); // a chunk more all round, so an island at the edge is seen whole
    }

    private static Map<SkyShapes.Mat, Integer> held(Map<List<Integer>, SkyShapes.Mat> w, int cx, int cz, int r) {
        Map<SkyShapes.Mat, Integer> count = new EnumMap<>(SkyShapes.Mat.class);
        w.forEach((at, m) -> {
            if (Math.abs((at.get(0) >> 4) - (cx >> 4)) > r || Math.abs((at.get(2) >> 4) - (cz >> 4)) > r) return;
            count.merge(m, 1, Integer::sum);
            int x = at.get(0), y = at.get(1), z = at.get(2);
            SkyShapes.Mat up = w.get(List.of(x, y + 1, z)), down = w.get(List.of(x, y - 1, z));
            assertTrue(y >= P.biomeBottom() && y <= TOP, m + " out of the sky at " + at);
            if (VINES.contains(m)) assertTrue(up != null && up != SkyShapes.Mat.VINE_TIP, "a vine hangs from nothing at " + at);
            if (m == SkyShapes.Mat.CRYSTAL_CLUSTER_DOWN) assertSame(SkyShapes.Mat.SHELF_CRYSTAL, up, "a cluster hangs from nothing at " + at);
            if (m == SkyShapes.Mat.BREATHBLOOM) assertSame(SkyShapes.Mat.BREATH_MOSS, down, "a bloom off its moss at " + at);
            if (m == SkyShapes.Mat.SPORE_PUFF || m == SkyShapes.Mat.DRIFT_CRYSTAL) assertSame(SkyShapes.Mat.END_STONE, down, m + " on nothing at " + at);
            if (m == SkyShapes.Mat.CHORUS_FLOWER) assertSame(SkyShapes.Mat.CHORUS, down, "a flower on nothing at " + at);
            if (m == SkyShapes.Mat.CHORUS) {
                assertTrue(Math.floorMod(x, 16) >= 0 && (down == SkyShapes.Mat.CHORUS || down == SkyShapes.Mat.END_STONE || down == null), "chorus in " + down + " at " + at);
                if (up != null && down != null) // vanilla's rule (ChorusPlantBlock.canSurvive): a piece held above and below breaks with chorus beside it
                    for (int[] s : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                        assertTrue(w.get(List.of(x + s[0], y, z + s[1])) != SkyShapes.Mat.CHORUS, "chorus that breaks on its first update at " + at);
                if (down == null) { // an arm: its trunk is beside it, in the same chunk, with open air over it
                    boolean arm = false;
                    for (int[] s : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                        arm |= w.get(List.of(x + s[0], y, z + s[1])) == SkyShapes.Mat.CHORUS && w.get(List.of(x + s[0], y - 1, z + s[1])) == SkyShapes.Mat.CHORUS
                                && w.get(List.of(x + s[0], y + 1, z + s[1])) == null && (x + s[0]) >> 4 == x >> 4 && (z + s[1]) >> 4 == z >> 4;
                    assertTrue(arm, "chorus holds on to nothing at " + at);
                }
            }
            if (m == SkyShapes.Mat.TEARS)
                for (int[] s : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}}) {
                    SkyShapes.Mat by = w.get(List.of(x + s[0], y + s[1], z + s[2]));
                    assertTrue(by == SkyShapes.Mat.TEARS || by == SkyShapes.Mat.END_STONE || by == SkyShapes.Mat.VOID_SLATE || by == SkyShapes.Mat.BREATH_MOSS, "a pool runs out at " + at + " past " + by);
                }
        });
        return count;
    }

    @Test
    void theIslandsCarryTheirOwn() {
        ClusterLattice l = lattice(20261214L);
        int e = l.settings().endScale();
        Map<SkyShapes.Mat, Integer> all = new EnumMap<>(SkyShapes.Mat.class);
        for (int[] at : new int[][] {{0, 0}, {1, 0}, {0, 1}}) {
            SkyLayout.Roost r = SkyLayout.roost(l, P, l.cluster(at[0], at[1]));
            held(l, r.x(), r.z(), r.radius() / 16 + 2).forEach((m, n) -> all.merge(m, n, Integer::sum));
        }
        assertTrue(all.getOrDefault(SkyShapes.Mat.SCORCHED, 0) > 60, "burnt rock on the Roosts " + all);
        assertTrue(all.getOrDefault(SkyShapes.Mat.HOARD, 0) > 40, "Hoard Crystal under the crags " + all);
        assertTrue(all.getOrDefault(SkyShapes.Mat.VINE_TIP, 0) > 40, "Driftvines " + all);

        int halos = 0, crystals = 0, spires = 0;
        for (int i = -12; i <= 12 && halos < 6; i++)
            for (int j = -12; j <= 12 && halos < 6; j++) {
                SkyLayout.Halo h = SkyLayout.halo(l, P, i, j);
                if (h == null) continue;
                halos++;
                var n = held(l, h.x(), h.z(), 4);
                crystals += n.getOrDefault(SkyShapes.Mat.DRIFT_CRYSTAL, 0);
                spires += n.getOrDefault(SkyShapes.Mat.CRYSTAL_CLUSTER_DOWN, 0);
            }
        assertTrue(crystals >= halos * 2 && spires >= halos * 2, crystals + " crystals and " + spires + " spires on " + halos + " Halos");

        Map<SkyShapes.Mat, Integer> open = new EnumMap<>(SkyShapes.Mat.class);
        int cots = 0, rocks = 0;
        Cluster c = l.cluster(0, 0);
        for (int i = -6; i <= 6; i++)
            for (int j = -6; j <= 6; j++) {
                SkyLayout.Rock k = SkyLayout.cradleRock(l, P, Math.floorDiv(c.centerX() * e, P.cradleCell()) + i, Math.floorDiv(c.centerZ() * e, P.cradleCell()) + j);
                if (k == null) continue;
                rocks++;
                var w = world(l, k.x(), k.z(), 2);
                held(l, k.x(), k.z(), 2).forEach((m, n) -> open.merge(m, n, Integer::sum));
                for (int[] a : SkyDressing.cots(P.dressing(), k)) {
                    if (io.github.rowena151.endoverhaul.entity.WyrmNook.size((dx, dy, dz) -> w.containsKey(List.of(a[0] + dx, a[1] + dy, a[2] + dz))) == 1) cots++;
                }
            }
        assertTrue(rocks > 5 && cots >= rocks * 1.5, cots + " cots a Wyrm fits round " + rocks + " brood rocks");
        assertTrue(open.getOrDefault(SkyShapes.Mat.BREATHBLOOM, 0) >= rocks, "blooms in the Cradle " + open);

        Map<SkyDressing.Growth, Integer> grown = new EnumMap<>(SkyDressing.Growth.class);
        for (int i = 40; i < 60; i++)
            for (int j = 40; j < 60; j++)
                for (SkyLayout.Rock k : SkyLayout.shoals(l, P, i, j)) {
                    SkyDressing.Growth g = SkyDressing.growth(P.dressing(), k);
                    if (grown.merge(g, 1, Integer::sum) <= 25 && g != SkyDressing.Growth.NONE) held(l, k.x(), k.z(), 2).forEach((m, n) -> open.merge(m, n, Integer::sum));
                }
        for (SkyDressing.Growth g : SkyDressing.Growth.values()) assertTrue(grown.getOrDefault(g, 0) > 10, "growth on the Shoals " + grown);
        assertTrue(open.getOrDefault(SkyShapes.Mat.CHORUS_FLOWER, 0) > 20 && open.getOrDefault(SkyShapes.Mat.TEARS, 0) > 100, "chorus and pools " + open);
    }

    /** The same over many worlds, for what goes wrong only on a rare island. */
    @Test
    void chorusVinesAndCrystalsHoldInEveryWorld() {
        int chorus = 0, grown = 0, halos = 0, gapped = 0;
        Map<SkyDressing.Form, Integer> forms = new EnumMap<>(SkyDressing.Form.class);
        for (long seed : new long[] {7919, 15838, 79190, 5, 77}) {
            ClusterLattice l = lattice(seed);
            SkyLayout.Roost r = SkyLayout.roost(l, P, l.cluster(0, 0));
            held(l, r.x(), r.z(), r.radius() / 16 + 2);
            for (int i = 20; i < 60; i++)
                for (int j = 20; j < 60; j++)
                    for (SkyLayout.Rock k : SkyLayout.shoals(l, P, i, j))
                        if (k.radius() >= 6) {
                            boolean grows = SkyDressing.growth(P.dressing(), k) == SkyDressing.Growth.CHORUS;
                            if (grows) chorus++;
                            forms.merge(SkyDressing.form(P.dressing(), k), 1, Integer::sum);
                            // the islet alone: where another has grown through it, the feature clears what no longer holds
                            Map<List<Integer>, SkyShapes.Mat> w = new java.util.HashMap<>();
                            for (int cx = -2; cx <= 2; cx++)
                                for (int cz = -2; cz <= 2; cz++)
                                    new SkyShapes.RockShape(k, P.dressing()).fill(((k.x() >> 4) + cx) << 4, ((k.z() >> 4) + cz) << 4, (x, y, z, m) -> w.put(List.of(x, y, z), m));
                            var n = held(w, k.x(), k.z(), 1);
                            if (grows && n.containsKey(SkyShapes.Mat.CHORUS)) grown++;
                            w.forEach((at, m) -> {
                                if (m == SkyShapes.Mat.END_ROD) assertTrue(w.get(List.of(at.get(0), at.get(1) - 1, at.get(2))) != null && !w.containsKey(List.of(at.get(0), at.get(1) + 1, at.get(2))),
                                        "a light on nothing or under rock at " + at);
                                if (m == SkyShapes.Mat.DRIFT_CRYSTAL) assertFalse(w.containsKey(List.of(at.get(0), at.get(1) + 1, at.get(2))), "a crystal under rock at " + at);
                            });
                        }
            for (int i = -8; i <= 8; i++)
                for (int j = -8; j <= 8; j++) {
                    SkyLayout.Halo h = SkyLayout.halo(l, P, i, j);
                    if (h == null) continue;
                    halos++;
                    var n = held(l, h.x(), h.z(), 4);
                    if (n.getOrDefault(SkyShapes.Mat.DRIFT_CRYSTAL, 0) >= 4) gapped++;
                }
        }
        assertTrue(chorus > 300 && halos > 40, chorus + " chorus islets and " + halos + " Halos looked at");
        assertTrue(grown > chorus * 0.97, "chorus stands on " + grown + " of " + chorus + " islets it should");
        for (SkyDressing.Form f : SkyDressing.Form.values()) assertTrue(forms.getOrDefault(f, 0) > 40, "every form is met: " + forms);
        System.out.println("islet forms: " + forms);
        assertTrue(gapped > halos * 0.9, "Halos with crystals to leap by: " + gapped + " of " + halos);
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
