package io.github.rowena151.endoverhaul.skylayer;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The Elder Aeries (docs/22): each stands clear in its Roost, can be walked from the main crag to its core, and has the floor its fight needs. */
class SkyAerieTest {
    private static final SkyLayout.Params P = SkyLayout.Params.DEFAULT;
    /** What a body passes through or stands beside, not on. */
    private static final Set<Mat> SOFT = EnumSet.of(Mat.VINE, Mat.VINE_RIPE, Mat.VINE_TIP, Mat.CRYSTAL_CLUSTER_DOWN, Mat.BREATHBLOOM);

    private record World(ClusterLattice l, SkyLayout.Roost r, Map<Long, Mat> blocks) {
        Mat at(int x, int y, int z) {
            return blocks.get(key(x, y, z));
        }

        boolean solid(int x, int y, int z) {
            Mat m = at(x, y, z);
            return m != null && !SOFT.contains(m) && !m.living();
        }

        /** Whether a player can stand with their feet at (x, y, z). */
        boolean stand(int x, int y, int z) {
            return solid(x, y - 1, z) && !solid(x, y, z) && !solid(x, y + 1, z);
        }
    }

    private static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | y & 0xFFF;
    }

    /** The main crag, the Aerie and all between, as the feature lays them. */
    private static World world(ClusterLattice l, SkyLayout.Roost r) {
        Map<Long, Mat> out = new HashMap<>();
        SkyAerie.Aerie a = r.aerie();
        SkyLayout.Crag m = r.crags().get(0);
        int far = 48;
        for (int cx = (Math.min(a.x(), m.x()) - far) >> 4; cx <= (Math.max(a.x(), m.x()) + far) >> 4; cx++)
            for (int cz = (Math.min(a.z(), m.z()) - far) >> 4; cz <= (Math.max(a.z(), m.z()) + far) >> 4; cz++)
                for (SkyShapes.Shape s : SkyLayout.shapesNear(l, P, cx << 4, cz << 4)) s.fill(cx << 4, cz << 4, (x, y, z, mat) -> out.put(key(x, y, z), mat));
        return new World(l, r, out);
    }

    /** {@code each} Aeries of every form, from several worlds. */
    private static List<World> some(int each) {
        Map<SkyAerie.Form, Integer> have = new EnumMap<>(SkyAerie.Form.class);
        List<World> out = new ArrayList<>();
        for (long seed : new long[] {20261214L, 5, -77, 4242, 90210, 8, 9})
            for (int i = -2; i <= 2; i++)
                for (int j = -2; j <= 2; j++) {
                    ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
                    SkyLayout.Roost r = SkyLayout.roost(l, P, l.cluster(i, j));
                    if (r.aerie() != null && have.merge(r.aerie().form(), 1, Integer::sum) <= each) out.add(world(l, r));
                }
        assertEquals(each * 3, out.size(), "forms found " + have);
        return out;
    }

    @Test
    void everyRoostHasOneClearOfTheRest() {
        for (long seed : new long[] {1, 2, 20261214L, -77}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            for (int i = -2; i <= 2; i++)
                for (int j = -2; j <= 2; j++) {
                    SkyLayout.Roost r = SkyLayout.roost(l, P, l.cluster(i, j));
                    SkyAerie.Aerie a = r.aerie();
                    assertNotNull(a, "no Aerie over cluster " + i + "," + j + " of world " + seed);
                    double d = Math.hypot(a.x() - r.x(), a.z() - r.z());
                    assertTrue(d - a.form().reach() >= P.roostClear() - 1 && d + a.form().reach() <= r.radius(), "an Aerie out of its Roost");
                    for (SkyLayout.Crag c : r.crags())
                        assertTrue(Math.hypot(a.x() - c.x(), a.z() - c.z()) >= a.form().reach() + c.radius() + 4, "a crag grown into the Aerie");
                }
        }
    }

    @Test
    void theArenaHasItsFloorCoreAndVault() {
        for (World w : some(8)) {
            SkyAerie.Aerie a = w.r().aerie();
            int[] c = a.core(), v = a.vault();
            assertEquals(Mat.TRIAL_CORE, w.at(c[0], c[1], c[2]), a + " has no core");
            assertTrue(String.valueOf(w.at(v[0], v[1], v[2])).startsWith("TRIAL_VAULT"), a + " has no vault");
            assertTrue(Math.hypot(v[0] - c[0], v[2] - c[2]) <= 15 && Math.abs(v[1] - c[1]) <= 6, "the core can't find its vault");
            int ring = 0, open = 0, moved = 0;
            for (int x = -9; x <= 9; x++)
                for (int z = -9; z <= 9; z++) {
                    double d = Math.hypot(x, z);
                    if (d < 4 || d > 9) continue;
                    ring++;
                    for (int h = 3; h >= -3; h--)
                        if (w.stand(c[0] + x, c[1] + h, c[2] + z) && !w.solid(c[0] + x, c[1] + h + 2, c[2] + z)) {
                            open++;
                            if (h != 0) moved++;
                            break;
                        }
                }
            assertTrue(moved > ring * 0.2, a.form() + ": a floor all but flat, " + moved + " of " + ring + " spots rise or sink");
            assertTrue(open > ring * 0.85, a.form() + ": a fight has " + open + " of " + ring + " spots to stand on");
        }
    }

    /** Every foothold a player on foot can reach from {@code from}: steps, single-block climbs, jumps over two blocks and drops of three. */
    private static Set<Long> reach(World w, int[] from) {
        Set<Long> seen = new java.util.HashSet<>();
        ArrayDeque<int[]> next = new ArrayDeque<>();
        next.add(from);
        seen.add(key(from[0], from[1], from[2]));
        while (!next.isEmpty()) {
            int[] p = next.poll();
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d == 0 || d > 3.2) continue;
                    for (int dy = 1; dy >= -3; dy--) {
                        int x = p[0] + dx, y = p[1] + dy, z = p[2] + dz;
                        if (!w.stand(x, y, z) || dy > 0 && w.solid(p[0], p[1] + 2, p[2])) continue;
                        int mx = p[0] + Math.round(dx / 2f), mz = p[2] + Math.round(dz / 2f), hi = Math.max(p[1], y);
                        if (d > 1.5 && (w.solid(mx, hi, mz) || w.solid(mx, hi + 1, mz) || w.solid(p[0], p[1] + 2, p[2]))) continue;
                        if (seen.add(key(x, y, z))) next.add(new int[] {x, y, z});
                    }
                }
        }
        return seen;
    }

    private static boolean beside(Set<Long> on, int x, int y, int z, int dy) {
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) for (int k = -dy; k <= dy; k++) if (on.contains(key(x + i, y + k, z + j))) return true;
        return false;
    }

    @Test
    void itIsWalkedFromTheMainCragToTheCore() {
        for (World w : some(20)) {
            SkyAerie.Aerie a = w.r().aerie();
            SkyLayout.Crag m = w.r().crags().get(0);
            int y = 440;
            while (!w.stand(m.x(), y, m.z())) y--;
            Set<Long> on = reach(w, new int[] {m.x(), y, m.z()});
            int[] d = a.door(), c = a.core(), v = a.vault();
            assertTrue(beside(on, d[0], d[1] + 1, d[2], 2), a.form() + ": no way over the causeway to " + a);
            assertTrue(beside(on, c[0], c[1], c[2], 1), a.form() + ": no way to the core of " + a);
            assertTrue(beside(on, v[0], v[1], v[2], 1), a.form() + ": no way to the vault of " + a);
            long by = on.stream().filter(q -> beside(Set.of(q), c[0], c[1], c[2], 1)).findAny().orElseThrow();
            Set<Long> back = reach(w, new int[] {(int) (by >> 38), (int) (by & 0xFFF), (int) (by << 26 >> 38)});
            assertTrue(back.contains(key(m.x(), y, m.z())), a.form() + ": no way back over the causeway from " + a);
            w.blocks().forEach((k, mat) -> {
                int x = (int) (k >> 38), z = (int) (k << 26 >> 38), h = (int) (k & 0xFFF);
                if (Math.hypot(x - a.x(), z - a.z()) > a.form().reach()) return;
                if (mat == Mat.URN || mat == Mat.YOKED || mat == Mat.WYRM_EGG || mat.name().startsWith("CRACKED_VAULT")) assertTrue(beside(on, x, h, z, 1), a.form() + ": no way to the " + mat + " at " + x + " " + h + " " + z + " of " + a);
            });
        }
    }

    @Test
    void whatHangsAndStandsIsHeld() {
        for (World w : some(8)) {
            SkyAerie.Aerie a = w.r().aerie();
            Map<Mat, Integer> count = new EnumMap<>(Mat.class);
            w.blocks().forEach((k, m) -> {
                int x = (int) (k >> 38), z = (int) (k << 26 >> 38), y = (int) (k & 0xFFF);
                if (Math.hypot(x - a.x(), z - a.z()) > a.form().reach() + 2) return;
                count.merge(m, 1, Integer::sum);
                assertTrue(y >= P.biomeBottom() && y <= 447, m + " out of the sky at y " + y);
                if (m == Mat.URN || m == Mat.YOKED || m == Mat.WYRM_EGG || m.name().startsWith("CRACKED_VAULT") || m == Mat.STORMGLASS || m == Mat.STORMGLASS_TIP) assertNotNull(w.at(x, y - 1, z), m + " stands on nothing at " + x + " " + y + " " + z);
                if (SkyVolume.kept(m)) assertNull(w.at(x, y + 1, z), w.at(x, y + 1, z) + " stands on the " + m + " at " + x + " " + y + " " + z + " of " + a);
                if (m == Mat.VINE || m == Mat.VINE_RIPE || m == Mat.VINE_TIP) assertTrue(w.at(x, y + 1, z) != null && w.at(x, y + 1, z) != Mat.VINE_TIP, "a vine hangs from nothing");
                if (m == Mat.CRYSTAL_CLUSTER_DOWN) assertSame(Mat.SHELF_CRYSTAL, w.at(x, y + 1, z), "a cluster hangs from nothing");
            });
            assertEquals(a.eggs(), count.getOrDefault(Mat.WYRM_EGG, 0), a.form() + " " + count);
            assertEquals(a.hoard() ? 1 : 0, count.entrySet().stream().filter(e -> e.getKey().name().startsWith("CRACKED_VAULT")).mapToInt(Map.Entry::getValue).sum(), "hoards of " + a);
            assertEquals(a.captive() ? 1 : 0, count.getOrDefault(Mat.YOKED, 0), "captives of " + a);
            assertEquals(a.urns(), count.getOrDefault(Mat.URN, 0), a.form() + " " + count);
            assertTrue(count.getOrDefault(Mat.STORMGLASS_TIP, 0) >= 4 && count.getOrDefault(Mat.BONE, 0) > 60, a.form() + " " + count);
        }
    }

    /** The causeways between a Roost's crags: from one to the next and back on foot. */
    @Test
    void everyCausewayIsWalkedBothWays() {
        int walked = 0;
        List<String> shut = new ArrayList<>();
        for (long seed : new long[] {4, 77, 5, 20261214}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            for (int i = -2; i <= 2; i++)
                for (int j = -1; j <= 1; j++)
                    for (SkyLayout.Link k : SkyLayout.roost(l, P, l.cluster(i, j)).links()) {
                        int mx = (k.a().x() + k.b().x()) / 2, mz = (k.a().z() + k.b().z()) / 2, far = (int) Math.hypot(k.a().x() - k.b().x(), k.a().z() - k.b().z()) / 2 + 10;
                        SkyWalk w = SkyWalk.of(l, P, mx, mz, far);
                        SkyWalk.At a = ground(w, k.a()), b = ground(w, k.b());
                        walked++;
                        if (!w.reach(a).contains(b) || !w.reach(b).contains(a)) shut.add(seed + ": " + k);
                    }
        }
        assertTrue(walked > 200, "only " + walked + " causeways");
        assertTrue(shut.isEmpty(), shut.size() + " of " + walked + " causeways can't be walked: " + shut);
    }

    /** Open ground by a crag's middle: not the bones that may lie there, nor under them, nor the Elder Perch. */
    private static SkyWalk.At ground(SkyWalk w, SkyLayout.Crag c) {
        for (int d = 0; d < 49; d++) {
            int x = c.x() + d % 7 - 3, z = c.z() + d / 7 - 3, y = 440;
            while (y > 325 && !w.solid(x, y, z)) y--;
            if (Math.abs(y - c.top()) <= 6 && w.hold(x, y + 1, z) && !w.blocks().get(new SkyWalk.At(x, y, z)).name().startsWith("BONE")) return new SkyWalk.At(x, y + 1, z);
        }
        throw new AssertionError("nowhere to stand on " + c);
    }

    /** As many of everything as the config allows still lie apart, with the vault's face clear. */
    @Test
    void aFullNestStillHasRoom() {
        for (SkyAerie.Form f : SkyAerie.Form.values())
            for (int k = 0; k < 12; k++) {
                SkyAerie.Aerie a = new SkyAerie.Aerie(0, 0, 0, f, k * 0.5, 6, 4, 3, true, true, SkyLayout.mix(9000 + k));
                Map<Long, Mat> b = new HashMap<>();
                for (int x = -4; x < 4; x++) for (int z = -4; z < 4; z++) new SkyAerie.AerieShape(a).fill(x * 16, z * 16, (bx, by, bz, m) -> b.put(key(bx, by + 200, bz), m));
                assertEquals(4, b.values().stream().filter(m -> m == Mat.URN).count(), "urns of " + a);
                assertEquals(6, b.values().stream().filter(m -> m == Mat.WYRM_EGG).count(), "eggs of " + a);
                b.forEach((q, m) -> {
                    if (!m.name().contains("VAULT")) return;
                    int x = (int) (q >> 38), z = (int) (q << 26 >> 38), y = (int) (q & 0xFFF);
                    int fx = m.name().endsWith("EAST") ? 1 : m.name().endsWith("WEST") ? -1 : 0, fz = m.name().endsWith("SOUTH") ? 1 : m.name().endsWith("NORTH") ? -1 : 0;
                    assertNull(b.get(key(x + fx, y, z + fz)), m + " is blocked in " + a);
                });
            }
    }

    /** The Hollow Crag is one rock: the coils worn round it cut nothing loose. */
    @Test
    void theCoilsCutNothingLoose() {
        for (int k = 0; k < 12; k++) {
            SkyAerie.Aerie a = new SkyAerie.Aerie(0, 0, 0, SkyAerie.Form.HOLLOW_CRAG, k * 0.5, 3, 2, 3, true, true, SkyLayout.mix(5000 + k));
            Map<Long, Mat> b = new HashMap<>();
            for (int x = -4; x < 4; x++) for (int z = -4; z < 4; z++) new SkyAerie.AerieShape(a).fill(x * 16, z * 16, (bx, by, bz, m) -> b.put(key(bx, by + 200, bz), m));
            Set<Long> left = new java.util.HashSet<>(b.keySet());
            int all = left.size();
            ArrayDeque<long[]> next = new ArrayDeque<>();
            next.add(new long[] {a.core()[0], a.core()[1] + 200, a.core()[2]});
            while (!next.isEmpty()) {
                long[] p = next.poll();
                for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                    int x = (int) p[0] + d[0], y = (int) p[1] + d[1], z = (int) p[2] + d[2];
                    if (left.remove(key(x, y, z))) next.add(new long[] {x, y, z});
                }
            }
            Map<Mat, Integer> loose = new EnumMap<>(Mat.class); // bones lie across each other corner to corner, and a vine may hang from them
            for (long q : left) if (!b.get(q).name().matches("(BONE|VINE).*")) loose.merge(b.get(q), 1, Integer::sum);
            assertTrue(loose.values().stream().mapToInt(Integer::intValue).sum() < 12, loose + " of " + all + " blocks adrift round " + a);
        }
    }

    /** The coils worn round a Hollow Crag never meet its hall: the only ways out of it are the mouth, the back door and the shaft. */
    @Test
    void theHallsWallIsWhole() {
        for (int k = 0; k < 80; k++) {
            SkyAerie.Aerie a = new SkyAerie.Aerie(0, 0, 0, SkyAerie.Form.HOLLOW_CRAG, 0, 3, 2, 3, true, true, SkyLayout.mix(700000 + k));
            Map<Long, Mat> b = new HashMap<>();
            for (int x = -4; x < 4; x++) for (int z = -4; z < 4; z++) new SkyAerie.AerieShape(a).fill(x * 16, z * 16, (bx, by, bz, m) -> b.put(key(bx, by + 200, bz), m));
            int floor = SkyAerie.Form.HOLLOW_CRAG.doorH + 200;
            Set<Long> seen = new java.util.HashSet<>();
            ArrayDeque<int[]> next = new ArrayDeque<>();
            next.add(new int[] {3, floor + 3, 0});
            while (!next.isEmpty()) {
                int[] p = next.poll();
                // out through the mouth or the back door is no hole
                if (p[1] <= floor || p[1] > floor + 14 || p[0] > 6 || p[0] < -12 && Math.abs(p[2]) < BACK_DOOR || b.containsKey(key(p[0], p[1], p[2])) || !seen.add(key(p[0], p[1], p[2]))) continue;
                assertTrue(Math.hypot(p[0], p[2]) < 30, "a hole in the hall's wall at " + java.util.Arrays.toString(p) + " of " + a);
                for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) next.add(new int[] {p[0] + d[0], p[1] + d[1], p[2] + d[2]});
            }
        }
    }

    /** From nearly every side a Hollow Crag is seen to be wound round: the groove's dark line runs right round it, also outside the hall. */
    @Test
    void theCoilsShowFromEverySide() {
        for (int k = 0; k < 20; k++) {
            SkyAerie.Aerie a = new SkyAerie.Aerie(0, 0, 0, SkyAerie.Form.HOLLOW_CRAG, 0, 3, 2, 3, true, true, SkyLayout.mix(900000 + k));
            Map<Long, Mat> b = new HashMap<>();
            for (int x = -4; x < 4; x++) for (int z = -4; z < 4; z++) new SkyAerie.AerieShape(a).fill(x * 16, z * 16, (bx, by, bz, m) -> b.put(key(bx, by + 200, bz), m));
            for (long q : b.keySet()) assertTrue(Math.hypot((int) (q >> 38), (int) (q << 26 >> 38)) <= SkyAerie.Form.HOLLOW_CRAG.reach() + 6, "the rock stands out too far on " + a);
            int lips = 0; // rock with two blocks of air right behind it, then rock again
            for (long q : b.keySet()) {
                int x = (int) (q >> 38), z = (int) (q << 26 >> 38), y = (int) (q & 0xFFF);
                double r = Math.hypot(x, z);
                if (y > 196 || y < 155 || r < 12 || x > 0 || b.get(q) != Mat.END_STONE) continue;
                Mat[] in = new Mat[5];
                for (int i = 1; i < 5; i++) in[i] = b.get(key((int) Math.round(x * (r - i) / r), y, (int) Math.round(z * (r - i) / r)));
                if (in[1] == null && in[2] == null && in[4] != null) lips++;
            }
            assertTrue(lips < 130, lips + " blocks stand loose before the grooves of " + a);
            double deep = 0;
            int sides = 0, seen = 0;
            for (int deg = 60; deg <= 300; deg += 5) { // the mouth is before that and after it
                double c = Math.cos(Math.toRadians(deg)), d = Math.sin(Math.toRadians(deg));
                boolean line = false;
                int[] out = new int[40];
                for (int h = 0; h < out.length; h++) {
                    Mat m = null;
                    for (int r = 43; r > 0 && m == null; r--) {
                        m = b.get(key((int) Math.round(c * r), 200 - h, (int) Math.round(d * r)));
                        out[h] = r;
                    }
                    line |= h >= 9 && h < 24 && m == Mat.OBSIDIAN;
                }
                int most = 0;
                for (int h = 13; h < 25; h++) { // outside the hall, where no groove can be cut
                    int above = 0, below = 0;
                    for (int q = 1; q <= 8; q++) {
                        above = Math.max(above, out[h - q]);
                        below = Math.max(below, out[h + q]);
                    }
                    most = Math.max(most, Math.min(above, below) - out[h]);
                }
                deep += most;
                sides++;
                if (line) seen++;
            }
            assertTrue(deep / sides > 2.6, "the turns stand out by only " + deep / sides + " blocks on " + a);
            assertTrue(seen >= sides * 0.7, "the groove shows on only " + seen + " of " + sides + " sides of " + a);
        }
    }

    /** Half the width of the strip behind the hall in which its back door lies. */
    private static final int BACK_DOOR = 9;

    /** Every yard's hoist has its load: a chain from the arm down to a square of slabs, wherever the rock lies under it. */
    @Test
    void everyHoistHasItsLoad() {
        for (SkyAerie.Form f : SkyAerie.Form.values())
            for (int k = 0; k < 40; k++) {
                SkyAerie.Aerie a = new SkyAerie.Aerie(0, 0, 0, f, k * 0.5, 3, 2, 3, true, true, SkyLayout.mix(7000 + k));
                Map<Long, Mat> b = new HashMap<>();
                for (int x = -4; x < 4; x++) for (int z = -4; z < 4; z++) new SkyAerie.AerieShape(a).fill(x * 16, z * 16, (bx, by, bz, m) -> b.put(key(bx, by + 200, bz), m));
                boolean load = b.entrySet().stream().anyMatch(e -> {
                    if (e.getValue() != Mat.CHAIN) return false;
                    int x = (int) (e.getKey() >> 38), z = (int) (e.getKey() << 26 >> 38), y = (int) (e.getKey() & 0xFFF), slabs = 0;
                    for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (b.get(key(x + i, y - 1, z + j)) == Mat.PURPUR_SLAB) slabs++;
                    return slabs >= 3;
                });
                assertTrue(load, "nothing on the hoist of " + a);
            }
    }

    /** Neither time nor order may change what a chunk gets (C2ME fills them at once from many threads). */
    @Test
    void chunksFilledAtOnceComeOutTheSame() {
        World w = some(1).get(0);
        List<Map<Long, Mat>> all = java.util.stream.IntStream.range(0, 16).parallel().mapToObj(i -> world(w.l(), w.r()).blocks()).toList();
        for (Map<Long, Mat> m : all) assertEquals(w.blocks(), m);
    }
}
