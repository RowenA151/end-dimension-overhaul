package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.registry.ModChorus;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.TriState;

/** Unstable Chorus's stem: vanilla chorus plant behaviour, joined to its own kind, its own flower and vanilla chorus. */
public class UnstableChorusPlantBlock extends ChorusPlantBlock {
    public UnstableChorusPlantBlock(Properties p) {
        super(p);
    }

    /** Its own kind, its flower, and (part way through a Crawler's turning) vanilla chorus. */
    private static boolean joins(BlockState s, BlockState self) {
        return s.is(self.getBlock()) || s.is(ModChorus.UNSTABLE_CHORUS_FLOWER.get()) || s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER);
    }

    private static boolean soil(BlockGetter level, BlockPos below, BlockState self) {
        BlockState s = level.getBlockState(below);
        TriState t = s.canSustainPlant(level, below, Direction.UP, self);
        return t.isTrue() || s.is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND);
    }

    /** This stem's state at {@code pos}, joined to the stems and flowers around it and to the soil below. */
    public static BlockState connections(BlockGetter level, BlockPos pos, BlockState state) {
        return state.setValue(DOWN, joins(level.getBlockState(pos.below()), state) || soil(level, pos.below(), state))
                .setValue(UP, joins(level.getBlockState(pos.above()), state))
                .setValue(NORTH, joins(level.getBlockState(pos.north()), state))
                .setValue(EAST, joins(level.getBlockState(pos.east()), state))
                .setValue(SOUTH, joins(level.getBlockState(pos.south()), state))
                .setValue(WEST, joins(level.getBlockState(pos.west()), state));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return connections(ctx.getLevel(), ctx.getClickedPos(), defaultBlockState());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        BlockState s = super.updateShape(state, dir, other, level, pos, otherPos);
        return s.is(this) ? s.setValue(PROPERTY_BY_DIRECTION.get(dir), joins(other, s) || (dir == Direction.DOWN && soil(level, otherPos, s))) : s;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.unstable_chorus_plant").withStyle(ChatFormatting.GRAY));
    }
}
