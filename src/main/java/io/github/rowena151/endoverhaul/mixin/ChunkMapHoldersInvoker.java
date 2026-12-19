package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The chunk map's loaded holders, so the smoke test can tell which chunks a check loaded and let those go. */
@Mixin(ChunkMap.class)
public interface ChunkMapHoldersInvoker {
    @Invoker("getChunks")
    Iterable<ChunkHolder> endoverhaul$getChunks();
}
