package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Upfall Crystal: the pearl prisms of an Upfall Chandelier. It holds no field itself; an Upfall Cluster grown at a prism's
 * tip holds the chandelier's big field. Mined, it gives Upfall Shards (Silk Touch keeps the block).
 */
public class UpfallCrystalBlock extends TooltipBlock {
    public UpfallCrystalBlock(Properties props) {
        super(props);
    }

    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropXp) {
        super.spawnAfterBreak(state, level, pos, tool, dropXp);
        UpfallClusterBlock.dropShards(level, pos, tool);
    }
}
