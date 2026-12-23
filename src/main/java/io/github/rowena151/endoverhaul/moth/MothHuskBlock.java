package io.github.rowena151.endoverhaul.moth;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What is left of a {@link MothCocoonBlock Moth Cocoon} long after its wings were taken: split silk on a wall. They hang in
 * rows down an End Ship's hold ({@code city/CityShip}), where the First grew their wings. Its silk is String.
 */
public class MothHuskBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<MothHuskBlock> CODEC = simpleCodec(MothHuskBlock::new);
    private static final VoxelShape NORTH = box(3, 0, 11.5, 13, 16, 16), SOUTH = box(3, 0, 0, 13, 16, 4.5),
            WEST = box(11.5, 0, 3, 16, 16, 13), EAST = box(0, 0, 3, 4.5, 16, 13);

    public MothHuskBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<MothHuskBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    protected boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
        return MothCocoonBlock.hangs(level, pos, s.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        for (Direction d : ctx.getNearestLookingDirections())
            if (d.getAxis().isHorizontal() && MothCocoonBlock.hangs(ctx.getLevel(), ctx.getClickedPos(), d.getOpposite())) return defaultBlockState().setValue(FACING, d.getOpposite());
        return null;
    }

    @Override
    protected BlockState updateShape(BlockState s, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return side == s.getValue(FACING).getOpposite() && !s.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(s, side, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (s.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            default -> NORTH;
        };
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        return s.rotate(m.getRotation(s.getValue(FACING)));
    }
}
