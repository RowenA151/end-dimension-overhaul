package io.github.rowena151.endoverhaul.shelf;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shelf Crystal. Lying in the ground it is a rough crust; stood on end it is one crystal, whoever built it: a dark foot,
 * a smooth shaft and a bright tip that lights the land round it ({@link Part}, read off the blocks over and under it).
 */
public class ShelfCrystalBlock extends TooltipBlock {
    /** Which part of a standing or hanging crystal a block is. */
    public enum Part implements StringRepresentable {
        ROUGH, FOOT, SHAFT, TIP, DROP;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    /** Light of a crystal's end, and of the rest of it. */
    private static final int TIP_LIGHT = 9, LIGHT = 4;

    /** The two ends come to a point in steps; the model is the same three boxes. */
    private static final VoxelShape POINT_UP = Shapes.or(box(0, 0, 0, 16, 7, 16), box(2, 7, 2, 14, 12, 14), box(5, 12, 5, 11, 16, 11)),
            POINT_DOWN = Shapes.or(box(0, 9, 0, 16, 16, 16), box(2, 4, 2, 14, 9, 14), box(5, 0, 5, 11, 4, 11));

    public ShelfCrystalBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(PART, Part.ROUGH));
    }

    public static int light(BlockState s) {
        Part p = s.getValue(PART);
        return p == Part.TIP || p == Part.DROP ? TIP_LIGHT : LIGHT;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(PART)) {
            case TIP -> POINT_UP;
            case DROP -> POINT_DOWN;
            default -> Shapes.block();
        };
    }

    /** What stands on a tip or grows from its sides (a Drift Crystal, buds) holds as on a whole block. */
    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(PART);
    }

    /** The state a Shelf Crystal at {@code pos} should have among its neighbours. */
    public BlockState fit(BlockGetter level, BlockPos pos) {
        BlockState over = level.getBlockState(pos.above()), under = level.getBlockState(pos.below());
        boolean up = over.is(this), down = under.is(this);
        Part p = up && down ? Part.SHAFT
                : down ? over.isCollisionShapeFullBlock(level, pos.above()) || shoulder(level, pos.above()) ? Part.SHAFT : Part.TIP
                : up ? under.isCollisionShapeFullBlock(level, pos.below()) ? Part.FOOT : Part.DROP
                : Part.ROUGH;
        return defaultBlockState().setValue(PART, p);
    }

    /** Whether the crystal goes on beside {@code pos}: where a leaning one steps over, its shoulder is no tip. */
    private boolean shoulder(BlockGetter level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(pos.relative(d)).is(this)) return true;
        return false;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return fit(ctx.getLevel(), ctx.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos at) {
        return dir.getAxis().isVertical() ? fit(level, pos) : state;
    }
}
