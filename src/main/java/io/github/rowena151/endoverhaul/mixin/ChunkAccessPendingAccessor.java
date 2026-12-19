package io.github.rowena151.endoverhaul.mixin;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A chunk's block entities still held as saved data (see {@link io.github.rowena151.endoverhaul.block.PendingBlockEntities}). */
@Mixin(ChunkAccess.class)
public interface ChunkAccessPendingAccessor {
    @Accessor("pendingBlockEntities")
    Map<BlockPos, CompoundTag> endoverhaul$pendingBlockEntities();
}
