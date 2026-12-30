package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.rift.RiftGates;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * A placed Rift Gate half. Throw an ender pearl at it to cross to its partner; sneak-use it to recall a missing
 * Tether; use a Trial Key on a chained one to light its link. Mined only with a diamond pickaxe (anything else makes
 * no progress), never by explosions or pistons, so a half is never destroyed by accident.
 *
 * <p>{@link #CHAINED}: this half shows chains and will not send a traveller (a chained lattice link's Eyrie half, the
 * dragon's side). {@link #BOUND}: its pair is chained, so neither half can be mined yet; a chained link's satellite half
 * is bound but not chained, lit and open out to the Eyrie (w3-portals, 2026-12-20). {@link #ASLEEP}: a satellite's extra
 * gate nobody has woken from its far end yet: dark, and its near half carries no one.
 */
public class RiftGateBlock extends BaseEntityBlock {
    public static final MapCodec<RiftGateBlock> CODEC = simpleCodec(RiftGateBlock::new);
    public static final IntegerProperty CRACKS = IntegerProperty.create("cracks", 0, 3);
    public static final BooleanProperty CHAINED = BooleanProperty.create("chained");
    public static final BooleanProperty BOUND = BooleanProperty.create("bound");
    public static final BooleanProperty ASLEEP = BooleanProperty.create("asleep");

    public RiftGateBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(CRACKS, 0).setValue(CHAINED, false).setValue(BOUND, false).setValue(ASLEEP, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(CRACKS, CHAINED, BOUND, ASLEEP);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RiftGateBlockEntity(pos, state);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (!player.hasCorrectToolForDrops(state)) return 0.0F;
        // One its link still holds can be broken too, slowly, but not taken (RiftNetwork#mine refuses it): it drops
        // nothing, and only the other half, once freed, can call it back.
        float held = state.getValue(CHAINED) || state.getValue(BOUND) || state.getValue(ASLEEP) ? io.github.rowena151.endoverhaul.registry.Sturdy.HELD_GATE_SPEED : 1.0F;
        return super.getDestroyProgress(state, player, level, pos) * held;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel sl) RiftGates.mined(sl, pos, player);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel sl) RiftGates.removed(sl, pos);
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.is(ModItems.TRIAL_KEY.get())) {
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) RiftGates.unlock(sl, pos, sp, stack);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(io.github.rowena151.endoverhaul.dungeon.DungeonKeys.DRAGON_PORTAL_KEYS)) {
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) RiftGates.openDragonPortal(sl, pos, sp, stack);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(net.minecraft.world.item.Items.ENDER_PEARL)) {
            // Using a pearl on a half spends it and crosses, the same as throwing it at the block. The traveller's pearl is
            // taken first, so leashed mobs pay from what is left; a refused crossing gives it back.
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp && !player.getCooldowns().isOnCooldown(stack.getItem())) {
                boolean creative = player.getAbilities().instabuild;
                ItemStack paid = creative ? ItemStack.EMPTY : stack.split(1);
                if (RiftGates.travel(sl, pos, sp)) {
                    player.getCooldowns().addCooldown(stack.getItem(), EndOverhaulConfig.riftPearlCooldown());
                } else if (!paid.isEmpty()) {
                    stack.grow(1);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        // Anything else in hand (a Tuning Fork, a block to place) does its own thing; only an empty hand reads the gate.
        return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.Entity entity) {
        super.stepOn(level, pos, state, entity);
        if (level instanceof ServerLevel sl && entity instanceof net.minecraft.world.entity.Mob mob && !state.getValue(CHAINED) && !state.getValue(BOUND) && !state.getValue(ASLEEP))
            RiftGates.carryMob(sl, pos, mob);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            if (player.isShiftKeyDown()) RiftGates.recall(sl, pos, sp);
            else RiftGates.describe(sl, pos, sp);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
