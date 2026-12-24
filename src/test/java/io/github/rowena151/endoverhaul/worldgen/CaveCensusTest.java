package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * How often the cave biomes turn up (Rowen, Dec 22: "way too rare"; until then the nearest of any kind lay 1,300 blocks
 * from land in the first domain, and nearly every cell's few tries missed the big islands; then "still to rare" at 210).
 * From a random spot of land in the first dragon's domain, the way in of the nearest cave of any kind should be about 100
 * blocks off, in sight of its landmark, each hollow a few hundred, and the Deep Breach and Heart Hollow the rarest. CAVE_CENSUS=half width in End blocks for a wider count.
 */
class CaveCensusTest {
    @Test
    void cavesAreMetOnAWalkThroughTheFirstDomain() {
        int half = Integer.parseInt(System.getenv().getOrDefault("CAVE_CENSUS", "2200"));
        Map<String, List<Double>> near = new HashMap<>();
        List<Double> any = new ArrayList<>();
        // one domain's Groves and Duskcap Forests may lie far from the spots, and its Lantern Hollows with them (420 to 800 blocks): judge many
        for (long seed : new long[] {20261214L, 4, 1, 77, 9001, -42, 123456789, 31337, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            CaveSites sites = CaveBiomeDensity.sites(l);
            Cluster c = l.nearestCluster(0, 0);
            int e = l.settings().endScale(), ox = c.centerX() * e, oz = c.centerZ() * e, margin = half + 1000;
            Map<String, List<CaveSites.Site>> all = new HashMap<>();
            for (int k = 0; k < sites.kinds().size(); k++) {
                CaveSites.Kind kind = sites.kinds().get(k);
                List<CaveSites.Site> found = new ArrayList<>();
                for (int i = Math.floorDiv(ox - margin, kind.cell()); i <= Math.floorDiv(ox + margin, kind.cell()); i++)
                    for (int j = Math.floorDiv(oz - margin, kind.cell()); j <= Math.floorDiv(oz + margin, kind.cell()); j++)
                        if (sites.site(k, i, j) != null) found.add(sites.site(k, i, j));
                all.put(kind.id(), found);
            }
            Random r = new Random(seed);
            for (int n = 0; n < 600; n++) {
                int x = ox - half + r.nextInt(2 * half), z = oz - half + r.nextInt(2 * half);
                if (ClusterIslandsDensity.height(l, x, z) <= 0) continue;
                double best = Double.MAX_VALUE;
                for (var kind : all.entrySet()) {
                    double d = kind.getValue().stream().mapToDouble(s -> Math.hypot(s.sx() - x, s.sz() - z)).min().orElse(margin);
                    near.computeIfAbsent(kind.getKey(), q -> new ArrayList<>()).add(d);
                    best = Math.min(best, d);
                }
                any.add(best);
            }
        }
        double nearest = median(any), breach = median(near.get(UnderConfig.BREACH.id()));
        System.out.println("CAVES median blocks to the nearest: any " + (int) nearest);
        near.forEach((id, d) -> System.out.println("CAVES " + id + " " + (int) median(d)));
        assertTrue(nearest > 60 && nearest < 170, "the nearest cave biome is " + nearest + " blocks off");
        for (CaveSites.Kind k : List.of(UnderConfig.GROTTO, UnderConfig.LANTERN, UnderConfig.CRYSTAL)) {
            double d = median(near.get(k.id()));
            assertTrue(d < 550, k.id() + " is " + d + " blocks off");
        }
        assertTrue(breach < 900, "a Deep Breach is " + breach + " blocks off");
        // a living domain needs no Heart, so none stands in this window: count them far out instead
        int hearts = 0, cells = 0;
        for (long seed : new long[] {20261214L, 1, 77}) {
            CaveSites sites = CaveBiomeDensity.sites(new ClusterLattice(seed, LatticeSettings.DEFAULT));
            int k = CaveBiomeDensity.kindIndex(sites, UnderConfig.HEART.id());
            for (int i = 0; i < 16; i++)
                for (int j = 0; j < 16; j++, cells++) if (sites.site(k, 80 + i, 40 + j) != null) hearts++;
        }
        System.out.println("CAVES heart hollows: " + hearts + " in " + cells + " cells");
        assertTrue(hearts > 0 && hearts < cells / 5, hearts + " Heart Hollows in " + cells + " cells");
    }

    private static double median(List<Double> d) {
        return d.stream().sorted().skip(d.size() / 2).findFirst().orElseThrow();
    }
}
