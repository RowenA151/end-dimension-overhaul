package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.crawler.Tending;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A chorus flower holds on any chorus stem, vanilla's or Stabilised Chorus's (see ChorusPlantSupportMixin). */
@Mixin(ChorusFlowerBlock.class)
public abstract class ChorusFlowerSupportMixin {
    @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$anyChorusStem(BlockState state, LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(Tending.flowerSurvives(state, level, pos));
    }
}
