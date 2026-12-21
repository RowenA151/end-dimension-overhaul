package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.terrain.Ribbons;
import io.github.rowena151.endoverhaul.worldgen.FirstSites;
import org.junit.jupiter.api.Test;

/**
 * Biome balance (Rowen, Dec 20): the plain "Wastes" (End Wastes, Obsidian Wastes and the Ribbons) together are 40-50% of
 * the End, and End Wastes stay the commonest single biome. Over four seeds the trio's mean lands in 40-50%; any one seed
 * may stray a little (how many domains a 32,000-block square holds varies).
 */
class WastesShareTest {
    @Test
    void wastesTrioIsFortyToFiftyPercent() {
        long[] seeds = {20261214L, 1L, 2L, 3L};
        double sum = 0;
        for (long seed : seeds) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            Ribbons rb = Ribbons.of(seed, Ribbons.Settings.DEFAULT);
            EndZones.Sites sites = (x, z, r) -> FirstSites.nearest(l, x, z, r);
            long[] n = new long[EndZones.Zone.values().length];
            long total = 0;
            for (int x = -16000; x < 16000; x += 96)
                for (int z = -16000; z < 16000; z += 96) {
                    n[EndZones.zone(l, x, z, EndZones.Rules.DEFAULT, sites, EndZones.Patches.DEFAULT, rb, EndZones.Inverted.DEFAULT, EndZones.Fen.DEFAULT).ordinal()]++;
                    total++;
                }
            double trio = (n[EndZones.Zone.WASTES.ordinal()] + n[EndZones.Zone.OBSIDIAN.ordinal()] + n[EndZones.Zone.RIBBON.ordinal()]) / (double) total;
            System.out.println("wastes trio seed " + seed + ": " + trio);
            assertTrue(trio > 0.37 && trio < 0.53, "seed " + seed + ": the Wastes trio covers " + trio);
            for (EndZones.Zone z : EndZones.Zone.values())
                if (z != EndZones.Zone.WASTES) assertTrue(n[z.ordinal()] < n[EndZones.Zone.WASTES.ordinal()], "seed " + seed + ": " + z + " outnumbers End Wastes");
            sum += trio;
        }
        double mean = sum / seeds.length;
        assertTrue(mean >= 0.40 && mean <= 0.50, "the Wastes trio's mean share is " + mean);
    }
}
