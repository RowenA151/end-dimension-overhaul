package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.terrain.Ribbons;
import io.github.rowena151.endoverhaul.worldgen.FirstSites;
import org.junit.jupiter.api.Test;

/**
 * Biome balance (Rowen, Dec 20): the plain "Wastes" (End Wastes, Obsidian Wastes and the Ribbons) together are 40-50% of
 * the End, and End Wastes stay the commonest single biome. Sampled as the smoke test does (random columns over
 * ±200,000 End blocks, the quart's middle), over several seeds: the trio's mean lands in 40-50%, any one seed a little
 * either side. Every other biome turns up, inside the domains and out past them alike (Dec 21: biomes anywhere). The
 * Inverted Shelf is left out as the running biome source leaves it out of the surface zones ({@code EndBiomes.zone}):
 * it is the band under other biomes' islands.
 */
class WastesShareTest {
    static final int SPAN = 200_000, SAMPLES = 12_000;

    @Test
    void wastesTrioIsFortyToFiftyPercent() {
        long[] seeds = {20261214L, 1L, 2L, 3L, 77L};
        double sum = 0;
        for (long seed : seeds) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            Ribbons rb = Ribbons.of(seed, Ribbons.Settings.DEFAULT);
            EndZones.Sites sites = (x, z, r) -> FirstSites.nearest(l, x, z, r);
            int e = l.settings().endScale();
            long[] n = new long[EndZones.Zone.values().length], in = new long[n.length];
            long total = 0, inside = 0;
            java.util.Random rnd = new java.util.Random(seed * 31 + 3);
            for (int i = 0; i < SAMPLES; i++) {
                int x = rnd.nextInt(2 * SPAN) - SPAN, z = rnd.nextInt(2 * SPAN) - SPAN;
                double qx = (x & ~3) + 2, qz = (z & ~3) + 2;
                EndZones.Zone zone = EndZones.zone(l, qx, qz, EndZones.Rules.DEFAULT, sites, EndZones.Patches.DEFAULT, rb, EndZones.Inverted.NONE,
                        EndZones.Fen.DEFAULT);
                n[zone.ordinal()]++;
                total++;
                if (l.domainAt(qx / e, qz / e).isPresent()) {
                    in[zone.ordinal()]++;
                    inside++;
                }
            }
            double trio = (n[EndZones.Zone.WASTES.ordinal()] + n[EndZones.Zone.OBSIDIAN.ordinal()] + n[EndZones.Zone.RIBBON.ordinal()]) / (double) total;
            StringBuilder sb = new StringBuilder();
            for (EndZones.Zone z : EndZones.Zone.values())
                sb.append(String.format(" %s %.3f (in domains %.3f)", z, n[z.ordinal()] / (double) total, in[z.ordinal()] / (double) Math.max(1, inside)));
            System.out.println("wastes trio seed " + seed + ": " + trio + ";" + sb);
            assertTrue(trio > 0.38 && trio < 0.52, "seed " + seed + ": the Wastes trio covers " + trio);
            for (EndZones.Zone z : EndZones.Zone.values()) {
                if (z != EndZones.Zone.WASTES) assertTrue(n[z.ordinal()] < n[EndZones.Zone.WASTES.ordinal()], "seed " + seed + ": " + z + " outnumbers End Wastes");
                if (z != EndZones.Zone.INVERTED) assertTrue(n[z.ordinal()] > 0, "seed " + seed + ": " + z + " never turns up");
            }
            sum += trio;
        }
        double mean = sum / seeds.length;
        System.out.println("wastes trio mean: " + mean);
        assertTrue(mean >= 0.40 && mean <= 0.50, "the Wastes trio's mean share is " + mean);
    }
}
