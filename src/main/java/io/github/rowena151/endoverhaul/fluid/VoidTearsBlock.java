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
        if (level.isClientSide || level.dimension() != Level.END) return;
        if (entity instanceof ServerPlayer player) carryHome((ServerLevel) level, player);
        // A mount in the tears carries its riders in with it, even when their own feet are above the surface.
        else for (Entity rider : entity.getIndirectPassengers()) if (rider instanceof ServerPlayer p) carryHome((ServerLevel) level, p);
    }

    /** A rider is thrown clear and carried home like anyone else (only a ridden Void Drifter, later, will float). */
    private static void carryHome(ServerLevel end, ServerPlayer player) {
        if (player.isSpectator() || player.isChangingDimension()) return;
        ServerLevel ow = player.server.overworld();
        PositionalTravel.to(end, ow, player, player.position(), 1.0).ifPresent(t -> {
            if (player.isPassenger()) player.stopRiding();
            player.changeDimension(t);
        });
    }
}
