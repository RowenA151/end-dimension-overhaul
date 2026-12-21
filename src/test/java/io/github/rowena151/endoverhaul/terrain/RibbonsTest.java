package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import org.junit.jupiter.api.Test;

class RibbonsTest {
    private static final Ribbons.Settings S = Ribbons.Settings.DEFAULT;
    /** Overworld blocks past a domain edge in the middle of the Ribbons' band (between start and end). */
    private static final double MID = (S.start() + S.end()) / 2;

    /** A column well inside a wide strip near {@link #regionSpot}. */
    private static int[] stripSpot(Ribbons r) {
        int[] at = regionSpot(r);
        Ribbons.Column c = new Ribbons.Column();
        for (int rad = 0; rad < 400; rad += 2)
            for (int a = 0; a < 64; a++) {
                int x = at[0] + (int) (Math.cos(a * Math.PI / 32) * rad), z = at[1] + (int) (Math.sin(a * Math.PI / 32) * rad);
                r.column(x, z, MID, c);
                if (c.layers == 1 && !c.loose[0] && c.inside[0] > 6) return new int[] {x, z};
            }
        throw new AssertionError("no wide strip near " + at[0] + "," + at[1]);
    }

    /** A spot well inside a Ribbon region (past the fade), searched from the origin outward. */
    private static int[] regionSpot(Ribbons r) {
        for (int i = 0; i < 200_000; i++) {
            int x = (int) (Math.cos(i * 0.618) * i * 0.4), z = (int) (Math.sin(i * 0.618) * i * 0.4);
            if (r.region(x, z, MID) >= 1) return new int[] {x, z};
        }
        throw new AssertionError("no Ribbon region");
    }

    @Test
    void noRibbonsNearADomainOrWhenOff() {
        Ribbons r = Ribbons.of(7, S);
        int[] at = regionSpot(r);
        assertEquals(0, r.region(at[0], at[1], S.start() - 1));
        assertEquals(0, r.region(at[0], at[1], S.end() + 1), "Ribbons die away before the deep Wastes");
        assertTrue(r.region(at[0], at[1], S.end() - S.fade() / 2) < 1, "and fade out on the way");
        Ribbons off = Ribbons.of(7, Ribbons.Settings.NONE);
        Ribbons.Column c = new Ribbons.Column();
        off.column(at[0], at[1], MID, c);
        assertEquals(0, c.layers);
        assertFalse(off.biome(at[0], at[1], MID));
    }

    @Test
    void stripsTaperAwayWhereTheGroundIsKeptClear() {
        Ribbons r = Ribbons.of(9, S);
        int[] at = regionSpot(r);
        Ribbons.Column full = new Ribbons.Column(), none = new Ribbons.Column(), half = new Ribbons.Column();
        int found = 0;
        for (int dx = -600; dx <= 600 && found < 40; dx += 3)
            for (int dz = -600; dz <= 600 && found < 40; dz += 7) {
                r.column(at[0] + dx, at[1] + dz, MID, full);
                if (full.layers == 0) continue;
                found++;
                r.column(at[0] + dx, at[1] + dz, MID, 0, none);
                assertEquals(0, none.layers, "no strip where the structures keep the ground clear");
                r.column(at[0] + dx, at[1] + dz, MID, 0.5, half);
                assertTrue(half.layers <= full.layers, "a half-cleared column holds no more strip than a clear one");
            }
        assertTrue(found > 0);
    }

    @Test
    void stripsAreNarrowLongAndWithinTheBuildHeight() {
        for (long seed = 1; seed <= 4; seed++) {
            Ribbons r = Ribbons.of(seed, S);
            int[] at = regionSpot(r);
            Ribbons.Column c = new Ribbons.Column();
            int solid = 0, cols = 0;
            // scan a 400 x 400 patch: the strips cover a small share of it
            for (int z = at[1] - 200; z < at[1] + 200; z += 2) {
                for (int x = at[0] - 200; x < at[0] + 200; x++) {
                    r.column(x, z, MID, c);
                    if (x % 2 == 0) cols++;
                    if (c.layers > 0) {
                        if (x % 2 == 0) solid++;
                        assertTrue(c.maxY() <= 122.5 && c.minY() > 0, "ribbon out of range " + c.minY() + ".." + c.maxY());
                        // thin only at its rounded edge: two blocks in from the edge it is at least a block thick
                        for (int i = 0; i < c.layers; i++) {
                            assertTrue(c.top[i] >= c.bottom[i], "inside out");
                            if (c.inside[i] >= 2) assertTrue(c.top[i] - c.bottom[i] >= 1, "too thin");
                        }
                    }
                }
            }
            double share = solid / (double) cols;
            assertTrue(share > 0.005 && share < 0.25, "seed " + seed + " ribbon share " + share);
        }
    }

