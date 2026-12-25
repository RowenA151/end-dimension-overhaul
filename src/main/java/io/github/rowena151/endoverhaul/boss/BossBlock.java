package io.github.rowena151.endoverhaul.boss;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.mixin.BeaconLevelsAccessor;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * What a boss you called leaves (Rowen 2026-12-25): one block that does something for whoever lives round it, from where
 * it is set down, and more on top of a beacon with all its layers. It lets the beam through.
 */
public abstract class BossBlock extends TooltipBlock implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Layers a beacon can have. */
    private static final int WHOLE = 4;

    protected BossBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** Whether the block at {@code pos} stands on a beacon with all its layers. */
    public static boolean crowned(Level level, BlockPos pos) {
        return level.getBlockEntity(pos.below()) instanceof BeaconBlockEntity b && (((BeaconLevelsAccessor) b).endoverhaul$levels() >= WHOLE || whole(level, pos.below()));
    }

    /** The layers under a beacon counted by hand: one that was loaded a moment ago has not counted its own yet. */
    private static boolean whole(Level level, BlockPos beacon) {
        for (int layer = 1; layer <= WHOLE; layer++)
            for (BlockPos p : BlockPos.betweenClosed(beacon.offset(-layer, -layer, -layer), beacon.offset(layer, -layer, layer))) if (!level.getBlockState(p).is(BlockTags.BEACON_BASE_BLOCKS)) return false;
        return true;
    }

    protected abstract VoxelShape shape();

    @Override
    protected abstract @NotNull MapCodec<? extends Block> codec();

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }

    @Override
    protected @NotNull BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    protected @NotNull BlockState mirror(BlockState s, Mirror m) {
        return s.rotate(m.getRotation(s.getValue(FACING)));
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState s, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext c) {
        return shape();
    }

    @Override
    protected boolean isPathfindable(@NotNull BlockState state, @NotNull PathComputationType type) {
        return false;
    }
}
