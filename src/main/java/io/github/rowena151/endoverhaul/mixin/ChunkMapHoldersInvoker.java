package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * The chunk map's loaded holders, so the smoke test can tell which chunks a check loaded and let those go, and its
 * unload queues, so it can wait until the chunks it let go are saved and dropped (not just out of the holder map).
 */
@Mixin(ChunkMap.class)
public interface ChunkMapHoldersInvoker {
    @Invoker("getChunks")
    Iterable<ChunkHolder> endoverhaul$getChunks();

    @Accessor("pendingUnloads")
    it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap<ChunkHolder> endoverhaul$pendingUnloads();

    @Accessor("unloadQueue")
    java.util.Queue<Runnable> endoverhaul$unloadQueue();
}