    @Test
    void aStripRunsHundredsOfBlocks() {
        Ribbons r = Ribbons.of(3, S);
        Ribbons.Column c = new Ribbons.Column();
        // follow a strip: from a wide ribbon column, step 4 blocks at a time to the ribbon column ahead that is furthest from the start
        int[] st = stripSpot(r);
        int x = st[0], z = st[1];
        int sx = x, sz = z;
        double heading = 0, far = 0;
        for (int step = 0; step < 200; step++) {
            boolean moved = false;
            for (int t = 0; t < 24 && !moved; t++) {
                double a = heading + (t % 2 == 0 ? 1 : -1) * (t / 2) * Math.PI / 12;
                int nx = (int) Math.round(x + Math.cos(a) * 4), nz = (int) Math.round(z + Math.sin(a) * 4);
                r.column(nx, nz, MID, c);
                if (c.strips() > 0 && Math.hypot(nx - sx, nz - sz) >= Math.hypot(x - sx, z - sz) - 1) {
                    x = nx;
                    z = nz;
                    heading = a;
                    moved = true;
                }
            }
            if (!moved) break;
            far = Math.max(far, Math.hypot(x - sx, z - sz));
        }
        assertTrue(far >= 100, "the strip ended after " + far + " blocks");
    }

    @Test
    void theBiomeFollowsTheStrips() {
        ClusterLattice l = new ClusterLattice(5, LatticeSettings.DEFAULT);
        Ribbons r = Ribbons.of(5, S);
        int e = l.settings().endScale();
        int ribbon = 0, onStrip = 0;
        Ribbons.Column c = new Ribbons.Column();
        java.util.Random rnd = new java.util.Random(5);
        for (int i = 0; i < 20_000; i++) {
            int x = rnd.nextInt(200_000) - 100_000, z = rnd.nextInt(200_000) - 100_000;
            EndZones.Zone zone = EndZones.zone(l, x, z, EndZones.Rules.DEFAULT, EndZones.Sites.NONE, r);
            double past = EndZones.pastAnyEdge(l, x / (double) e, z / (double) e);
            r.column(x, z, past, c);
            if (zone == EndZones.Zone.RIBBON) {
                ribbon++;
                assertTrue(c.nearest < S.biomeMargin(), "Ribbon biome away from a strip");
                assertTrue(past > S.start(), "Ribbon biome near a domain");
                assertTrue(past < S.end(), "Ribbon biome in the deep Wastes");
                assertTrue(past < EndZones.Rules.DEFAULT.deep() - EndZones.Rules.DEFAULT.deepWobble(), "Ribbons reach the deep Wastes");
            }
            if (c.strips() > 0 && !EndZones.nearEyrie(l, x, z, EndZones.Rules.DEFAULT.eyrieClear())) {
                onStrip++;
                assertTrue(zone == EndZones.Zone.RIBBON || zone == EndZones.Zone.MARGIN || zone == EndZones.Zone.GROVE, "a strip outside the Ribbon biome");
            }
        }
        assertTrue(ribbon > 0 && onStrip > 0, ribbon + " " + onStrip);
        assertEquals(EndZones.zone(l, 1234, 5678, EndZones.Rules.DEFAULT, EndZones.Sites.NONE),
                EndZones.zone(l, 1234, 5678, EndZones.Rules.DEFAULT, EndZones.Sites.NONE, (io.github.rowena151.endoverhaul.terrain.Ribbons) null));
    }

