package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import java.util.EnumSet;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The Void Kelp Forest's tall kelp may lean over a neighbour chunk that is not decorated yet ({@link KelpCrownFeature}).
 * What that chunk then does with its ground must look past the kelp overhead: here is how.
 */
public final class KelpOver {
    private KelpOver() {}

    /** Whether {@code s} is part of a kelp, never ground to be shaped. */
    public static boolean is(BlockState s) {
        return s.is(ModWorldgen.TENDRIL_MAT.get()) || s.is(ModWorldgen.VOID_TENDRIL.get());
    }

    /** Brings a chunk's world-gen heightmaps up to its changed ground, with no kelp counted as ground. */
    public static void prime(ChunkAccess chunk) {
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG));
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (Heightmap.Types type : new Heightmap.Types[] {Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG}) {
            Heightmap map = chunk.getOrCreateHeightmapUnprimed(type);
            for (int x = 0; x < 16; x++)
                for (int z = 0; z < 16; z++)
                    for (int y = map.getFirstAvailable(x, z) - 1; y >= chunk.getMinBuildHeight() && is(chunk.getBlockState(p.set(x0 + x, y, z0 + z))); y = map.getFirstAvailable(x, z) - 1)
                        map.update(x, y, z, Blocks.AIR.defaultBlockState()); // on down to the next block
        }
    }
}
