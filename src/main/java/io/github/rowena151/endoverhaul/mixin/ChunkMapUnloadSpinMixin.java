package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Queue;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Leaving a world while land is being made could hang on "Saving world" for good. A chunk whose unload is queued but which
 * world gen still holds puts itself back at the end of the queue, and vanilla empties the queue until its time is up. While
 * the server stops there is no such time, so it went round for ever and never ran the work the chunk was waiting for. Each
 * pass now takes only what was queued when it began; the rest waits for the next one. Slow land makes it likely, and the
 * End's is (seen 2026-12-22, without Distant Horizons or C2ME too). Not required: C2ME may replace this code with its own.
 */
@Mixin(ChunkMap.class)
abstract class ChunkMapUnloadSpinMixin {
    @Unique
    private int endoverhaul$unloadsLeft;

    @WrapOperation(method = "processUnloads", at = @At(value = "INVOKE", target = "Ljava/util/Queue;size()I"), require = 0)
    private int endoverhaul$countUnloads(Queue<Runnable> queue, Operation<Integer> size) {
        endoverhaul$unloadsLeft = queue.size(); // not the call's answer: C2ME makes that one Integer.MAX_VALUE
        return size.call(queue);
    }

    @WrapOperation(method = "processUnloads", at = @At(value = "INVOKE", target = "Ljava/util/Queue;poll()Ljava/lang/Object;"), require = 0)
    private Object endoverhaul$oncePerPass(Queue<Runnable> queue, Operation<Object> poll) {
        return endoverhaul$unloadsLeft-- > 0 ? poll.call(queue) : null;
    }
}
