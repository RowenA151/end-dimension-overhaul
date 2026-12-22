package io.github.rowena151.endoverhaul.stray;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.deadlattice.DeadLattice;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A doorway that strayed (docs/21): in a cave it leads into its Strayed Hall, in the hall from platform to platform. One
 * that leads on draws the air in ({@link #DRAWS}); a still one leads back to the start. Where each goes is worked out
 * from where it stands ({@link StrayHalls}), so the block holds nothing.
 */
public class StrayDoorBlock extends Block implements Portal, net.minecraft.world.level.block.LiquidBlockContainer {
    public static final MapCodec<StrayDoorBlock> CODEC = simpleCodec(StrayDoorBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** Whether air streams into it. */
    public static final BooleanProperty DRAWS = BooleanProperty.create("draws");
    private static final VoxelShape X_AXIS = Block.box(0, 0, 6, 16, 16, 10), Z_AXIS = Block.box(6, 0, 0, 10, 16, 16);

    public StrayDoorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(DRAWS, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(AXIS, DRAWS);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        return switch (rot) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
            default -> state;
        };
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(AXIS) == Direction.Axis.Z ? Z_AXIS : X_AXIS;
    }

    /** No liquid runs into it: one that did would wash the doorway away for good. */
    @Override
    public boolean canPlaceLiquid(@org.jetbrains.annotations.Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, net.minecraft.world.level.material.Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state, net.minecraft.world.level.material.FluidState fluid) {
        return false;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity instanceof Player && entity.canUsePortal(false)) entity.setAsInsidePortal(this, pos);
    }

    /** From platform to platform at a step; into a hall and out of it after a moment, like the First's other doorways. */
    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        if (entity instanceof ServerPlayer p && p.getAbilities().invulnerable) return 1;
        return DeadLattice.isDead(level) && !StrayHalls.leadsOut(level, entity.blockPosition()) ? 0 : Math.max(1, EndOverhaulConfig.latticePortalTicks());
    }

    @Override
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        if (!(entity instanceof ServerPlayer p)) return null;
        return DeadLattice.isDead(level) ? StrayHalls.step(level, p, pos) : StrayHalls.enter(level, p, pos);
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
        if (!state.getValue(DRAWS) || random.nextInt(2) != 0) return;
        boolean z = state.getValue(AXIS) == Direction.Axis.Z;
        // a mote of air from a few blocks in front, on the open side, that gathers speed into the doorway
        double off = 2 + random.nextDouble() * 2.5, side = (random.nextDouble() - 0.5) * 3, up = (random.nextDouble() - 0.3) * 2;
        for (int way : random.nextBoolean() ? new int[] {1, -1} : new int[] {-1, 1}) {
            double x = pos.getX() + 0.5 + (z ? way * off : side), y = pos.getY() + 0.5 + up, zz = pos.getZ() + 0.5 + (z ? side : way * off);
            if (!level.getBlockState(BlockPos.containing(x, y, zz)).isAir()) continue;
            level.addParticle(ModWeather.DRAWN_AIR.get(), x, y, zz, pos.getX() + 0.5 - x, pos.getY() + 0.5 - y, pos.getZ() + 0.5 - zz);
            return;
        }
    }
}
