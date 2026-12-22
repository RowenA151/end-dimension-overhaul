package io.github.rowena151.endoverhaul.mixin;

import java.util.Optional;
import net.minecraft.world.level.chunk.storage.SectionStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** One section's points of interest, so {@code gravity.NearPoi} need not ask for every section of a column. */
@Mixin(SectionStorage.class)
public interface SectionStorageInvoker {
    @Invoker("getOrLoad")
    Optional<?> endoverhaul$getOrLoad(long sectionKey);
}
