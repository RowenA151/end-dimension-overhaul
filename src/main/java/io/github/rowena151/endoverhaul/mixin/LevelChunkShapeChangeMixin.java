package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.rowena151.endoverhaul.pathing.DeadEnds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Tells {@link DeadEnds} of every block that changes in the End, before the creatures there look for new ways. Required: without it they would go by what they remember too long. */
@Mixin(LevelChunk.class)
public abstract class LevelChunkShapeChangeMixin {
    @Shadow @Final Level level;

    @Shadow
    public abstract BlockState getBlockState(BlockPos pos);

    @WrapMethod(method = "setBlockState")
    private BlockState endoverhaul$shapeChanged(BlockPos pos, BlockState to, boolean moving, Operation<BlockState> original) {
        if (!(level instanceof ServerLevel here) || here.dimension() != Level.END) return original.call(pos, to, moving);
        BlockState before = getBlockState(pos), was = original.call(pos, to, moving);
        DeadEnds.changed(here, pos, before, getBlockState(pos)); // not what it was asked for: a sponge may be wet by now
        return was;
    }
}
