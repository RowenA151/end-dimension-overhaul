package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** The Breath Fen's placement (docs/20): noise patches anywhere, most dead, a few inside domains, laid only over what they may take. */
class BreathFenZonesTest {
    private static final LatticeSettings S = LatticeSettings.DEFAULT;
    private static final EndZones.Rules R = EndZones.Rules.DEFAULT;
    private static final int E = S.endScale();
    private static final EndZones.Fen F = EndZones.Fen.DEFAULT;
    private static final EndZones.Inverted I = EndZones.Inverted.DEFAULT;

    private static EndZones.Zone zone(ClusterLattice l, double ox, double oz, EndZones.Fen fen) {
        return EndZones.zone(l, ox * E, oz * E, R, EndZones.Sites.NONE, EndZones.Patches.DEFAULT, null, I, fen);
    }

    @Test
    void fenPatchesAreRareMostlyDeadAndOnlyOverZonesTheyMayTake() {
        for (long seed = 0; seed < 6; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            Random r = new Random(seed * 31 + 7);
            int[] n = new int[EndZones.Zone.values().length];
            int fenIn = 0, fenOut = 0;
            for (int i = 0; i < 20000; i++) {
                double ox = r.nextInt(60000) - 30000, oz = r.nextInt(60000) - 30000;
                EndZones.Zone z = zone(l, ox, oz, F), bare = zone(l, ox, oz, EndZones.Fen.NONE);
                n[z.ordinal()]++;
                if (z == EndZones.Zone.FEN) {
                    assertTrue(bare == EndZones.Zone.WASTES || bare == EndZones.Zone.SHELF || bare == EndZones.Zone.DEEP || bare == EndZones.Zone.OBSIDIAN
                            || bare == EndZones.Zone.MUSHROOM, "seed " + seed + ": a Fen over " + bare);
                    assertTrue(EndZones.fenDepth(l, ox * E, oz * E, R, EndZones.Sites.NONE, I, F) > 0, "the zone and the hollows' depth disagree");
                    if (EndZones.pastAnyEdge(l, ox, oz) < 0) fenIn++;
                    else fenOut++;
                } else {
                    assertEquals(bare, z, "seed " + seed + ": the Fen changed a zone it does not take");
                    assertTrue(EndZones.fenDepth(l, ox * E, oz * E, R, EndZones.Sites.NONE, I, F) <= 0, "hollows outside the Fen zone");
                }
            }
            int fen = n[EndZones.Zone.FEN.ordinal()];
            assertTrue(fen > 0 && fen < 20000 * 0.1, "seed " + seed + ": the Fen is not patches: " + java.util.Arrays.toString(n));
            assertTrue(fen < n[EndZones.Zone.WASTES.ordinal()] / 4, "seed " + seed + ": End Wastes must stay dominant " + java.util.Arrays.toString(n));
            assertTrue(fenOut > fenIn, "seed " + seed + ": most fens should lie out past every domain (dead): " + fenIn + " in, " + fenOut + " out");
        }
    }

    @Test
    void someFensLieInsideDomainsWhereTheyAreAlive() {
        for (long seed = 0; seed < 4; seed++) {
            ClusterLattice l = new ClusterLattice(seed, S);
            int alive = 0;
            Random r = new Random(seed + 101);
            for (int i = 0; i < 40000 && alive == 0; i++) {
                Cluster c = l.cluster(r.nextInt(5) - 2, r.nextInt(5) - 2);
                double a = r.nextDouble() * Math.PI * 2, f = r.nextDouble() * 0.9;
                double ox = c.centerX() + Math.cos(a) * c.domainRadius() * f, oz = c.centerZ() + Math.sin(a) * c.domainRadius() * f;
                if (zone(l, ox, oz, F) == EndZones.Zone.FEN && EndZones.potential(l, ox, oz, R.shape()) >= 0.2) alive++;
            }
            assertTrue(alive > 0, "seed " + seed + ": no alive fen inside a domain");
        }
    }

    @Test
    void noFenInTheEyriesClearingOrWithNoneConfigured() {
        ClusterLattice l = new ClusterLattice(5, S);
        Random r = new Random(9);
        for (int i = 0; i < 4000; i++) {
            Cluster c = l.cluster(r.nextInt(7) - 3, r.nextInt(7) - 3);
            double a = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * R.eyrieClear();
            double x = c.centerX() * E + Math.cos(a) * d, z = c.centerZ() * E + Math.sin(a) * d;
            assertTrue(EndZones.fenDepth(l, x, z, R, EndZones.Sites.NONE, I, F) <= 0, "a fen hollow in the Eyrie's clearing");
            double x2 = r.nextInt(400000) - 200000, z2 = r.nextInt(400000) - 200000;
            assertNotEquals(EndZones.Zone.FEN, EndZones.zone(l, x2, z2, R, EndZones.Sites.NONE, EndZones.Patches.DEFAULT, null, I, EndZones.Fen.NONE));
        }
    }

    /** The fen's depth is smooth across a patch, so its hollows never step more than a block between neighbours. */
    @Test
    void fenDepthIsSmooth() {
        ClusterLattice l = new ClusterLattice(2, S);
        io.github.rowena151.endoverhaul.terrain.BreathFen.Settings s = io.github.rowena151.endoverhaul.terrain.BreathFen.Settings.DEFAULT;
        int found = 0, steep = 0, pairs = 0;
        Random r = new Random(3);
        for (int i = 0; i < 200000 && found < 40; i++) {
            double x = r.nextInt(200000) - 100000, z = r.nextInt(200000) - 100000;
            if (EndZones.fenDepth(l, x, z, R, EndZones.Sites.NONE, I, F) <= 0.01) continue;
            found++;
            for (int k = -40; k < 40; k++) {
                double a = io.github.rowena151.endoverhaul.terrain.BreathFen.hollow(s, EndZones.fenDepth(l, x + k, z, R, EndZones.Sites.NONE, I, F), 80, 80, 1, 0.5);
                double b = io.github.rowena151.endoverhaul.terrain.BreathFen.hollow(s, EndZones.fenDepth(l, x + k + 1, z, R, EndZones.Sites.NONE, I, F), 80, 80, 1, 0.5);
                pairs++;
                if (Math.abs(io.github.rowena151.endoverhaul.terrain.BreathFen.blocks(a) - io.github.rowena151.endoverhaul.terrain.BreathFen.blocks(b)) > 1) steep++;
            }
        }
        assertTrue(found >= 20, "only " + found + " fen spots found");
        assertTrue(steep <= pairs * 0.01, steep + " of " + pairs + " neighbouring columns step more than a block");
    }
}
