package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A small standalone void-tear pool on an island's flat top (T11): the Tear Frogs' and Tear Cubes' pools outside the
 * deep Wastes, whose crater pools ({@link RoughWastesFeature}) were until now the only void tears on the surface, so
 * violet (Grove) and pale (Wastes) frogs never found a pool to spawn at. One roll per chunk from the seed
 * ({@code tearPond.poolChanceGrove}, {@code poolChanceWastes}); none in the deep Wastes, the Eyrie's nest or the Spire, nor in
 * a chunk any structure reaches.
 * A round bowl {@code tearPond.poolDepth} deep at its middle, its surface level with the lowest block of its rim, so it
 * cannot spill. Reads and writes only its own chunk, so it is safe on any world-gen thread.
 */
public class TearPoolFeature extends Feature<NoneFeatureConfiguration> {
    /** Pools made so far, by zone ordinal (the smoke test logs them). */
    public static final java.util.concurrent.atomic.AtomicIntegerArray STATS = new java.util.concurrent.atomic.AtomicIntegerArray(EndZones.Zone.values().length);
    public TearPoolFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** The chance of a pool in a chunk of {@code zone}: none in the deep Wastes, which have their craters. */
    public static double chance(EndZones.Zone zone) {
        return switch (zone) {
            case GROVE -> EndOverhaulConfig.tearPoolChanceGrove();
            case MARGIN, WASTES, SHELF, OBSIDIAN, MUSHROOM, INVERTED -> EndOverhaulConfig.tearPoolChanceWastes();
            case DEEP, RIBBON -> 0.0;
            case FEN -> 0.0; // the Breath Fen sets its own pools, over Fen Silt (docs/20)
        };
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        int cx = ctx.origin().getX() >> 4, cz = ctx.origin().getZ() >> 4;
        long seed = level.getSeed();
        ClusterLattice l = EndLattice.forSeed(seed);
        EndZones.Zone zone = io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, cx * 16 + 8.5, cz * 16 + 8.5);
        if (io.github.rowena151.endoverhaul.city.CityState.roll(seed, cx, 1, cz, 29) >= chance(zone)) return false;
        // Pools come in the lakes step, before structures: one in a chunk a structure reaches (an End City, a village,
        // a gate) would sit in its floor or under its walls, and a Domain City must stand whole. Its own chunk only.
        if (level.getChunk(cx, cz).hasAnyStructureReferences()) return false;
        RandomSource r = RandomSource.create(seed ^ (cx * 668265263L + cz * 374761393L) ^ 0x5DEECE66DL);
        for (int t = 0; t < 4; t++) {
            int x = (cx << 4) + 4 + r.nextInt(8), z = (cz << 4) + 4 + r.nextInt(8);
            if (!EyrieGen.clear(seed, x, z)) continue;
            if (pool(level, new BlockPos(x, 0, z), 2 + r.nextInt(2), EndOverhaulConfig.tearPoolDepth(), Heightmap.Types.WORLD_SURFACE_WG)) {
                STATS.incrementAndGet(zone.ordinal());
                return true;
            }
        }
        return false;
    }

    private static boolean solid(BlockState s) {
        return !s.isAir() && s.getFluidState().isEmpty() && s.isSolid();
    }

    /** Light cover on top of the ground (flowers, carpets, chorus litter) that a pool may take away. */
    private static boolean cover(BlockState s) {
        return s.isAir() || s.canBeReplaced() || !s.isSolid() && s.getFluidState().isEmpty() && !s.is(Blocks.CHORUS_PLANT) && !s.is(Blocks.CHORUS_FLOWER);
    }

    /**
     * A pool of {@code radius} round column {@code centre} (its x and z), at most {@code depth} deep. The bowl and its
     * one-block rim must be flat solid ground (within a block) with solid ground under the whole bowl; the ground is found
     * by {@code heights} (the world-gen heightmap in world gen). Public for tests.
     */
    public static boolean pool(WorldGenLevel level, BlockPos centre, int radius, int depth, Heightmap.Types heights) {
        int n = 2 * radius + 3;
        int[][] top = new int[n][n];
        int rimLow = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, lo = Integer.MAX_VALUE;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -radius - 1; dx <= radius + 1; dx++)
            for (int dz = -radius - 1; dz <= radius + 1; dz++) {
                int x = centre.getX() + dx, z = centre.getZ() + dz;
                int y = level.getHeight(heights, x, z) - 1;
                // Down through light cover to the ground.
                while (y > level.getMinBuildHeight() + depth + 2 && !solid(level.getBlockState(p.set(x, y, z))) && cover(level.getBlockState(p))
                        && level.getBlockState(p).getFluidState().isEmpty()) y--;
                if (!solid(level.getBlockState(p.set(x, y, z)))) return false;
                top[dx + radius + 1][dz + radius + 1] = y;
                hi = Math.max(hi, y);
                lo = Math.min(lo, y);
                if (dx * dx + dz * dz > radius * radius) rimLow = Math.min(rimLow, y);
            }
        if (hi - lo > 1 || rimLow == Integer.MAX_VALUE) return false;
        int surface = rimLow;
        // Plan: the bowl's floor and the rim beside every tear block must be solid.
        for (int dx = -radius - 1; dx <= radius + 1; dx++)
            for (int dz = -radius - 1; dz <= radius + 1; dz++) {
                int x = centre.getX() + dx, z = centre.getZ() + dz;
                int cut = cut(dx, dz, radius, depth);
                if (cut > 0) {
                    for (int y = surface - cut; y >= surface - cut - 1; y--) if (!solid(level.getBlockState(p.set(x, y, z)))) return false;
                } else {
                    for (int y = surface - depth; y <= surface; y++) if (!solid(level.getBlockState(p.set(x, y, z)))) return false;
                }
            }
        BlockState tears = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++) {
                int cut = cut(dx, dz, radius, depth);
                if (cut <= 0) continue;
                int x = centre.getX() + dx, z = centre.getZ() + dz;
                int t = top[dx + radius + 1][dz + radius + 1];
                for (int y = Math.max(t + 2, surface + 2); y > surface; y--)
                    if (!level.getBlockState(p.set(x, y, z)).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                for (int y = surface; y > surface - cut; y--) level.setBlock(p.set(x, y, z), tears, 2);
            }
        // Later features find the ground by the world-gen heightmaps: bring them to the pool.
        if (level.getChunk(centre.getX() >> 4, centre.getZ() >> 4) instanceof net.minecraft.world.level.chunk.ProtoChunk chunk)
            Heightmap.primeHeightmaps(chunk, java.util.EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG));
        return true;
    }

    /** How many blocks of tears column (dx, dz) holds: {@code depth} in the middle, 1 at the edge, 0 outside. */
    static int cut(int dx, int dz, int radius, int depth) {
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d > radius - 0.5) return 0;
        return Math.max(1, (int) Math.round(depth * (1 - d / (radius + 0.5)) + 0.4));
    }
}
