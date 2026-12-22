package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.deadlattice.DeadLattice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A cold doorway. At the end of a Dead Lattice pocket, players step through and come out at that side's Rift Gate half
 * (or, in a city's room, back at the city). In an Ancient City's lower hall, it is the First's small frame into that
 * city's own cold room.
 */
public class DeadPortalBlock extends Block implements Portal, net.minecraft.world.level.block.LiquidBlockContainer {
    public static final MapCodec<DeadPortalBlock> CODEC = simpleCodec(DeadPortalBlock::new);
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.core.Direction.Axis> AXIS =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape X_AXIS = Block.box(0, 0, 6, 16, 16, 10), Z_AXIS = Block.box(6, 0, 0, 10, 16, 16);

    public DeadPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, net.minecraft.core.Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) {
        b.add(AXIS);
    }

    @Override
    protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rot) {
        return switch (rot) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.setValue(AXIS, state.getValue(AXIS) == net.minecraft.core.Direction.Axis.X
                    ? net.minecraft.core.Direction.Axis.Z : net.minecraft.core.Direction.Axis.X);
            default -> state;
        };
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(AXIS) == net.minecraft.core.Direction.Axis.Z ? Z_AXIS : X_AXIS;
    }

    /** No liquid runs into it: one that did would wash the doorway away for good. */
    @Override
    public boolean canPlaceLiquid(@org.jetbrains.annotations.Nullable net.minecraft.world.entity.player.Player player, BlockGetter level, BlockPos pos, BlockState state, net.minecraft.world.level.material.Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state, net.minecraft.world.level.material.FluidState fluid) {
        return false;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity instanceof net.minecraft.world.entity.player.Player && entity.canUsePortal(false)) entity.setAsInsidePortal(this, pos);
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        return entity instanceof ServerPlayer p && p.getAbilities().invulnerable ? 1 : Math.max(1, EndOverhaulConfig.latticePortalTicks());
    }

    @Override
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        if (!(entity instanceof ServerPlayer p)) return null;
        return DeadLattice.isDead(level) ? DeadLattice.leave(level, p, pos) : DeadLattice.enterCity(level, p, pos);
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
        if (random.nextInt(4) != 0) return;
        boolean z = state.getValue(AXIS) == net.minecraft.core.Direction.Axis.Z;
        level.addParticle(ParticleTypes.SCULK_SOUL, pos.getX() + (z ? 0.5 : random.nextDouble()), pos.getY() + random.nextDouble(),
                pos.getZ() + (z ? random.nextDouble() : 0.5), 0, 0.005, 0);
    }
}
