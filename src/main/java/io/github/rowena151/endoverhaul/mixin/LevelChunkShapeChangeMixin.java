package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.pathing.DeadEnds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells {@link DeadEnds} of every block that changes in the End, before the creatures there look for new ways. Required: without it they would go by what they remember too long. */
@Mixin(LevelChunk.class)
public abstract class LevelChunkShapeChangeMixin {
    @Shadow @Final Level level;

    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void endoverhaul$shapeChanged(BlockPos pos, BlockState after, boolean moving, CallbackInfoReturnable<BlockState> cir) {
        if (cir.getReturnValue() != null && level instanceof ServerLevel here && here.dimension() == Level.END) DeadEnds.changed(here, pos, cir.getReturnValue(), after);
    }
}
