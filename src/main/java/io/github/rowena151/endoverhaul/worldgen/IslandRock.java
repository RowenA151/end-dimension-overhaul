package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;

/**
 * The uncarved island's true underside and top, for plans made before any chunk: the same sum as the density function
 * {@code endoverhaul:end/island_solid}, with the End's 3D noise seeded as the game seeds it (its settings use the legacy
 * random source). {@code CaveSitesSmoke} checks it against the running world's own function. Pure and thread safe.
 */
public final class IslandRock {
    /** The noise cell's width and height: terrain is exact at these corners and interpolated between them. */
    public static final int WIDE = 8, HIGH = 4;
    /** A height inside the rock of any island big enough to hold a room, and the heights the search stops at. */
    private static final int CORE = 36, LOWEST = 0, HIGHEST = 120;

    private final ClusterLattice lattice;
    private final BlendedNoise noise;

    public IslandRock(ClusterLattice lattice) {
        this.lattice = lattice;
        this.noise = new BlendedNoise(new LegacyRandomSource(lattice.seed()), 0.25, 0.25, 80.0, 160.0, 4.0); // minecraft:end/base_3d_noise
    }

    /** The density at (x, y, z), positive in rock. */
    public double density(int x, int y, int z) {
        return density((ClusterIslandsDensity.height(lattice, x, z) - 8.0) / 128.0, x, y, z);
    }

    private double density(double island, int x, int y, int z) {
        double low = Math.max(0, Math.min(1, (y - 4) / 28.0)), high = 1 - Math.max(0, Math.min(1, (y - 56) / 256.0));
        double n = noise.compute(new DensityFunction.SinglePointContext(x, y, z));
        return -0.234375 + low * (0.234375 - 23.4375 + high * (23.4375 + island + n));
    }

    /** The island's {underside, top} y in column (x, z) (exact at a cell's corner, close elsewhere), or null where its core is open. */
    public double[] span(int x, int z) {
        double island = (ClusterIslandsDensity.height(lattice, x, z) - 8.0) / 128.0, core = density(island, x, CORE, z);
        if (core <= 0) return null;
        return new double[] {edge(island, x, z, core, -HIGH), edge(island, x, z, core, HIGH)};
    }

    private double edge(double island, int x, int z, double from, int step) {
        for (int y = CORE; y > LOWEST && y < HIGHEST; y += step) {
            double next = density(island, x, y + step, z);
            if (next <= 0) return y + step * from / (from - next);
            from = next;
        }
        return step < 0 ? LOWEST : HIGHEST;
    }
}
