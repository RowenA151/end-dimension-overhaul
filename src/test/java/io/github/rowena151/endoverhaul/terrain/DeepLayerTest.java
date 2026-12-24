package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DeepLayerTest {
    /** Open void everywhere, every cell a slab. */
    private static final DeepLayer.Probe OPEN = new DeepLayer.Probe() {
        @Override public double islandHeight(int x, int z) { return 0; }
        @Override public double cover(int x, int z) { return 1; }
    };

    @Test
    void slabsStayInTheirBandAndAreSolidAtTheirCentre() {
        DeepLayer.Settings s = DeepLayer.Settings.DEFAULT;
        DeepLayer l = new DeepLayer(42L, s, OPEN);
        DeepLayer.Column col = new DeepLayer.Column();
        int found = 0;
        for (int cx = -5; cx <= 5; cx++)
            for (int cz = -5; cz <= 5; cz++) {
                DeepLayer.Slab sl = l.slab(cx, cz);
                assertNotNull(sl, "cover 1 gives every cell a slab");
                assertTrue(sl.top() <= s.topMax() && sl.top() >= s.topMin());
                l.column((int) sl.x(), (int) sl.z(), col);
                if (col.n == 0) continue; // a spout hole
                found++;
                for (int i = 0; i < col.n; i++) {
                    assertTrue(col.lo[i] >= s.bottomMin() - 1e-9, "slab reaches under bottomMin");
                    assertTrue(col.hi[i] <= l.ceiling() + 1e-9, "slab over the layer's ceiling");
                }
                double top = col.top();
                assertTrue(l.density(col, (int) Math.ceil(top) - 1) > 0, "top of the slab not rock");
                assertTrue(l.density(col, (int) Math.ceil(top) + 2) < 0 || col.stack != null, "air over the slab");
            }
        assertTrue(found > 50);
    }

    @Test
    void shoalsAreTerracedAndHangAKeel() {
        DeepLayer l = new DeepLayer(11L, DeepLayer.Settings.DEFAULT, OPEN);
        DeepLayer.Column col = new DeepLayer.Column();
        int rolling = 0, keeled = 0, n = 0;
        for (int cx = 0; cx < 8; cx++)
            for (int cz = 0; cz < 8; cz++) {
                DeepLayer.Slab sl = l.slab(cx, cz);
                if (sl == null || sl.spout()) continue;
                n++;
                double lo = 1e9, hi = -1e9, deepest = 0;
                for (int dx = (int) -sl.r(); dx <= sl.r(); dx += 2)
                    for (int dz = (int) -sl.r(); dz <= sl.r(); dz += 2) {
                        l.column((int) (sl.x() + dx), (int) (sl.z() + dz), col);
                        if (col.n == 0) continue;
                        double t = col.top();
                        lo = Math.min(lo, t);
                        hi = Math.max(hi, t);
                        for (int i = 0; i < col.n; i++) deepest = Math.max(deepest, col.hi[i] - col.lo[i]);
                    }
                if (hi - lo >= 4) rolling++;
                if (deepest >= sl.thick() + 4) keeled++;
            }
        assertTrue(n > 20);
        assertTrue(rolling > n * 0.8, "tops too flat: " + rolling + " of " + n + " shoals roll 4+ blocks");
        assertTrue(keeled > n * 0.8, "too few keels: " + keeled + " of " + n);
    }

    @Test
    void seaStacksRiseFromTheSeaAndTethersReachTheirShoal() {
        DeepLayer l = new DeepLayer(23L, DeepLayer.Settings.DEFAULT, OPEN);
        DeepLayer.Forms f = l.forms();
        DeepLayer.Column col = new DeepLayer.Column();
        int stacks = 0, tethers = 0;
        for (int cx = -10; cx <= 10; cx++)
            for (int cz = -10; cz <= 10; cz++) {
                DeepLayer.Stack st = l.stack(cx, cz);
                if (st == null) continue;
                stacks++;
                l.column((int) Math.floor(st.x()), (int) Math.floor(st.z()), col);
                assertTrue(l.density(col, f.seaLevel()) > 0, "stack not solid at the sea");
                assertTrue(l.density(col, f.seaLevel() + 4) > 0, "stack not rising out of the sea");
                if (!st.tether()) continue;
                tethers++;
                // a tether is rock all the way from the sea into its shoal
                for (int y = f.seaLevel(); y <= (int) st.top() - 2; y++) assertTrue(l.density(col, y) > 0, "tether broken at y " + y);
            }
        assertTrue(stacks > 20, "too few stacks: " + stacks);
        assertTrue(tethers > 3, "too few tethers: " + tethers);
    }

    @Test
    void shoalTopsEaseIntoTheirCapInsteadOfPlateauing() {
        DeepLayer l = new DeepLayer(41L, DeepLayer.Settings.DEFAULT, OPEN);
        DeepLayer.Column col = new DeepLayer.Column();
        double cap = DeepLayer.Settings.DEFAULT.topMax();
        int tops = 0, atCap = 0;
        for (int x = -1200; x < 1200; x += 3)
            for (int z = -1200; z < 1200; z += 3) {
                l.column(x, z, col);
                for (int k = 0; k < col.n; k++) {
                    tops++;
                    assertTrue(col.hi[k] <= cap + 1e-9, "a top above the cap");
                    if (col.hi[k] > cap - 0.25) atCap++;
                }
            }
        assertTrue(tops > 1000);
        assertTrue(atCap < tops * 0.01, "flat tops cut at the cap: " + atCap + " of " + tops);
    }

    @Test
    void nothingStandsInASpoutsColumn() {
        DeepLayer l = new DeepLayer(31L, DeepLayer.Settings.DEFAULT, OPEN);
        DeepLayer.Column col = new DeepLayer.Column();
        for (int cx = -10; cx <= 10; cx++)
            for (int cz = -10; cz <= 10; cz++) {
                DeepLayer.Slab sl = l.slab(cx, cz);
                if (sl == null || !sl.spout()) continue;
                for (int dx = -2; dx <= 2; dx++)
                    for (int dz = -2; dz <= 2; dz++) {
                        if (dx * dx + dz * dz > 4) continue;
                        l.column(sl.sx() + dx, sl.sz() + dz, col);
                        for (int y = -64; y <= -8; y++) assertTrue(l.density(col, y) <= 0, "rock in a spout's column at y " + y);
                    }
            }
    }

    @Test
    void noShardsUnderIslands() {
        DeepLayer l = new DeepLayer(3L, DeepLayer.Settings.DEFAULT, new DeepLayer.Probe() {
            @Override public double islandHeight(int x, int z) { return 80; }
            @Override public double cover(int x, int z) { return 1; }
        });
        for (int cx = -6; cx <= 6; cx++)
            for (int cz = -6; cz <= 6; cz++) assertNull(l.shard(cx, cz), "a shard under an island");
    }

    @Test
    void mossCoversItsShareInPatchesAndThickensInSpray() {
        MossPatches m = new MossPatches(9L, 0.22, 9);
        int on = 0, spray = 0, n = 0, runs = 0;
        boolean last = false;
        for (int x = 0; x < 400; x++)
            for (int z = 0; z < 100; z++) {
                boolean a = m.mossed(x, z * 7, 0);
                if (a) on++;
                if (m.mossed(x, z * 7, 1)) spray++;
                n++;
            }
        for (int x = 0; x < 2000; x++) {
            boolean a = m.mossed(x, 0, 0);
            if (a && !last) runs++;
            last = a;
        }
        double share = on / (double) n;
        assertEquals(0.22, share, 0.06, "moss share");
        assertTrue(spray / (double) n > 0.6, "spray does not thicken the moss");
        assertTrue(runs < 2000 * 0.22 / 2.5, "moss is speckled, not in patches: " + runs + " runs");
    }

    @Test
    void noCoverNoSlabs() {
        DeepLayer l = new DeepLayer(1L, DeepLayer.Settings.DEFAULT, new DeepLayer.Probe() {
            @Override public double islandHeight(int x, int z) { return 0; }
            @Override public double cover(int x, int z) { return 0; }
        });
        double[] col = new double[2];
        for (int x = -200; x < 200; x += 7) {
            l.column(x, x * 3, col);
            assertTrue(col[1] < col[0]);
        }
    }

    @Test
    void underAnIslandTheSlabSitsBelowTheKeels() {
        DeepLayer.Settings s = DeepLayer.Settings.DEFAULT;
        DeepLayer l = new DeepLayer(7L, s, new DeepLayer.Probe() {
            @Override public double islandHeight(int x, int z) { return 80; }
            @Override public double cover(int x, int z) { return 1; }
        });
        for (int cx = 0; cx < 10; cx++) {
            DeepLayer.Slab sl = l.slab(cx, 0);
            if (sl != null) assertTrue(sl.top() <= s.underTop() + 1e-9, "slab under an island above underTop");
        }
    }

    @Test
    void spoutsHaveAHoleInsideTheirChunk() {
        DeepLayer l = new DeepLayer(99L, DeepLayer.Settings.DEFAULT, OPEN);
        double[] col = new double[2];
        int spouts = 0;
        for (int cx = -8; cx <= 8; cx++)
            for (int cz = -8; cz <= 8; cz++) {
                DeepLayer.Slab sl = l.slab(cx, cz);
                if (sl == null || !sl.spout()) continue;
                spouts++;
                int lx = sl.sx() & 15, lz = sl.sz() & 15;
                assertTrue(lx >= 3 && lx <= 12 && lz >= 3 && lz <= 12, "spout centre too near its chunk's edge");
                l.column(sl.sx(), sl.sz(), col);
                assertTrue(col[1] < col[0], "no hole at the spout");
                assertTrue(l.spoutsIn(sl.sx() >> 4, sl.sz() >> 4).contains(sl), "spoutsIn missed it");
            }
        assertTrue(spouts > 0);
    }

    @Test
    void sameSeedSameLayer() {
        DeepLayer a = new DeepLayer(5L, DeepLayer.Settings.DEFAULT, OPEN), b = new DeepLayer(5L, DeepLayer.Settings.DEFAULT, OPEN);
        double[] ca = new double[2], cb = new double[2];
        for (int x = -300; x < 300; x += 13) {
            a.column(x, -x, ca);
            b.column(x, -x, cb);
            assertArrayEquals(ca, cb);
        }
    }

    @Test
    void greatSpoutStandsInOpenVoidBesideAnIsland() {
        // an island west of x = 0, open void east of it
        DeepLayer.Probe half = new DeepLayer.Probe() {
            @Override public double islandHeight(int x, int z) { return x < 0 ? 60 : 0; }
            @Override public double cover(int x, int z) { return 0; }
        };
        DeepLayer.Settings d = DeepLayer.Settings.DEFAULT;
        DeepLayer.Settings s = new DeepLayer.Settings(true, d.cell(), d.widthMin(), d.widthMax(), d.thickMin(), d.thickMax(), d.topMin(), d.topMax(),
                d.bottomMin(), d.underTop(), d.islandF(), d.spoutChance(), d.spoutMinWidth(), d.spoutRadius(), d.crownMin(), d.crownMax(), 640, 1.0, 400, d.rimWobble());
        DeepLayer l = new DeepLayer(3L, s, half);
        int[] g = l.great(0, 0);
        assertEquals(2, g.length, "no Great Spout beside the island");
        assertTrue(g[0] >= 0 && g[0] <= 16, "Great Spout not by the rim: " + g[0]);
    }

    /** The world's own share of cells with a shoal, in open void. */
    private static final DeepLayer.Probe WORLD = new DeepLayer.Probe() {
        @Override public double islandHeight(int x, int z) { return 0; }
        @Override public double cover(int x, int z) { return 0.18; }
    };

    @Test
    void spansJoinShoalsAndCanBeCrossed() {
        DeepLayer.Column col = new DeepLayer.Column();
        int shoals = 0, spans = 0, broken = 0, blocked = 0;
        for (long seed = 1; seed <= 6; seed++) {
            DeepLayer l = new DeepLayer(seed, DeepLayer.Settings.DEFAULT, WORLD);
            for (int cx = -12; cx <= 12; cx++)
                for (int cz = -12; cz <= 12; cz++) {
                    if (l.slab(cx, cz) != null) shoals++;
                    for (DeepLayer.Span sp : l.spansFrom(cx, cz)) {
                        spans++;
                        if (sp.broken()) broken++;
                        if (!crossed(l, sp, true) || !crossed(l, sp, false)) blocked++;
                    }
                }
        }
        System.out.println("SPANS " + spans + " (" + broken + " broken, " + blocked + " blocked) for " + shoals + " shoals");
        assertTrue(spans > shoals * 0.25, "only " + spans + " spans for " + shoals + " shoals");
        // a third shoal or a ledge may stand in one now and then; every other can be walked and jumped, both ways
        assertTrue(blocked < spans * 0.06, blocked + " of " + spans + " spans can't be crossed both ways");
        assertTrue(broken > spans / 3 && broken < spans, broken + " of " + spans + " broken");
    }

    /** Whether a player walks and jumps from one end of a span to the other: up one block over a gap of two, level or down over three. */
    private static boolean crossed(DeepLayer l, DeepLayer.Span sp, boolean there) {
        DeepLayer.Column col = new DeepLayer.Column();
        java.util.Map<Long, Integer> ground = new java.util.HashMap<>();
        java.util.ArrayDeque<int[]> open = new java.util.ArrayDeque<>();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        double s0 = there ? 1 : sp.len() - 1, s1 = there ? sp.len() - 1 : 1;
        for (double s = 0; s <= sp.len(); s += 0.5)
            for (double w = -6; w <= 6; w += 0.5) {
                double a = sp.side(s) + w;
                int x = (int) Math.floor(sp.x() + sp.dx() * s - sp.dz() * a), z = (int) Math.floor(sp.z() + sp.dz() * s + sp.dx() * a);
                l.column(x, z, col);
                for (int i = 0; i < col.n; i++)
                    if (Math.abs(col.hi[i] - sp.top(s)) < 3) {
                        long k = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
                        if (ground.putIfAbsent(k, (int) Math.ceil(col.hi[i])) == null && Math.abs(s - s0) < 1 && seen.add(k)) open.add(new int[] {x, z});
                    }
            }
        while (!open.isEmpty()) {
            int[] p = open.poll();
            double along = (p[0] + 0.5 - sp.x()) * sp.dx() + (p[1] + 0.5 - sp.z()) * sp.dz();
            if (there ? along >= s1 - 1 : along <= s1 + 1) return true;
            int y = ground.get(((long) p[0] << 32) ^ (p[1] & 0xFFFFFFFFL));
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++) {
                    long k = ((long) (p[0] + dx) << 32) ^ ((p[1] + dz) & 0xFFFFFFFFL);
                    Integer t = ground.get(k);
                    if (t == null || t > y + 1 || Math.hypot(dx, dz) > (t > y ? 3.2 : 4.2) || !seen.add(k)) continue;
                    open.add(new int[] {p[0] + dx, p[1] + dz});
                }
        }
        return false;
    }

    @Test
    void hollowsAreWalkedInAndOut() {
        int shoals = 0, hollows = 0, blocked = 0;
        for (long seed = 1; seed <= 8; seed++) {
            DeepLayer l = new DeepLayer(seed, DeepLayer.Settings.DEFAULT, WORLD);
            for (int cx = -12; cx <= 12; cx++)
                for (int cz = -12; cz <= 12; cz++) {
                    if (l.slab(cx, cz) != null) shoals++;
                    DeepLayer.Hollow h = l.hollow(cx, cz);
                    if (h == null) continue;
                    hollows++;
                    assertTrue(l.inHollow((int) Math.floor(h.x()), h.floor() + 1, (int) Math.floor(h.z())) > 0.8, "its middle isn't in it: " + h);
                    if (!walkedOut(l, h)) blocked++;
                    assertTrue(walled(l, h), "a hole in the wall or the roof of " + h + " on seed " + seed);
                }
        }
        assertTrue(hollows > shoals / 40 && hollows < shoals / 8, hollows + " hollows in " + shoals + " shoals");
        // a neighbour shoal may lie across a cleft now and then
        assertTrue(blocked <= hollows * 0.1, blocked + " of " + hollows + " hollows have no way out on foot");
    }

    /** Whether a player walks from a hollow's middle, a block up at a time and two high, to the shoal's top by its cleft. */
    private static boolean walkedOut(DeepLayer l, DeepLayer.Hollow h) {
        DeepLayer.Column col = new DeepLayer.Column();
        java.util.ArrayDeque<int[]> open = new java.util.ArrayDeque<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        int x0 = (int) Math.floor(h.x()), z0 = (int) Math.floor(h.z());
        for (int y = (int) h.floor() - 2; y < h.floor() + 4; y++) if (stands(l, col, x0, y, z0)) open.add(new int[] {x0, y, z0});
        while (!open.isEmpty()) {
            int[] p = open.poll();
            l.column(p[0], p[2], col);
            if (p[1] >= col.top() && Math.hypot(p[0] - x0, p[2] - z0) > h.out() * 0.8) return true;
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                for (int up = 1; up >= -3; up--) {
                    int x = p[0] + d[0], y = p[1] + up, z = p[2] + d[1];
                    if (Math.hypot(x - x0, z - z0) > h.out() + 6 || !stands(l, col, x, y, z) || !seen.add(x + " " + y + " " + z)) continue;
                    open.add(new int[] {x, y, z});
                    break;
                }
        }
        return false;
    }

    /** Whether no open block of a hollow's chamber touches the void under its shoal. */
    private static boolean walled(DeepLayer l, DeepLayer.Hollow h) {
        DeepLayer.Column c = new DeepLayer.Column(), o = new DeepLayer.Column();
        int far = (int) Math.ceil(h.r() * 1.2);
        for (int x = (int) h.x() - far; x <= h.x() + far; x++)
            for (int z = (int) h.z() - far; z <= h.z() + far; z++) {
                if (Math.hypot(x - h.x(), z - h.z()) > far) continue;
                l.column(x, z, c);
                // a roof over its middle
                if (Math.hypot(x + 0.5 - h.x(), z + 0.5 - h.z()) < h.r() * 0.55 && !(c.top() > h.floor() + 2.6)) return false;
                for (int y = (int) h.floor() - 1; y < h.floor() + h.height(); y++) {
                    if (l.density(c, y) > 0 || l.inHollow(x, y, z) <= 0) continue;
                    for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        l.column(x + d[0], z + d[1], o);
                        double low = 1e9;
                        for (int i = 0; i < o.n; i++) low = Math.min(low, o.lo[i]);
                        if (y < low - 1) return false;
                    }
                }
            }
        return true;
    }

    private static boolean stands(DeepLayer l, DeepLayer.Column col, int x, int y, int z) {
        l.column(x, z, col);
        return l.density(col, y - 1) > 0 && l.density(col, y) <= 0 && l.density(col, y + 1) <= 0;
    }

    @Test
    void archesStandOnTwoStacksOverOpenSea() {
        DeepLayer.Column col = new DeepLayer.Column();
        int stacks = 0, arches = 0;
        for (long seed = 1; seed <= 6; seed++) {
            DeepLayer l = new DeepLayer(seed, DeepLayer.Settings.DEFAULT, WORLD);
            for (int cx = -14; cx <= 14; cx++)
                for (int cz = -14; cz <= 14; cz++) {
                    if (l.stack(cx, cz) != null) stacks++;
                    for (DeepLayer.Span sp : l.arches(cx, cz)) {
                        arches++;
                        double[] m = sp.at(sp.len() / 2);
                        assertTrue(l.spanWithin(m[0], m[1], 1), "nothing keeps needles off the arch " + sp);
                        assertTrue(sp.top(sp.len() / 2) < l.ceiling(), "the arch is cut off at the layer's ceiling: " + sp);
                        for (double s = 0; s <= sp.len(); s++) {
                            double[] p = sp.at(s);
                            int x = (int) Math.floor(p[0]), z = (int) Math.floor(p[1]);
                            l.column(x, z, col);
                            boolean rock = false;
                            for (int y = -3; y <= 1; y++) rock |= l.density(col, (int) Math.floor(sp.top(s)) + y) > 0;
                            assertTrue(rock, "a gap at " + s + " in the arch " + sp + " on seed " + seed);
                        }
                    }
                }
        }
        System.out.println("ARCHES " + arches + " for " + stacks + " stacks");
        assertTrue(arches > stacks / 40 && arches < stacks / 3, arches + " arches for " + stacks + " stacks");
    }
}
