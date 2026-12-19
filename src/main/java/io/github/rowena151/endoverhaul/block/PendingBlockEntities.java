package io.github.rowena151.endoverhaul.block;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * A chunk loaded at the edge of the loaded area (full, but not yet ticking) still holds the block entities world gen
 * gave it as saved data: they become real only when the chunk first ticks. A block changed in such a chunk before then
 * (a crumbling Chain Post, a wall banner a decaying city's wall dropped) leaves its saved block entity behind under the
 * new block, and the chunk logs "Tried to load a block entity ... but failed" when it next loads or saves. Making them
 * real first, as the chunk's first tick would, lets the block change take its block entity with it.
 */
public final class PendingBlockEntities {
    private PendingBlockEntities() {}

    /** Makes real the saved block entities of the loaded chunks at and around {@code center} (shape updates reach a block over the edge). */
    public static void settle(ServerLevel level, ChunkPos center) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(center.x + dx, center.z + dz);
                if (chunk == null) continue;
                // getBlockEntitiesPos is a fresh set of the live and the still-saved ones; a lookup makes a saved one real.
                for (BlockPos p : List.copyOf(chunk.getBlockEntitiesPos())) chunk.getBlockEntity(p);
            }
    }

    public static void settle(ServerLevel level, BlockPos at) {
        settle(level, new ChunkPos(at));
    }
}
