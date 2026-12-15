package io.github.rowena151.endoverhaul.shelf;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The heart of a low-gravity pocket. A grown one on the Crystal Shelf (in the End, outside a domain) holds a field of
 * {@code shelf.fieldRadius}; a placed one holds a smaller field only inside a placed Dragon Heart's zone, and only the
 * {@code shelf.heartCrystals} nearest the Heart are powered (see {@link DriftFields}). A redstone signal switches any
 * crystal's field off. It stands on floors, walls and ceilings, pointing away from what it is on.
 */
public class DriftCrystalBlock extends TooltipBlock {
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = net.minecraft.world.level.block.DirectionalBlock.FACING;
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty POWERED =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED;
    private static final java.util.Map<net.minecraft.core.Direction, VoxelShape> SHAPES = java.util.Map.of(
            net.minecraft.core.Direction.UP, box(3, 0, 3, 13, 15, 13),
            net.minecraft.core.Direction.DOWN, box(3, 1, 3, 13, 16, 13),
            net.minecraft.core.Direction.NORTH, box(3, 3, 1, 13, 13, 16),
            net.minecraft.core.Direction.SOUTH, box(3, 3, 0, 13, 13, 15),
            net.minecraft.core.Direction.WEST, box(1, 3, 3, 16, 13, 13),
            net.minecraft.core.Direction.EAST, box(0, 3, 3, 15, 13, 13));
    /** Grown on the Shelf (set only by world gen). Only a grown crystal holds a field: one placed by a player is a lamp. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty NATURAL =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("natural");

    public DriftCrystalBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(NATURAL, false).setValue(FACING, net.minecraft.core.Direction.UP).setValue(POWERED, false));
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getClickedFace())
                .setValue(POWERED, ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }

    @Override
    protected boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        net.minecraft.core.Direction on = state.getValue(FACING).getOpposite();
        return level.getBlockState(pos.relative(on)).isFaceSturdy(level, pos.relative(on), state.getValue(FACING));
    }

    @Override
    protected BlockState updateShape(BlockState state, net.minecraft.core.Direction dir, BlockState other, net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return dir == state.getValue(FACING).getOpposite() && !canSurvive(state, level, pos)
                ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!old.is(this)) DriftFields.forgetPowered();
        // Placed by a structure, /setblock or a piston next to a live signal: start switched off.
        if (!level.isClientSide && !old.is(this) && level.hasNeighborSignal(pos) != state.getValue(POWERED))
            level.setBlock(pos, state.setValue(POWERED, level.hasNeighborSignal(pos)), 2);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
        if (!now.is(this)) DriftFields.forgetPowered();
        super.onRemove(state, level, pos, now, moving);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, net.minecraft.world.level.block.Block block, BlockPos from, boolean moving) {
        boolean powered = level.hasNeighborSignal(pos);
        if (!level.isClientSide && powered != state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, powered), 2);
    }

    @Override
    protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> b) {
        b.add(NATURAL, FACING, POWERED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        // Client side: show the field by the biome, not the lattice (a client on a dedicated server has none).
        if (!state.getValue(NATURAL) || state.getValue(POWERED) || !level.getBiome(pos).is(io.github.rowena151.endoverhaul.shelf.DriftFields.SHELF_BIOME)) return;
        double rad = Math.min(8, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.shelfRadius());
        for (int i = 0; i < 2; i++) {
            double x = pos.getX() + 0.5 + (r.nextDouble() * 2 - 1) * rad, z = pos.getZ() + 0.5 + (r.nextDouble() * 2 - 1) * rad;
            double y = pos.getY() + (r.nextDouble() * 2 - 1) * rad * 0.6;
            level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, 0.015 + r.nextDouble() * 0.02, 0);
        }
    }
}
