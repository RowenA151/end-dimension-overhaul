package io.github.rowena151.endoverhaul.bloom;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Low growth of a living domain's floor (Rowen: the domain "needs more blocks and life"): the Breath Moss Carpet, a
 * faintly glowing carpet that sits on any sturdy top face, and the Grove Sprout, a small chorus shoot that roots only
 * in Breath Moss (tag {@code endoverhaul:breathbloom_soil}). Both pop off when what holds them goes; world gen sets
 * sprouts thickest toward the Eyrie and never outside a domain.
 */
public class GroveFloorBlock extends TooltipBlock {
    private final VoxelShape shape;
    /** What it roots in, or null for any sturdy top face. */
    private final @org.jetbrains.annotations.Nullable net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> soil;

    public GroveFloorBlock(Properties properties, VoxelShape shape, @org.jetbrains.annotations.Nullable net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> soil) {
        super(properties);
        this.shape = shape;
        this.soil = soil;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shape;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return soil != null ? below.is(soil) : below.isFaceSturdy(level, pos.below(), Direction.UP);
    }

    /** Whether the moss under a plant only went gray with its domain: the plant stays on it, or every slain domain would be littered with sprouts. */
    public static boolean greyed(BlockState below) {
        return below.is(io.github.rowena151.endoverhaul.registry.ModFen.ASHEN_MOSS.get());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == Direction.DOWN && !canSurvive(state, level, pos) && !greyed(other) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, other, level, pos, otherPos);
    }
}