    @Test
    void ribbonsLeaveThePatchBiomesReachable() {
        // V1-I's Obsidian and Mushroom patches and V1-J's Ribbons share the outer Wastes: every zone still turns up,
        // and the narrow strips take only a small bite out of the patches.
        ClusterLattice l = new ClusterLattice(5, LatticeSettings.DEFAULT);
        Ribbons r = Ribbons.of(5, S);
        int[] with = new int[EndZones.Zone.values().length], without = new int[with.length];
        java.util.Random rnd = new java.util.Random(11);
        for (int i = 0; i < 40_000; i++) {
            int x = rnd.nextInt(200_000) - 100_000, z = rnd.nextInt(200_000) - 100_000;
            with[EndZones.zone(l, x, z, EndZones.Rules.DEFAULT, EndZones.Sites.NONE, EndZones.Patches.DEFAULT, r, EndZones.Inverted.DEFAULT,
                    EndZones.Fen.DEFAULT).ordinal()]++; // the Breath Fen (docs/20) too
            without[EndZones.zone(l, x, z, EndZones.Rules.DEFAULT, EndZones.Sites.NONE, EndZones.Patches.DEFAULT).ordinal()]++;
        }
        String shares = java.util.Arrays.toString(with);
        for (EndZones.Zone z : EndZones.Zone.values())
            if (z != EndZones.Zone.MARGIN) assertTrue(with[z.ordinal()] > 0, z + " never turns up: " + shares);
        assertTrue(with[EndZones.Zone.WASTES.ordinal()] > with[EndZones.Zone.RIBBON.ordinal()], "Ribbons outnumber the Wastes: " + shares);
        assertTrue(with[EndZones.Zone.OBSIDIAN.ordinal()] >= 0.8 * without[EndZones.Zone.OBSIDIAN.ordinal()], "Ribbons swallow Obsidian: " + shares);
        assertTrue(with[EndZones.Zone.MUSHROOM.ordinal()] >= 0.8 * without[EndZones.Zone.MUSHROOM.ordinal()], "Ribbons swallow Mushroom: " + shares);
    }

    /** The cross-section's profile falls continuously from 1 on the centre line to 0 at the edge, steepest at the edge (rounded). */
    @Test
    void theProfileFallsSmoothlyToNothingAtTheEdge() {
        for (double shape : new double[] {S.crownShape(), S.keelShape()}) {
            assertEquals(1, Ribbons.profile(0, shape), 1e-12);
            assertEquals(0, Ribbons.profile(1, shape), 1e-12);
            assertEquals(0, Ribbons.profile(1.3, shape), 1e-12, "rock past the edge");
            double last = 1;
            for (int k = 1; k <= 1000; k++) {
                double t = k / 1000.0, v = Ribbons.profile(t, shape);
                assertTrue(v <= last + 1e-12, "the profile rose toward the edge at " + t);
                // continuous: no jump anywhere but the rounded last hundredth of the half width, where it drops to nothing
                if (t <= 0.99) assertTrue(last - v < 0.07, "a step of " + (last - v) + " at " + t + " (shape " + shape + ")");
                last = v;
            }
        }
        // the keel thins to nothing well before the edge (a thin rim, not a ragged wall); the crown is a flat walk
        // (2026-12-19: flatter) that keeps most of its height to its shoulder and then drops to the edge
        assertTrue(Ribbons.profile(0.9, S.keelShape()) < 0.05, "the keel hangs to the edge");
        assertTrue(Ribbons.profile(0.8, S.crownShape()) > 0.85, "the crown is not flat");
        // the crown is an ellipse: a quarter of the way in from the edge it has most of its height, so the edge rounds over
        assertEquals(Math.sqrt(1 - 0.75 * 0.75), Ribbons.profile(0.75, 0.5), 1e-12);
    }

