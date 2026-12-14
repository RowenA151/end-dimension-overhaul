package io.github.rowena151.endoverhaul.fluid;

import io.github.rowena151.endoverhaul.travel.PositionalTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * Void tears: the ocean under the End's islands. Falling in carries a player to the Overworld at End ÷ 8,
 * arriving on the surface. The scaled landing, often far from home, is the cost of the fall.
 */
public class VoidTearsBlock extends LiquidBlock {
    public VoidTearsBlock(FlowingFluid fluid, Properties props) {
        super(fluid, props);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        if (level.isClientSide || level.dimension() != Level.END || !(entity instanceof ServerPlayer player)) return;
        if (player.isSpectator() || player.isChangingDimension()) return;
        // A rider is thrown clear and carried home like anyone else (only a ridden Void Drifter, later, will float).
        if (player.isPassenger()) player.stopRiding();
        ServerLevel ow = player.server.overworld();
        PositionalTravel.to((ServerLevel) level, ow, player, player.position(), 1.0).ifPresent(player::changeDimension);
    }
}
