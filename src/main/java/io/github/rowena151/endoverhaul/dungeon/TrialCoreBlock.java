package io.github.rowena151.endoverhaul.dungeon;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A repeatable dungeon's Trial Core (change plan, Dec 21): right-click it to start a run of its waves; holding a
 * Threshold Key makes the run keyed (the key is used up). Idle it glows softly, fighting it blazes, just won it shines gold,
 * after a failed run it is dark; {@code client.TrialCoreRenderer} draws that, and shows each player their own wait.
 * No GUI: the run speaks on the action bar.
 */
public class TrialCoreBlock extends BaseEntityBlock {
    public static final MapCodec<TrialCoreBlock> CODEC = simpleCodec(TrialCoreBlock::new);

    public enum CoreState implements StringRepresentable {
        IDLE, ACTIVE, CLEARED, COOLING;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<CoreState> STATE = EnumProperty.create("state", CoreState.class);

    /** The pedestal; the claws and crystal over it are only drawn. */
    private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 3, 16), box(2, 3, 2, 14, 16, 14));

    public TrialCoreBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STATE, CoreState.IDLE));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(STATE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrialCoreBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModDungeons.TRIAL_CORE_ENTITY.get(), TrialCoreBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!stack.is(io.github.rowena151.endoverhaul.registry.ModItems.TRIAL_KEY.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp && sl.getBlockEntity(pos) instanceof TrialCoreBlockEntity core)
            core.tryStart(sp, stack);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp && sl.getBlockEntity(pos) instanceof TrialCoreBlockEntity core)
            core.tryStart(sp, ItemStack.EMPTY);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
