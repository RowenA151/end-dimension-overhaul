package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;

/**
 * Finds the nearest island well inside a biome zone (the smoke test and the screenshot tour use it): rings outward
 * from a point, every {@code 96} blocks round each, the first spot whose zone is the one asked for 24 blocks round it
 * too and whose ground is a real island (in an Obsidian or Duskcap patch, past its edge ramp, where the cover is full).
 * Pure world-gen maths; reads no level.
 */
public final class PatchSearch {
    private PatchSearch() {}

    /** End (x, z) of the nearest such spot within {@code maxRadius} End blocks, or null. */
    public static int[] nearest(ClusterLattice l, double x0, double z0, EndZones.Zone zone, int maxRadius, int minIsland) {
        return nearest(l, x0, z0, zone, maxRadius, minIsland, null);
    }

    /** {@link #nearest} with a filter on the spot (End x, z). */
    public static int[] nearest(ClusterLattice l, double x0, double z0, EndZones.Zone zone, int maxRadius, int minIsland,
            java.util.function.BiPredicate<Integer, Integer> also) {
        for (int r = 0; r <= maxRadius; r += 128) {
            int n = Math.max(1, (int) (2 * Math.PI * r / 96));
            for (int k = 0; k < n; k++) {
                double a = k * 2 * Math.PI / n;
                int x = (int) Math.round(x0 + Math.cos(a) * r), z = (int) Math.round(z0 + Math.sin(a) * r);
                if (!in(l, x, z, zone)) continue;
                if (ClusterIslandsDensity.height(l, x, z) < minIsland) continue;
                boolean inner = true;
                for (int dx = -24; dx <= 24 && inner; dx += 48)
                    for (int dz = -24; dz <= 24 && inner; dz += 48) inner = in(l, x + dx, z + dz, zone);
                if (!inner || (also != null && !also.test(x, z))) continue;
                // An Obsidian or Duskcap patch fades in over its edge ramp (w4 B): only a spot past it grows the full cover.
                if ((zone == EndZones.Zone.OBSIDIAN || zone == EndZones.Zone.MUSHROOM) && EndBiomes.patchDepth(l, x, z, zone)
                        < (zone == EndZones.Zone.OBSIDIAN ? EndOverhaulConfig.obsidianEdgeRamp() : EndOverhaulConfig.mushroomEdgeRamp())) continue;
                return new int[] {x, z};
            }
        }
        return null;
    }

    /**
     * Whether End (x, z) is in {@code zone}. The Inverted Shelf takes no surface since the change plan of 2026-12-20 (it is a
     * vertical biome under other biomes' islands): for it, whether its hanging range's placement holds the column.
     */
    private static boolean in(ClusterLattice l, int x, int z, EndZones.Zone zone) {
        return zone == EndZones.Zone.INVERTED ? EndBiomes.invertedDepth(l, x, z) > 0 : EndBiomes.zone(l, x, z) == zone;
    }
}
