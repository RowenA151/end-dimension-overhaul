package io.github.rowena151.endoverhaul.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Fragment Rubble (docs/10): a low heap on a Decaying City's floor that breaks into what the city left behind (its loot
 * table), so loot lies in the world as blocks, never as loose items. Placed by the city's decay and on the First's quarry terraces.
 */
public class FragmentRubbleBlock extends TooltipBlock {
    private static final VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(Block.box(1, 0, 2, 13, 3, 14), Block.box(6, 0, 1, 15, 5, 10));

    public FragmentRubbleBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    // A heap needs floor under it: knock the floor away and it tumbles, giving up its loot once.
    @Override
    protected boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), net.minecraft.core.Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, net.minecraft.core.Direction dir, BlockState neighbour, net.minecraft.world.level.LevelAccessor level,
            BlockPos pos, BlockPos neighbourPos) {
        return dir == net.minecraft.core.Direction.DOWN && !canSurvive(state, level, pos)
                ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }
}
