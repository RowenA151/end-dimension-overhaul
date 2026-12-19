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
        int[] at = regionSpot(r);
        Ribbons.Column c = new Ribbons.Column();
        // follow a strip: from a ribbon column, step 4 blocks at a time to the ribbon column ahead that is furthest from the start
        int x = at[0], z = at[1];
        boolean found = false;
        outer:
        for (int dx = 0; dx < 300; dx++)
            for (int dz = 0; dz < 300; dz += 3) {
                r.column(at[0] + dx, at[1] + dz, MID, c);
                if (c.layers > 0 && c.top[0] - c.bottom[0] > 4) {
                    x = at[0] + dx;
                    z = at[1] + dz;
                    found = true;
                    break outer;
                }
            }
        assertTrue(found, "no ribbon near " + at[0] + "," + at[1]);
        int sx = x, sz = z;
        double heading = 0, far = 0;
        for (int step = 0; step < 200; step++) {
            boolean moved = false;
            for (int t = 0; t < 24 && !moved; t++) {
                double a = heading + (t % 2 == 0 ? 1 : -1) * (t / 2) * Math.PI / 12;
                int nx = (int) Math.round(x + Math.cos(a) * 4), nz = (int) Math.round(z + Math.sin(a) * 4);
                r.column(nx, nz, MID, c);
                if (c.layers > 0 && Math.hypot(nx - sx, nz - sz) >= Math.hypot(x - sx, z - sz) - 1) {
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
            if (c.layers > 0 && !EndZones.nearEyrie(l, x, z, EndZones.Rules.DEFAULT.eyrieClear())) {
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
            assertTrue(Ribbons.profile(0.99, shape) < 0.5, "the edge does not round over (shape " + shape + ")");
        }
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
                if (c.layers == 1) {
                    cross.add(new double[] {c.top[0] - c.bottom[0], c.inside[0]});
                    continue;
                }
                if (cross.size() >= 3) {
                    double max = 0;
                    for (double[] q : cross) max = Math.max(max, q[0]);
                    // its first and last columns, at the very edge, are a thin rounded rim: no wall nearly as tall as the strip
                    for (double[] q : new double[][] {cross.get(0), cross.get(cross.size() - 1)})
                        if (q[1] < 1) {
                            assertTrue(q[0] < 0.6 * max, "a " + q[0] + "-block wall at the edge of a " + max + "-block strip at z " + z);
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
}
