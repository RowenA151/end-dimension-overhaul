package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.under.HeldWater;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Hanging Waters stay in the air: water inside their shape may flow anywhere inside it (so a block dug out of a lake
 * fills up again, its underside too) but never out of it. Every other fluid and place is vanilla's.
 */
@Mixin(FlowingFluid.class)
public abstract class HeldWaterMixin {
    @Inject(method = "canSpreadTo", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$held(BlockGetter level, BlockPos from, BlockState fromState, Direction direction, BlockPos to, BlockState toState, FluidState toFluid, Fluid fluid,
            CallbackInfoReturnable<Boolean> cir) {
        if (HeldWater.stops(level, from, to, fluid)) cir.setReturnValue(false);
    }

    @Inject(method = "getNewLiquid", at = @At("RETURN"), cancellable = true)
    private void endoverhaul$settles(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<FluidState> cir) {
        FlowingFluid self = (FlowingFluid) (Object) this;
        if (!cir.getReturnValue().isSource() && HeldWater.settles(level, pos, self)) cir.setReturnValue(self.getSource(false));
    }
}
