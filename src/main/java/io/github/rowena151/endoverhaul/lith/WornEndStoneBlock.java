package io.github.rowena151.endoverhaul.lith;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Worn End Stone: end stone rubbed smooth, made on a stonecutter. The dragon can't break it and nothing spawns on it.
 * Four of it around a Lodestone make a Lith Mooring; a comparator on a frame block reads 15 while the Lith whose lane
 * ends at that Mooring is docked there and 0 while it is away.
 */
public class WornEndStoneBlock extends TooltipBlock {
    public WornEndStoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel sl) || sl.dimension() != Level.END) return 0;
        for (BlockPos m : LithMoorings.lodestonesBeside(sl, pos))
            if (LithMoorings.docked(sl, m)) return 15;
        return 0;
    }
}
