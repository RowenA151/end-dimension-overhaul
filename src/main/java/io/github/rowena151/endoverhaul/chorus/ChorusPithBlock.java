package io.github.rowena151.endoverhaul.chorus;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.util.TriState;
import org.jetbrains.annotations.Nullable;

/**
 * Chorus Pith and its wood: the trunk of a large chorus tree. An axe strips it (when it has a stripped form), and
 * chorus grows on it as on End Stone, so the chorus crowning a tree's arms stays put and a player can plant chorus on it.
 */
public class ChorusPithBlock extends RotatedPillarBlock {
    private final @Nullable Supplier<? extends Block> stripped;

    public ChorusPithBlock(@Nullable Supplier<? extends Block> stripped, Properties props) {
        super(props);
        this.stripped = stripped;
    }

    @Override
    public @Nullable BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
        if (ability == ItemAbilities.AXE_STRIP && stripped != null)
            return stripped.get().defaultBlockState().setValue(AXIS, state.getValue(AXIS));
        return super.getToolModifiedState(state, context, ability, simulate);
    }

    @Override
    public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos soil, Direction facing, BlockState plant) {
        if (facing == Direction.UP && (plant.is(Blocks.CHORUS_PLANT) || plant.is(Blocks.CHORUS_FLOWER))) return TriState.TRUE;
        return super.canSustainPlant(state, level, soil, facing, plant);
    }
}
