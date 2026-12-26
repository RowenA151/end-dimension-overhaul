package io.github.rowena151.endoverhaul.chorus;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;

/**
 * Pith Limb: a pith tree's thin branch. It joins on any side to other limbs, Chorus Pith and its wood, Pith Joints and
 * Chorus Fronds, so it makes branches, posts and beams; Driftvine hangs from it.
 */
public class PithLimbBlock extends PipeBlock {
    public static final MapCodec<PithLimbBlock> CODEC = simpleCodec(PithLimbBlock::new);

    public PithLimbBlock(Properties p) {
        super(0.375F, p);
        BlockState s = defaultBlockState();
        for (Direction d : Direction.values()) s = s.setValue(PROPERTY_BY_DIRECTION.get(d), false);
        registerDefaultState(s);
    }

    @Override
    protected MapCodec<? extends PithLimbBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation turn) {
        BlockState to = s;
        for (Direction d : Direction.Plane.HORIZONTAL) to = to.setValue(PROPERTY_BY_DIRECTION.get(turn.rotate(d)), s.getValue(PROPERTY_BY_DIRECTION.get(d)));
        return to;
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror mirror) {
        BlockState to = s;
        for (Direction d : Direction.Plane.HORIZONTAL) to = to.setValue(PROPERTY_BY_DIRECTION.get(mirror.mirror(d)), s.getValue(PROPERTY_BY_DIRECTION.get(d)));
        return to;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    /** Whether a limb grows an arm toward {@code s}. */
    public static boolean joins(BlockState s) {
        return s.getBlock() instanceof PithLimbBlock || s.getBlock() instanceof ChorusPithBlock || s.is(ModChorus.PITH_JOINT.get())
                || s.is(ModChorusWood.CHORUS_FRONDS.get());
    }

    /** {@code s} with its arms set for what stands round {@code pos}. */
    public static BlockState joined(BlockGetter level, BlockPos pos, BlockState s) {
        for (Direction d : Direction.values()) s = s.setValue(PROPERTY_BY_DIRECTION.get(d), joins(level.getBlockState(pos.relative(d))));
        return s;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return joined(ctx.getLevel(), ctx.getClickedPos(), defaultBlockState());
    }

    @Override
    protected BlockState updateShape(BlockState s, Direction d, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return s.setValue(PROPERTY_BY_DIRECTION.get(d), joins(other));
    }

    @Override
    protected boolean isPathfindable(BlockState s, PathComputationType type) {
        return false;
    }
}