    /**
     * Across a strip, block by block, the crown slopes down to the edge and the rock thins to nothing there: no lip, no
     * wall a few blocks high at the last column (the stepped look before), and the density is continuous across it.
     */
    @Test
    void aStripRoundsOverAtItsEdges() {
        Ribbons r = Ribbons.of(2, S);
        int[] at = regionSpot(r);
        Ribbons.Column c = new Ribbons.Column();
        int edges = 0;
        for (int z = at[1] - 300; z < at[1] + 300 && edges < 40; z += 7) {
            java.util.List<double[]> cross = new java.util.ArrayList<>(); // (thickness, inside) of each column of one crossing
            for (int x = at[0] - 300; x < at[0] + 300; x++) {
                r.column(x, z, MID, c);
                if (c.layers == 1 && c.strips() == 1) {
                    cross.add(new double[] {c.top[0] - c.bottom[0], c.inside[0]});
                    continue;
                }
                if (cross.size() >= 3) {
                    double max = 0;
                    for (double[] q : cross) max = Math.max(max, q[0]);
                    // its first and last columns, at the very edge, are the crown's short face at most (2026-12-19: a
                    // flatter crown with a crumbled edge): the keel never reaches the edge, so no wall as tall as the strip
                    for (double[] q : new double[][] {cross.get(0), cross.get(cross.size() - 1)})
                        if (q[1] < 1) {
                            assertTrue(q[0] <= S.crown() + S.keelEdgeSlope() + 1e-9, "a " + q[0] + "-block wall at the edge of a " + max + "-block strip at z " + z);
                            if (max > 8) assertTrue(q[0] < 0.6 * max, "a " + q[0] + "-block wall at the edge of a " + max + "-block strip at z " + z);
                            edges++;
                        }
                }
                cross.clear();
            }
        }
        assertTrue(edges > 5, "too few strip edges crossed: " + edges);
        // the density through the centre-line height is continuous as a column moves out across the edge
        Ribbons.Column a = new Ribbons.Column();
        a.layers = 1;
        double prev = Double.NaN;
        for (int k = 0; k <= 100; k++) {
            double t = k / 100.0;
            a.top[0] = 66 + S.crown() * Ribbons.profile(t, S.crownShape());
            a.bottom[0] = 66 - S.keel() * Ribbons.profile(t, S.keelShape());
            a.inside[0] = 8 * (1 - t);
            double v = a.density(66);
            if (!Double.isNaN(prev)) assertTrue(Math.abs(v - prev) < 0.25, "density jumped " + prev + " -> " + v + " at " + t);
            prev = v;
        }
        assertEquals(0, prev, 1e-9, "rock left at the edge");
    }

    /** A copy of {@code s} with one setting changed (by its record component's name). */
    static Ribbons.Settings with(Ribbons.Settings s, String name, Object value) throws Exception {
        var comps = Ribbons.Settings.class.getRecordComponents();
        Object[] args = new Object[comps.length];
        Class<?>[] types = new Class<?>[comps.length];
        for (int k = 0; k < comps.length; k++) {
            types[k] = comps[k].getType();
            args[k] = comps[k].getName().equals(name) ? value : comps[k].getAccessor().invoke(s);
        }
        return Ribbons.Settings.class.getDeclaredConstructor(types).newInstance(args);
    }

    /** Rock at block (x, y, z) of a column: what world gen makes solid (density over 0). */
    private static boolean rock(Ribbons.Column c, int y) {
        return c.layers > 0 && c.density(y) > 0;
    }

    /** Same seed, same settings: the same rock, whichever thread asks and in whatever order. */
    @Test
    void theRibbonsAreDeterministicAcrossThreads() throws Exception {
        Ribbons r = Ribbons.of(4, S);
        int[] at = regionSpot(r);
        int n = 96;
        double[] first = new double[n * n * 3];
        Ribbons.Column c = new Ribbons.Column();
        for (int k = 0; k < n * n; k++) {
            r.column(at[0] + k % n, at[1] + k / n, MID, c);
            first[k * 3] = c.layers;
            first[k * 3 + 1] = c.layers > 0 ? c.maxY() : 0;
            first[k * 3 + 2] = c.layers > 0 ? c.minY() : 0;
        }
        double[] again = new double[first.length];
        java.util.stream.IntStream.range(0, n * n).parallel().map(k -> n * n - 1 - k).forEach(k -> {
            Ribbons.Column q = new Ribbons.Column();
            Ribbons.of(4, S).column(at[0] + k % n, at[1] + k / n, MID, q);
            again[k * 3] = q.layers;
            again[k * 3 + 1] = q.layers > 0 ? q.maxY() : 0;
            again[k * 3 + 2] = q.layers > 0 ? q.minY() : 0;
        });
        assertArrayEquals(first, again);
        // a fresh instance from equal settings (a world reloaded) makes the same rock
        Ribbons fresh = Ribbons.of(4, with(S, "crumble", S.crumble()));
        fresh.column(at[0] + 17, at[1] + 33, MID, c);
        assertEquals(first[(33 * n + 17) * 3], c.layers);
    }

