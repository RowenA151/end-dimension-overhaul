package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A void-tendril (docs/11, Void Kelp Forest): hangs in strands from the undersides of deep-Wastes islands, and is
 * climbable like a vine (block tag {@code minecraft:climbable}), the way down to the Drifters. A tendril may carry
 * Tendril Pods ({@link #PODS}), laid out like glow berries: brighter, and picked by hand. Under water it also rises from
 * the ground ({@link #RISING}, the Hanging Waters); out of it such a strand falls apart.
 */
public class VoidTendrilBlock extends TooltipBlock implements SimpleWaterloggedBlock {
    public static final BooleanProperty PODS = BooleanProperty.create("pods"), RISING = BooleanProperty.create("rising"), WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);

    public VoidTendrilBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(PODS, false).setValue(RISING, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(PODS, RISING, WATERLOGGED);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    /** Hangs where something above holds it, else rises where it is wet and stands on something. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = defaultBlockState().setValue(WATERLOGGED, ctx.getLevel().getFluidState(ctx.getClickedPos()).is(Fluids.WATER));
        return s.canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? s : s.setValue(RISING, true);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(RISING)) {
            BlockState below = level.getBlockState(pos.below());
            return state.getValue(WATERLOGGED) && (below.is(this) && below.getValue(RISING) || below.isFaceSturdy(level, pos.below(), Direction.UP));
        }
        BlockState above = level.getBlockState(pos.above());
        return above.is(this) && !above.getValue(RISING) || above.isFaceSturdy(level, pos.above(), Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return dir == (state.getValue(RISING) ? Direction.DOWN : Direction.UP) && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    /** A bucket takes a rising tendril's water, and its hold with it (vanilla asks the wet state). */
    @Override
    public ItemStack pickupBlock(@Nullable Player player, LevelAccessor level, BlockPos pos, BlockState state) {
        ItemStack out = SimpleWaterloggedBlock.super.pickupBlock(player, level, pos, state);
        BlockState now = level.getBlockState(pos);
        if (now.is(this) && !now.canSurvive(level, pos)) level.destroyBlock(pos, true);
        return out;
    }

    /** Picking pods by hand, like glow berries from cave vines: one Tendril Pods, and the tendril stays. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(PODS)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            Block.popResource(level, pos, new ItemStack(ModWorldgen.TENDRIL_PODS.get()));
            level.playSound(null, pos, ModSounds.CHORUS_PICK.get(), SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
            BlockState picked = state.setValue(PODS, false);
            level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.Entity entity) {
        io.github.rowena151.endoverhaul.registry.ModGrowth.stir(level, pos, entity, io.github.rowena151.endoverhaul.registry.ModGrowth.CYAN);
    }

    /** Ripe pods let go of a little light now and then. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource r) {
        if (state.getValue(PODS) && r.nextDouble() < io.github.rowena151.endoverhaul.config.GrowthConfig.podMote())
            level.addParticle(io.github.rowena151.endoverhaul.registry.ModGrowth.mote(io.github.rowena151.endoverhaul.registry.ModGrowth.CYAN),
                    pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(), pos.getZ() + r.nextDouble(), 0, -0.008, 0);
    }
}
