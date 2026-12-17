package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.structure.FirstVillageStructure;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;

/**
 * Where the First live, for the biome layer (the First Margin round them): every chunk the First village's spread
 * placement would try (spacing, separation and salt as its structure set) that also passes the village's pure checks
 * (out in the Wastes clear of every domain, away from Lattice Gates, on land). The ground checks the structure makes
 * afterwards are not repeated, so now and then a Margin rings a site the village turned down. Pure on the seed:
 * thread safe, cached per spread region.
 */
public final class FirstSites {
    private FirstSites() {}

    /** As data/endoverhaul/worldgen/structure_set/first_village.json. */
    static final int SPACING = 16, SEPARATION = 6, SALT = 31415927;

    private record Key(long seed, int i, int j) {}

    /** A region's site as {x, z} in End blocks, or {@link #NONE}. */
    private static final ConcurrentHashMap<Key, int[]> REGIONS = new ConcurrentHashMap<>();
    private static final int[] NONE = new int[0];

    /** The biome layer's {@link EndZones.Sites} for this lattice. */
    public static EndZones.Sites of(ClusterLattice l) {
        return (x, z, reach) -> nearest(l, x, z, reach);
    }

    /** End-block distance from (x, z) to the nearest First site within {@code reach}, or infinity. */
    public static double nearest(ClusterLattice l, double x, double z, double reach) {
        int span = SPACING * 16;
        int i0 = Math.floorDiv((int) Math.floor(x - reach), span), i1 = Math.floorDiv((int) Math.floor(x + reach), span);
        int j0 = Math.floorDiv((int) Math.floor(z - reach), span), j1 = Math.floorDiv((int) Math.floor(z + reach), span);
        double best = Double.POSITIVE_INFINITY;
        for (int i = i0; i <= i1; i++)
            for (int j = j0; j <= j1; j++) {
                int[] s = site(l, i, j);
                if (s.length == 0) continue;
                double d = Math.hypot(s[0] - x, s[1] - z);
                if (d < best) best = d;
            }
        return best <= reach ? best : Double.POSITIVE_INFINITY;
    }

    /** The site of spread region (i, j), as {x, z}, or an empty array. */
    public static int[] site(ClusterLattice l, int i, int j) {
        if (REGIONS.size() > 16384) REGIONS.clear();
        return REGIONS.computeIfAbsent(new Key(l.seed(), i, j), k -> find(l, k.i(), k.j()));
    }

    private static int[] find(ClusterLattice l, int i, int j) {
        // As RandomSpreadStructurePlacement.getPotentialStructureChunk (linear spread).
        WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
        r.setLargeFeatureWithSalt(l.seed(), i, j, SALT);
        int cx = i * SPACING + r.nextInt(SPACING - SEPARATION), cz = j * SPACING + r.nextInt(SPACING - SEPARATION);
        int x = (cx << 4) + 8, z = (cz << 4) + 8;
        if (!FirstVillageStructure.inWastes(l, x, z, EndOverhaulConfig.villageClearance())) return NONE;
        if (!EndLattice.gates(l.seed()).near(x, z, 96).isEmpty()) return NONE;
        if (ClusterIslandsDensity.height(l, x, z) <= 0) return NONE;
        return new int[] {x, z};
    }
}
