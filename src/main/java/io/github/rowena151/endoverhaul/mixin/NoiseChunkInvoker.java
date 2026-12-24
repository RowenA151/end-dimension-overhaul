package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** For {@code worldgen/LandColumns}, which reads land before it is made. */
@Mixin(NoiseChunk.class)
public interface NoiseChunkInvoker {
    @Invoker("getInterpolatedState")
    BlockState endoverhaul$getInterpolatedState();
}
