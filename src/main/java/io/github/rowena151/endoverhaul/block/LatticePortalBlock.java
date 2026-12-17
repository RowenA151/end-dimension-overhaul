package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.travel.LatticeTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The fixed portal in a Lattice Gate (docs/07). Players step through into the Lattice; nothing else does. It cannot be
 * widened or rebuilt: break its frame and the portal goes out, and the gate is sealed for good.
 */
public class LatticePortalBlock extends Block implements Portal, net.minecraft.world.level.block.LiquidBlockContainer {
    public static final MapCodec<LatticePortalBlock> CODEC = simpleCodec(LatticePortalBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape X_AXIS = Block.box(0, 0, 6, 16, 16, 10), Z_AXIS = Block.box(6, 0, 0, 10, 16, 16);

    public LatticePortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(AXIS) == Direction.Axis.Z ? Z_AXIS : X_AXIS;
    }

    /** Held up by its frame: anything else in the plane or above/below that is not portal or frame puts it out. */
    @Override
    protected BlockState updateShape(BlockState state, Direction facing, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        boolean inPlane = facing.getAxis() == state.getValue(AXIS) || facing.getAxis() == Direction.Axis.Y;
        if (inPlane && !other.is(this) && !other.is(Blocks.CRYING_OBSIDIAN)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, facing, other, level, pos, otherPos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(this) && level instanceof ServerLevel sl) LatticeTravel.sealAt(sl, pos);
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        // Players only (the client too, for the swirl); only the server's player is ever sent anywhere.
        // Dead since 1.0.0 unless latticeGates.travel is on.
        if (EndOverhaulConfig.latticeTravel() && entity instanceof net.minecraft.world.entity.player.Player && entity.canUsePortal(false)) entity.setAsInsidePortal(this, pos);
    }

    /** Water and lava never wash a gate out. */
    @Override
    public boolean canPlaceLiquid(net.minecraft.world.entity.player.Player player, BlockGetter level, BlockPos pos, BlockState state, net.minecraft.world.level.material.Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, net.minecraft.world.level.material.FluidState fluid) {
        return false;
    }

    @Override
    protected boolean canBeReplaced(BlockState state, net.minecraft.world.level.material.Fluid fluid) {
        return false;
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        return entity instanceof ServerPlayer p && p.getAbilities().invulnerable ? 1 : Math.max(1, EndOverhaulConfig.latticePortalTicks());
    }

    @Override
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        return EndOverhaulConfig.latticeTravel() && entity instanceof ServerPlayer p ? LatticeTravel.enter(level, p, pos) : null;
    }

    @Override
    public Portal.Transition getLocalTransition() {
        return Portal.Transition.CONFUSION;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(2) != 0) return;
        level.addParticle(ParticleTypes.END_ROD, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(),
                0, 0.01, 0);
    }
}
