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
                        for (int i = 0; i < c.layers; i++) assertTrue(c.top[i] - c.bottom[i] >= 1, "too thin");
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
            with[EndZones.zone(l, x, z, EndZones.Rules.DEFAULT, EndZones.Sites.NONE, EndZones.Patches.DEFAULT, r).ordinal()]++;
            without[EndZones.zone(l, x, z, EndZones.Rules.DEFAULT, EndZones.Sites.NONE, EndZones.Patches.DEFAULT).ordinal()]++;
        }
        String shares = java.util.Arrays.toString(with);
        for (EndZones.Zone z : EndZones.Zone.values())
            if (z != EndZones.Zone.MARGIN) assertTrue(with[z.ordinal()] > 0, z + " never turns up: " + shares);
        assertTrue(with[EndZones.Zone.WASTES.ordinal()] > with[EndZones.Zone.RIBBON.ordinal()], "Ribbons outnumber the Wastes: " + shares);
        assertTrue(with[EndZones.Zone.OBSIDIAN.ordinal()] >= 0.8 * without[EndZones.Zone.OBSIDIAN.ordinal()], "Ribbons swallow Obsidian: " + shares);
        assertTrue(with[EndZones.Zone.MUSHROOM.ordinal()] >= 0.8 * without[EndZones.Zone.MUSHROOM.ordinal()], "Ribbons swallow Mushroom: " + shares);
    }
}
