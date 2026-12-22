package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** End Stone an Upfall Cluster has grown pearl veins into: it carries the crystal's field further ({@link UpfallVeins}). */
public class VeinedEndStoneBlock extends TooltipBlock {
    public VeinedEndStoneBlock(Properties props) {
        super(props);
    }

    /** Its crystal broke: it fades, unless another crystal feeds it. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (UpfallVeins.fed(level, pos)) return;
        level.setBlock(pos, Blocks.END_STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.playSound(null, pos, ModSounds.GRAVITY_CRYSTAL.getBreakSound(), SoundSource.BLOCKS, 0.4F, 0.6F);
    }
}
