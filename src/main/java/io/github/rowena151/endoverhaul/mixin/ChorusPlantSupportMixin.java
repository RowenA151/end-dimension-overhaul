package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.crawler.Tending;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A chorus stem holds on any chorus stem, vanilla's or Stabilised Chorus's: a plant a Chorus Crawler is part way
 * through stabilising (lowest block first) mixes the two, and vanilla's check only counts its own block.
 */
@Mixin(ChorusPlantBlock.class)
public abstract class ChorusPlantSupportMixin {
    @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$anyChorusStem(BlockState state, LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(Tending.stemSurvives(state, level, pos));
    }
}
