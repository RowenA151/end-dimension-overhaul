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

    /** Dec 21 (biomes anywhere): the Shelf and the Kelp Forest are patches in a domain as well as out past it, at about the same share. */
    @Test
    void shelfAndKelpArePatchesAnywhere() {
        int[] in = new int[EndZones.Zone.values().length], out = new int[EndZones.Zone.values().length];
        int nIn = 0, nOut = 0;
        for (long seed = 0; seed < 4; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            Random r = new Random(seed * 7 + 3);
            for (int i = 0; i < 20000; i++) {
                double ox = r.nextInt(40000) - 20000, oz = r.nextInt(40000) - 20000;
                EndZones.Zone z = zone(l, ox, oz);
                if (z == EndZones.Zone.GROVE || z == EndZones.Zone.MARGIN || EndZones.nearEyrie(l, ox * E, oz * E, R.eyrieClear())) continue;
                if (EndZones.pastAnyEdge(l, ox, oz) < 0) {
                    nIn++;
                    in[z.ordinal()]++;
                } else {
                    nOut++;
                    out[z.ordinal()]++;
                }
            }
        }
        for (EndZones.Zone z : new EndZones.Zone[] {EndZones.Zone.SHELF, EndZones.Zone.DEEP}) {
            double a = in[z.ordinal()] / (double) nIn, b = out[z.ordinal()] / (double) nOut;
            assertTrue(a > 0.02 && b > 0.02, z + " share " + a + " in domains, " + b + " outside");
            assertTrue(a < 2 * b && b < 2 * a, z + " is not about as common in a domain (" + a + ") as outside (" + b + ")");
        }
        assertTrue(out[EndZones.Zone.SHELF.ordinal()] > out[EndZones.Zone.DEEP.ordinal()], "the Kelp Forest outnumbers the Shelf");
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

    /** V1-I: Obsidian patches are uncommon, Mushroom patches rare, both anywhere (past innerLimit, 0 by default) and only over Wastes. */
    @Test
    void obsidianAndMushroomArePatchesOverTheWastes() {
        EndZones.Patches p = EndZones.Patches.DEFAULT;
        for (long seed = 0; seed < 6; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            Random r = new Random(seed * 31 + 1);
            int[] n = new int[EndZones.Zone.values().length];
            for (int i = 0; i < 20000; i++) {
                double ox = r.nextInt(60000) - 30000, oz = r.nextInt(60000) - 30000;
                EndZones.Zone z = zone(l, ox, oz);
                n[z.ordinal()]++;
                EndZones.Zone bare = EndZones.zone(l, ox * E, oz * E, R, EndZones.Sites.NONE, EndZones.Patches.NONE);
                if (z == EndZones.Zone.OBSIDIAN) assertEquals(EndZones.Zone.WASTES, bare, "seed " + seed + ": an Obsidian patch over " + bare);
                else if (z == EndZones.Zone.MUSHROOM) // a Duskcap patch wins over a Shelf or Kelp Forest patch too (Dec 21)
                    assertTrue(bare == EndZones.Zone.WASTES || bare == EndZones.Zone.SHELF || bare == EndZones.Zone.DEEP, "seed " + seed + ": a Duskcap patch over " + bare);
                else assertEquals(bare, z, "seed " + seed + ": the patches changed a non-patch zone");
                if (z == EndZones.Zone.OBSIDIAN)
                    for (Domain d : l.domainsAround(ox, oz))
                        assertTrue(d.distance(ox, oz) >= d.radius() * p.obsidianInner(), "seed " + seed + ": Obsidian in a domain's heart");
            }
            int obs = n[EndZones.Zone.OBSIDIAN.ordinal()], mush = n[EndZones.Zone.MUSHROOM.ordinal()], wastes = n[EndZones.Zone.WASTES.ordinal()];
            assertTrue(obs > 0 && mush > 0, "seed " + seed + ": " + java.util.Arrays.toString(n));
            assertTrue(obs < wastes / 3, "seed " + seed + ": Obsidian is not uncommon: " + java.util.Arrays.toString(n));
            assertTrue(mush < obs, "seed " + seed + ": Mushroom is not the rarer: " + java.util.Arrays.toString(n));
            assertTrue(mush < 20000 * 0.05, "seed " + seed + ": Mushroom is not rare: " + java.util.Arrays.toString(n));
        }
    }

    /** Patches come in patches: a column in one has neighbours in it too (no speckle). */
    @Test
    void obsidianAndMushroomComeInPatches() {
        ClusterLattice l = new ClusterLattice(5, S);
        Random r = new Random(9);
        int found = 0, sameNear = 0;
        for (int i = 0; i < 200000 && found < 60; i++) {
            double x = r.nextInt(400000) - 200000, z = r.nextInt(400000) - 200000;
            EndZones.Zone at = EndZones.zone(l, x, z, R, EndZones.Sites.NONE);
            if (at != EndZones.Zone.OBSIDIAN && at != EndZones.Zone.MUSHROOM) continue;
            found++;
            if (EndZones.zone(l, x + 8, z, R, EndZones.Sites.NONE) == at) sameNear++;
        }
        assertTrue(found >= 30, "only " + found + " patch columns found");
        assertTrue(sameNear > found * 0.8, sameNear + " of " + found + " patch columns have the same zone 8 blocks over");
    }

    /** The Inverted Shelf (1.0.0): rare patches anywhere (Dec 21), laid over what the rules give there. */
    @Test
    void invertedShelfIsRarePatchesPastTheRim() {
        EndZones.Inverted inv = EndZones.Inverted.DEFAULT;
        for (long seed = 0; seed < 6; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            Random r = new Random(seed * 17 + 3);
            int[] n = new int[EndZones.Zone.values().length];
            int near = 0, nearInv = 0, far = 0, farInv = 0;
            for (int i = 0; i < 20000; i++) {
                double ox = r.nextInt(60000) - 30000, oz = r.nextInt(60000) - 30000;
                EndZones.Zone z = zone(l, ox, oz);
                n[z.ordinal()]++;
                EndZones.Zone bare = EndZones.zone(l, ox * E, oz * E, R, EndZones.Sites.NONE, EndZones.Patches.DEFAULT, null, EndZones.Inverted.NONE);
                if (z == EndZones.Zone.INVERTED) {
                    assertTrue(bare == EndZones.Zone.WASTES || bare == EndZones.Zone.SHELF || bare == EndZones.Zone.DEEP
                            || bare == EndZones.Zone.OBSIDIAN || bare == EndZones.Zone.MUSHROOM, "seed " + seed + ": an Inverted Shelf over " + bare);
                    for (Domain d : l.domainsAround(ox, oz))
                        assertTrue(d.distance(ox, oz) >= d.radius() * inv.innerLimit(), "seed " + seed + ": Inverted Shelf in a domain's heart");
                    assertTrue(EndZones.invertedDepth(l, ox * E, oz * E, R, EndZones.Sites.NONE, inv) > 0, "the zone and the terrain's depth disagree");
                } else assertEquals(bare, z, "seed " + seed + ": the Inverted Shelf changed a zone it does not take");
                double past = EndZones.pastAnyEdge(l, ox, oz);
                if (past > 0 && past < 200) {
                    near++;
                    if (z == EndZones.Zone.INVERTED) nearInv++;
                } else if (past > inv.coverRamp()) {
                    far++;
                    if (z == EndZones.Zone.INVERTED) farInv++;
                }
            }
            int invN = n[EndZones.Zone.INVERTED.ordinal()];
            assertTrue(invN > 0, "seed " + seed + ": no Inverted Shelf " + java.util.Arrays.toString(n));
            assertTrue(invN < 20000 * 0.15, "seed " + seed + ": the Inverted Shelf is not rare: " + java.util.Arrays.toString(n));
            assertTrue(invN < n[EndZones.Zone.WASTES.ordinal()] / 3, "seed " + seed + ": " + java.util.Arrays.toString(n));
            // Dec 21 (biomes anywhere): the same cover near a domain and far out, and some inside one
            assertTrue(far > 0 && near > 0 && nearInv > 0 && farInv > 0,
                    "seed " + seed + ": not found both near and far (" + nearInv + "/" + near + " near, " + farInv + "/" + far + " far)");
        }
    }

    @Test
    void invertedShelfNoneMakesNone() {
        ClusterLattice l = new ClusterLattice(3, S);
        Random r = new Random(4);
        for (int i = 0; i < 4000; i++) {
            double x = r.nextInt(400000) - 200000, z = r.nextInt(400000) - 200000;
            assertNotEquals(EndZones.Zone.INVERTED, EndZones.zone(l, x, z, R, EndZones.Sites.NONE, EndZones.Patches.DEFAULT, null, EndZones.Inverted.NONE));
            assertTrue(EndZones.invertedDepth(l, x, z, R, EndZones.Sites.NONE, EndZones.Inverted.NONE) <= 0);
        }
    }
    /** The cover fades in past innerLimit (no straight cut): thinner in the first part of the ramp than past its end. */
    @Test
    void invertedShelfFadesInPastTheInnerLimit() {
        EndZones.Inverted inv = new EndZones.Inverted(288, 0.5, 0.5, 900, 0.6, 0.2, 0);
        int lowN = 0, lowInv = 0, highN = 0, highInv = 0;
        for (long seed = 0; seed < 4; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            Random r = new Random(seed + 11);
            for (int i = 0; i < 40000; i++) {
                double ox = r.nextInt(40000) - 20000, oz = r.nextInt(40000) - 20000;
                double q = Double.POSITIVE_INFINITY;
                for (Domain d : l.domainsAround(ox, oz)) if (d.radius() > 0) q = Math.min(q, d.distance(ox, oz) / d.radius());
                boolean in = EndZones.invertedDepth(l, ox * E, oz * E, R, EndZones.Sites.NONE, inv) > 0;
                if (q >= 0.6 && q < 0.62) {
                    lowN++;
                    if (in) lowInv++;
                } else if (q >= 0.8 && q < 0.9) {
                    highN++;
                    if (in) highInv++;
                }
            }
        }
        assertTrue(lowN > 50 && highN > 50, lowN + " / " + highN);
        assertTrue(lowInv / (double) lowN < 0.5 * highInv / (double) highN,
                "no fade past innerLimit: " + lowInv + "/" + lowN + " at its edge, " + highInv + "/" + highN + " past the ramp");
    }

    /** The domain-inner allowance: inside a living domain's rim, where its life is full, patches are far commoner than 1.0.0's. */
    @Test
    void invertedShelfIsSeenInsideLivingDomains() {
        EndZones.Inverted old = new EndZones.Inverted(288, 0.03, 0.08, 900, 0.6, 0.12, 96);
        EndZones.Inverted now = EndZones.Inverted.DEFAULT;
        int n = 0, oldIn = 0, nowIn = 0;
        for (long seed = 0; seed < 3; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            Random r = new Random(seed + 29);
            for (int i = 0; i < 60000; i++) {
                double ox = r.nextInt(40000) - 20000, oz = r.nextInt(40000) - 20000;
                double q = Double.POSITIVE_INFINITY;
                for (Domain d : l.domainsAround(ox, oz)) if (d.radius() > 0 && !d.isWild()) q = Math.min(q, d.distance(ox, oz) / d.radius());
                if (q < 0.55 || q > 0.7) continue;
                n++;
                if (EndZones.invertedDepth(l, ox * E, oz * E, R, EndZones.Sites.NONE, old) > 0) oldIn++;
                if (EndZones.invertedDepth(l, ox * E, oz * E, R, EndZones.Sites.NONE, now) > 0) nowIn++;
            }
        }
        assertTrue(n > 200, "too few samples in the rims: " + n);
        assertTrue(nowIn > 3 * Math.max(1, oldIn) && nowIn > 0.02 * n, "not commoner in living rims: " + nowIn + " now, " + oldIn + " before, of " + n);
        // still rare overall inside a domain: most of its land keeps its own biome
        assertTrue(nowIn < 0.25 * n, "too common in living rims: " + nowIn + " of " + n);
    }
    private static double median(java.util.List<Double> v) {
        java.util.List<Double> c = new java.util.ArrayList<>(v);
        java.util.Collections.sort(c);
        return c.get(c.size() / 2);
    }

    private static EndZones.Zone full(ClusterLattice l, double x, double z) {
        return EndZones.zone(l, x, z, R, EndZones.Sites.NONE, EndZones.Patches.DEFAULT, null, EndZones.Inverted.DEFAULT, EndZones.Fen.DEFAULT);
    }

    private static double depth(ClusterLattice l, double x, double z, EndZones.Zone which) {
        return EndZones.patchDepth(l, x, z, R, EndZones.Sites.NONE, EndZones.Patches.DEFAULT, EndZones.Inverted.DEFAULT, EndZones.Fen.DEFAULT, which);
    }

    /** w4 audit B1: the patch depth is positive in the patch, and 0 or less on the End Wastes and every other zone round it. */
    @Test
    void patchDepthIsPositiveExactlyInThePatch() {
        for (long seed = 0; seed < 4; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            Random r = new Random(seed * 13 + 7);
            int in = 0;
            for (int i = 0; i < 12000; i++) {
                double x = r.nextInt(240000) - 120000, z = r.nextInt(240000) - 120000;
                EndZones.Zone at = full(l, x, z);
                for (EndZones.Zone which : new EndZones.Zone[] {EndZones.Zone.OBSIDIAN, EndZones.Zone.MUSHROOM}) {
                    double d = depth(l, x, z, which);
                    if (at == which) {
                        assertTrue(d > 0, "seed " + seed + " (" + x + ", " + z + "): in " + which + " at depth " + d);
                        in++;
                    } else if (at != EndZones.Zone.SHELF && at != EndZones.Zone.DEEP)
                        assertTrue(d <= 0, "seed " + seed + " (" + x + ", " + z + "): " + at + " has " + which + " depth " + d);
                }
            }
            assertTrue(in > 100, "seed " + seed + ": only " + in + " patch columns");
        }
    }

    /** The depth is smooth across a patch's edge (no jump), and the cover share and fade rise with it without a step. */
    @Test
    void patchCoverFadesInFromTheEdge() {
        ClusterLattice l = new ClusterLattice(20261214L, S);
        Random r = new Random(3);
        int edges = 0;
        java.util.List<Double> grads = new java.util.ArrayList<>(), mushGrads = new java.util.ArrayList<>();
        for (int i = 0; i < 400000 && edges < 200; i++) {
            double x = r.nextInt(200000) - 100000, z = r.nextInt(200000) - 100000;
            EndZones.Zone at = full(l, x, z);
            if (at != EndZones.Zone.OBSIDIAN && at != EndZones.Zone.MUSHROOM) continue;
            if (full(l, x + 4, z) != EndZones.Zone.WASTES) continue;
            edges++;
            double a = depth(l, x, z, at), b = depth(l, x + 4, z, at);
            assertTrue(a > 0 && b <= 0, "an edge with depths " + a + ", " + b);
            assertTrue(a - b < 0.1, "the depth jumps " + (a - b) + " over 4 blocks at an edge");
            (at == EndZones.Zone.OBSIDIAN ? grads : mushGrads).add((a - b) / 4);
        }
        assertTrue(edges >= 50, "only " + edges + " patch edges found");
        // the default edgeRamp spans about 24 blocks at an Obsidian patch's median edge and 30 at a Duskcap's
        assertTrue(0.08 / median(grads) > 16, "obsidian.edgeRamp spans only " + 0.08 / median(grads) + " blocks");
        if (mushGrads.size() >= 10) assertTrue(0.025 / median(mushGrads) > 16, "mushroom.edgeRamp spans only " + 0.025 / median(mushGrads) + " blocks");
        double ramp = 0.04, spill = 0.03, share = 0.25, last = -1;
        for (double d = -0.05; d <= 0.06; d += 0.0005) {
            double c = EndZones.coverShare(d, ramp, spill, share);
            assertTrue(c >= last - 1e-9 && c <= 1, "cover " + c + " at depth " + d + " after " + last);
            assertTrue(c - Math.max(0, last) < 0.03, "cover steps at depth " + d);
            if (d < -spill) assertEquals(0, c, 1e-9);
            if (d > ramp) assertEquals(1, c, 1e-9);
            last = c;
            double f = EndZones.patchFade(d, ramp);
            assertTrue(f >= 0 && f <= 1 && (d > 0 || f == 0));
        }
        assertEquals(share, EndZones.coverShare(1e-12, ramp, spill, share), 1e-6);
        assertEquals(share, EndZones.coverShare(0, ramp, spill, share), 1e-6);
        assertEquals(1, EndZones.patchFade(0.1, 0), 1e-9);
    }

    /**
     * w4 audit B2: the Duskcap Forest reads as a place (mean straight run across a patch 110 blocks or more) and stays
     * rare (1% to 5% of the map; about 3% to 4.5% since the Dec 21 biome balance raised its cover to 0.07), the
     * Breath Fen's runs are well past its old 58 blocks (81 to 90 at the defaults), and End Wastes stay above 30% (Dec 21:
     * the Wastes trio is 40-50%, WastesShareTest).
     */
    @Test
    void duskcapAndFenAreBigEnoughToReadAsPlaces() {
        for (long seed : new long[] {20261214L, 1L, 2L, 3L}) {
            ClusterLattice l = new ClusterLattice(seed, S);
            int[] n = new int[EndZones.Zone.values().length];
            int total = 0;
            for (int x = -12000; x < 12000; x += 48)
                for (int z = -12000; z < 12000; z += 48) {
                    n[full(l, x, z).ordinal()]++;
                    total++;
                }
            double mush = n[EndZones.Zone.MUSHROOM.ordinal()] / (double) total, wastes = n[EndZones.Zone.WASTES.ordinal()] / (double) total;
            assertTrue(mush > 0.01 && mush < 0.05, "seed " + seed + ": Duskcap covers " + mush);
            assertTrue(wastes > 0.3, "seed " + seed + ": End Wastes cover " + wastes);
            double[] runs = runs(l);
            System.out.println("census seed " + seed + ": Duskcap " + mush + " of the map, End Wastes " + wastes + ", runs Duskcap " + runs[0] + " Fen " + runs[1]);
            assertTrue(runs[0] >= 110, "seed " + seed + ": Duskcap runs average " + runs[0]);
            assertTrue(runs[1] >= 75, "seed " + seed + ": Fen runs average " + runs[1]);
        }
    }

    /** Mean straight-line runs (blocks, sampled every 4 along rows) across Duskcap and Fen patches. */
    private static double[] runs(ClusterLattice l) {
        long[] sum = new long[2], count = new long[2];
        EndZones.Zone[] which = {EndZones.Zone.MUSHROOM, EndZones.Zone.FEN};
        for (int z = -12000; z < 12000; z += 384) {
            int[] run = new int[2];
            for (int x = -12000; x < 12000; x += 4) {
                EndZones.Zone at = full(l, x, z);
                for (int k = 0; k < 2; k++) {
                    if (at == which[k]) run[k] += 4;
                    else if (run[k] > 0) {
                        sum[k] += run[k];
                        count[k]++;
                        run[k] = 0;
                    }
                }
            }
        }
        return new double[] {sum[0] / (double) Math.max(1, count[0]), sum[1] / (double) Math.max(1, count[1])};
    }
}
