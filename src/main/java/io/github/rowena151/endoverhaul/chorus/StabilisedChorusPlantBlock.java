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

/**
 * Stabilised Chorus's stem: vanilla chorus plant behaviour (it breaks when its support goes), but its connections
 * count its own flower, which vanilla's only does for the vanilla flower.
 */
public class StabilisedChorusPlantBlock extends ChorusPlantBlock {
    /** Settled by Chorus Crawlers outside stable space: drops plain Chorus Fruit, not Stabilised. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty TENDED =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("tended");

    public StabilisedChorusPlantBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(TENDED, false));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(TENDED);
    }

    /** Joins its own kind, its flower, and (part way through a Crawler's stabilising) vanilla chorus. */
    private static boolean joins(BlockState s, BlockState self) {
        return s.is(self.getBlock()) || s.is(ModChorus.STABILISED_CHORUS_FLOWER.get()) || s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER);
    }

    /** This stem's state at {@code pos}, joined to the stems and flowers around it and to End Stone below. */
    public static BlockState connections(BlockGetter level, BlockPos pos, BlockState state) {
        return state.setValue(DOWN, joins(level.getBlockState(pos.below()), state) || level.getBlockState(pos.below()).is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND))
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
        return s.is(this) ? s.setValue(PROPERTY_BY_DIRECTION.get(dir), joins(other, s) || (dir == Direction.DOWN && other.is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND))) : s;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.stabilised_chorus_plant").withStyle(ChatFormatting.GRAY));
    }
}