    /** Rock columns over a patch of strips: the Dec 21 strips (filled out, 7-34 wide) are about 1.8 times the Dec 18 ones (3-20). */
    @Test
    void stripsAreFilledOut() throws Exception {
        Ribbons.Settings old = with(with(with(with(S, "widthMin", 3.0), "widthMax", 20.0), "crumble", 0.0), "chunkChance", 0.0);
        old = with(with(old, "notchDepth", 0.0), "overhangReach", 0.0);
        double ratios = 0;
        int seeds = 0;
        for (long seed = 1; seed <= 4; seed++) {
            Ribbons now = Ribbons.of(seed, S), before = Ribbons.of(seed, old);
            int[] at = regionSpot(now);
            Ribbons.Column c = new Ribbons.Column();
            long a = 0, b = 0;
            double maxW = 0;
            for (int z = at[1] - 300; z < at[1] + 300; z += 3)
                for (int x = at[0] - 300; x < at[0] + 300; x++) {
                    now.column(x, z, MID, c);
                    if (c.strips() > 0) a++;
                    for (int k = 0; k < c.layers; k++) if (!c.loose[k]) maxW = Math.max(maxW, c.inside[k]);
                    before.column(x, z, MID, c);
                    if (c.strips() > 0) b++;
                }
            assertTrue(maxW <= S.widthMax() / 2 + S.crumble() + 1e-9, "a strip wider than widthMax: " + maxW);
            if (b > 2000) {
                ratios += a / (double) b;
                seeds++;
            }
        }
        double ratio = ratios / seeds;
        assertTrue(seeds >= 2 && ratio > 1.6 && ratio < 2.1, "the strips are " + ratio + " times as wide as before (" + seeds + " seeds)");
    }

    /**
     * The crumble (notches, loose chunks, overhangs) stays near the edge: no rock lies more than {@code crumbleReach}
     * past a strip's smooth edge, and all three kinds of wear turn up.
     */
    @Test
    void theCrumbleStaysNearTheEdge() {
        int notches = 0, loose = 0, overhangs = 0;
        double reach = S.crumbleReach();
        for (long seed = 1; seed <= 3; seed++) {
            Ribbons r = Ribbons.of(seed, S);
            int[] at = regionSpot(r);
            Ribbons.Column c = new Ribbons.Column();
            for (int z = at[1] - 250; z < at[1] + 250; z += 2)
                for (int x = at[0] - 250; x < at[0] + 250; x++) {
                    r.column(x, z, MID, c);
                    if (c.layers == 0) {
                        if (c.nearest < -2) notches++; // well inside the smooth edge yet no rock: a notch
                        continue;
                    }
                    assertTrue(c.nearest <= reach, "rock " + c.nearest + " blocks past a strip's edge at " + x + "," + z);
                    for (int k = 0; k < c.layers; k++) {
                        if (c.loose[k]) loose++;
                        // a shelf: the rock under the edge cut back, leaving a thin slab over air
                        else if (c.top[k] - c.bottom[k] <= S.overhangThickness() + 1e-9 && c.inside[k] > 0.5) overhangs++;
                    }
                }
        }
        assertTrue(notches > 50, "notches " + notches);
        assertTrue(loose > 50, "loose chunk columns " + loose);
        assertTrue(overhangs > 50, "overhang columns " + overhangs);
    }

    /**
     * Block by block over a patch of strips: every piece of rock cut off from the rest (a loose chunk, or a bit a notch
     * left) holds at least {@link Ribbons#MIN_CHUNK_BLOCKS} blocks, so there is no floating dust. (On seeds 1-10 the
     * pieces are joined face to face but for two of 3 and 5 blocks that touch the strip at an edge.)
     */
    @Test
    void noFloatingDustSpecks() {
        assertTrue(specks(null) > 5, "too few loose pieces");
    }

