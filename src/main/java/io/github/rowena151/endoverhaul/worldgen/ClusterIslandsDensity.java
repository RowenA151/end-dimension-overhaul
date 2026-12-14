package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Replaces vanilla's {@code minecraft:end_islands}: the End's 2D island field, driven by the cluster lattice.
 * Each cluster puts its Eyrie at 8 × its stronghold and a satellite island at 8 × each satellite; small debris
 * islands are dense inside a domain and sparse in the Wastes. There is no island at (0, 0).
 *
 * <p>Output uses vanilla's scale ((height - 8) / 128, height clamped to [-100, 80]) so the vanilla End noise
 * router, surface and biome thresholds work unchanged. Thread safe; reads only the immutable lattice and noise.
 */
public final class ClusterIslandsDensity implements DensityFunction.SimpleFunction {
    public static final ClusterIslandsDensity INSTANCE = new ClusterIslandsDensity();
    public static final MapCodec<ClusterIslandsDensity> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<ClusterIslandsDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private static final double VOID = (-100.0 - 8.0) / 128.0;
    private static final ConcurrentHashMap<Long, SimplexNoise> NOISE = new ConcurrentHashMap<>();

    private ClusterIslandsDensity() {}

    private static SimplexNoise noise(long seed) {
        return NOISE.computeIfAbsent(seed, s -> {
            RandomSource r = new LegacyRandomSource(s ^ 0x3E5A1C0D9B7F2468L);
            return new SimplexNoise(r);
        });
    }

    @Override
    public double compute(FunctionContext ctx) {
        if (!EndLattice.hasActive()) return VOID;
        return (height(EndLattice.active(), ctx.blockX(), ctx.blockZ()) - 8.0) / 128.0;
    }

    /** Island height value at End block (x, z), in vanilla's units: positive is land, 80 is a full plateau. */
    public static float height(ClusterLattice lattice, int x, int z) {
        return height(lattice, x, z, EndOverhaulConfig.eyrieRadius(), EndOverhaulConfig.satelliteIslandRadius(),
                EndOverhaulConfig.domainDebrisChance(), EndOverhaulConfig.wastesDebrisChance());
    }

    /** {@link #height(ClusterLattice, int, int)} with explicit terrain numbers, for tests and previews. */
    public static float height(ClusterLattice lattice, int x, int z, double eyrieR, double satR, double domainChance,
            double wastesChance) {
        double scale = lattice.settings().endScale();
        double owX = x / scale, owZ = z / scale;
        Cluster c = lattice.nearestCluster(owX, owZ);
        SimplexNoise n = noise(lattice.seed());

        double edge = 1 + 0.22 * n.getValue(x / 96.0, z / 96.0) + 0.08 * n.getValue(x / 23.0, z / 23.0);
        float f = -100f;
        double dx = x - c.centerX() * scale, dz = z - c.centerZ() * scale;
        double dEyrie = Math.sqrt(dx * dx + dz * dz);
        f = Math.max(f, island(dEyrie / edge, eyrieR));

        for (Satellite s : c.satellites()) {
            double sx = x - s.x() * scale, sz = z - s.z() * scale;
            double d = Math.sqrt(sx * sx + sz * sz);
            if (d < satR * 2) f = Math.max(f, island(d / edge, satR));
        }
        if (f >= 80f) return f;

        // Debris: vanilla's small-island shapes, scattered by a per-cell chance that is higher in a domain.
        boolean inDomain = c.inDomain(owX, owZ);
        double threshold = inDomain ? domainChance : wastesChance;
        double clearR = eyrieR + 96;
        int ux = Math.floorDiv(x, 8), uz = Math.floorDiv(z, 8);
        int i = Math.floorDiv(ux, 2), j = Math.floorDiv(uz, 2);
        int k = Math.floorMod(ux, 2), l = Math.floorMod(uz, 2);
        for (int a = -12; a <= 12; a++) {
            for (int b = -12; b <= 12; b++) {
                long ci = i + a, cj = j + b;
                if (chance(lattice.seed(), ci, cj) < threshold) {
                    double cx = ci * 16.0 - c.centerX() * scale, cz = cj * 16.0 - c.centerZ() * scale;
                    if (cx * cx + cz * cz < clearR * clearR) continue;
                    float size = (Math.abs((float) ci) * 3439.0F + Math.abs((float) cj) * 147.0F) % 13.0F + 9.0F;
                    float px = k - a * 2, pz = l - b * 2;
                    float h = Mth.clamp(100.0F - Mth.sqrt(px * px + pz * pz) * size, -100.0F, 80.0F);
                    if (h > f) f = h;
                }
            }
        }
        return f;
    }

    /** A uniform value in [0, 1) per 16-block debris cell. */
    private static double chance(long seed, long ci, long cj) {
        long h = seed ^ 0x7F4A7C15D1B54A33L;
        h = mix(h + ci * 0x9E3779B97F4A7C15L);
        h = mix(h + cj * 0xC2B2AE3D27D4EB4FL);
        return (h >>> 11) * 0x1.0p-53;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** Vanilla main-island profile stretched to radius {@code r}: 80 plateau, zero at r, -100 beyond. */
    private static float island(double d, double r) {
        return (float) Mth.clamp(100.0 - d * 100.0 / r, -100.0, 80.0);
    }

    @Override
    public double minValue() {
        return VOID;
    }

    @Override
    public double maxValue() {
        return (80.0 - 8.0) / 128.0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
