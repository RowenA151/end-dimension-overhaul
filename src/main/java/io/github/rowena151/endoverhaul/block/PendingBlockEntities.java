package io.github.rowena151.endoverhaul.block;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * A chunk loaded at the edge of the loaded area (full, but not yet ticking) still holds the block entities world gen
 * gave it as saved data, some beside a live copy (a template's banner): the chunk's first tick makes the saved ones real
 * and drops the rest. A block changed in such a chunk before then (a crumbling Chain Post, a wall banner a decaying
 * city's wall dropped) leaves its saved block entity behind under the new block, and the chunk logs "Tried to load a
 * block entity ... but failed" when it next saves or loads. {@link #settle} does what that first tick would, first.
 */
public final class PendingBlockEntities {
    private PendingBlockEntities() {}

    /** Settles the saved block entities of the loaded chunks at and around {@code center} (shape updates reach a block over the edge). */
    public static void settle(ServerLevel level, ChunkPos center) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(center.x + dx, center.z + dz);
                if (chunk == null) continue;
                Map<BlockPos, CompoundTag> pending = ((io.github.rowena151.endoverhaul.mixin.ChunkAccessPendingAccessor) chunk).endoverhaul$pendingBlockEntities();
                if (pending.isEmpty()) continue;
                for (BlockPos p : List.copyOf(pending.keySet())) {
                    if (chunk.getBlockEntities().containsKey(p)) pending.remove(p); // a live one already: the saved copy is stale
                    else chunk.getBlockEntity(p); // made real (and taken off the saved list)
                }
            }
    }

    public static void settle(ServerLevel level, BlockPos at) {
        settle(level, new ChunkPos(at));
    }
}