    /**
     * Where the clearance ramps fast (round a structure, blended from chunk corners as world gen does), the
     * connectivity chain reads each column it passes through at that column's own clearance, so it never keeps rock
     * that hangs on a column the clearance thinned away (2026-12-19 review: with the asking column's clearance, seeds
     * 5 and 6 left specks of 2 and 4 blocks here).
     */
    @Test
    void noFloatingDustWhereTheClearanceRamps() {
        specks(at -> new Ribbons.Field() {
            @Override
            public double past(int x, int z) {
                return MID;
            }

            @Override
            public double clear(int x, int z) {
                int x0 = x & ~15, z0 = z & ~15;
                double fx = (x & 15) / 16.0, fz = (z & 15) / 16.0;
                return (ramp(at, x0, z0) * (1 - fz) + ramp(at, x0, z0 + 16) * fz) * (1 - fx) + (ramp(at, x0 + 16, z0) * (1 - fz) + ramp(at, x0 + 16, z0 + 16) * fz) * fx;
            }
        });
    }

    /** A structure's clearance at a chunk corner: 0 within 8 blocks of a spot just off the strip, 1 from 32 out. */
    private static double ramp(int[] at, int x, int z) {
        double t = Math.max(0, Math.min(1, (Math.hypot(x - at[0] - 30, z - at[1] - 10) - 8) / 24));
        return t * t * (3 - 2 * t);
    }

    /**
     * Flood-fills patches of strips block by block (with {@code fields} giving each patch's clearance, or none) and
     * asserts every piece of rock cut off from the rest holds at least {@link Ribbons#MIN_CHUNK_BLOCKS} blocks; returns
     * how many such pieces there were.
     */
    private static int specks(java.util.function.Function<int[], Ribbons.Field> fields) {
        int pieces = 0;
        for (long seed = 1; seed <= 8; seed++) {
            Ribbons r = Ribbons.of(seed, S);
            int[] at = stripSpot(r);
            Ribbons.Field field = fields == null ? null : fields.apply(at);
            int n = 192, y0 = 20, h = 104;
            boolean[] solid = new boolean[n * n * h];
            Ribbons.Column c = new Ribbons.Column();
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++) {
                    int x = at[0] - n / 2 + i, z = at[1] - n / 2 + j;
                    if (field == null) r.column(x, z, MID, c);
                    else r.column(x, z, MID, field.clear(x, z), field, c);
                    if (c.layers == 0) continue;
                    for (int y = 0; y < h; y++) solid[(i * n + j) * h + y] = rock(c, y0 + y);
                }
            boolean[] seen = new boolean[solid.length];
            int[] stack = new int[solid.length];
            for (int s0 = 0; s0 < solid.length; s0++) {
                if (!solid[s0] || seen[s0]) continue;
                int sp = 0, size = 0;
                boolean border = false;
                stack[sp++] = s0;
                seen[s0] = true;
                while (sp > 0) {
                    int v = stack[--sp];
                    size++;
                    int y = v % h, ij = v / h, j = ij % n, i = ij / n;
                    if (i == 0 || j == 0 || i == n - 1 || j == n - 1) border = true;
                    // touching at a face, an edge or a corner: what the eye reads as joined
                    for (int di = -1; di <= 1; di++)
                        for (int dj = -1; dj <= 1; dj++)
                            for (int dy = -1; dy <= 1; dy++) {
                                int ni = i + di, nj = j + dj, ny = y + dy;
                                if (ni < 0 || nj < 0 || ny < 0 || ni >= n || nj >= n || ny >= h) continue;
                                int q = (ni * n + nj) * h + ny;
                                if (solid[q] && !seen[q]) {
                                    seen[q] = true;
                                    stack[sp++] = q;
                                }
                            }
                }
                if (border) continue; // may run on outside the patch
                pieces++;
                assertTrue(size >= Ribbons.MIN_CHUNK_BLOCKS, "a floating speck of " + size + " blocks near " + (at[0] - n / 2 + s0 / h / n) + ","
                        + (at[1] - n / 2 + s0 / h % n) + " y " + (y0 + s0 % h) + " (seed " + seed + ")");
            }
        }
        return pieces;
    }
}
