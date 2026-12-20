package io.github.rowena151.endoverhaul.dragon;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.block.TooltipBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Scale Pile (T13): the dragon's shed scales lying in a thin heap on the nest's Worn End Stone, one to three layers.
 * Broken it drops one Dragon Scale (any layer count); Silk Touch takes the pile (loot table blocks/scale_pile).
 */
public class ScalePileBlock extends TooltipBlock {
    public static final MapCodec<ScalePileBlock> CODEC = simpleCodec(ScalePileBlock::new);
    public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 1, 3);
    private static final VoxelShape[] SHAPES = {Block.box(0, 0, 0, 16, 2, 16), Block.box(0, 0, 0, 16, 4, 16), Block.box(0, 0, 0, 16, 6, 16)};

    public ScalePileBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LAYERS, 1));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LAYERS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(LAYERS) - 1];
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos from) {
        return !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, neighbour, level, pos, from);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext ctx) {
        return ctx.getItemInHand().is(asItem()) && state.getValue(LAYERS) < 3 || super.canBeReplaced(state, ctx);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState there = ctx.getLevel().getBlockState(ctx.getClickedPos());
        if (there.is(this)) return there.setValue(LAYERS, Math.min(3, there.getValue(LAYERS) + 1));
        return defaultBlockState();
    }
}
