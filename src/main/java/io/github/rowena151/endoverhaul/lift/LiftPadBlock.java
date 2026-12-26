package io.github.rowena151.endoverhaul.lift;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModLift;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Lift Pad (Gravity lift): crying obsidian with an End Rod's glow, projecting a column of light upward that carries
 * whoever stands in it. Powered inside a living dragon domain, or by XP fed to it (crouch-use with an empty hand: one
 * level), which a ride slowly uses up. Use it plainly to read its state; no GUI.
 */
public class LiftPadBlock extends BaseEntityBlock {
    public static final MapCodec<LiftPadBlock> CODEC = simpleCodec(LiftPadBlock::new);
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");
    /** Out of XP with riders still aloft: the column stays lit but lets them down. */
    public static final BooleanProperty SINKING = BooleanProperty.create("sinking");
    /** Which way the column runs: up, unless an Upfall Shard turned the pad (change plan 2026-12-20: Lift Pads in six directions). */
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

    public LiftPadBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false).setValue(SINKING, false).setValue(FACING, net.minecraft.core.Direction.UP));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation turn) {
        return state.setValue(FACING, turn.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(POWERED, SINKING, FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LiftPadBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModLift.LIFT_PAD_BE.get(), LiftPadBlockEntity::tick);
    }

    /** An Upfall Shard used on a pad turns its column to face out of the clicked side (up, down or sideways). */
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_SHARD.get()))
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        net.minecraft.core.Direction to = hit.getDirection();
        if (state.getValue(FACING) == to) return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return net.minecraft.world.ItemInteractionResult.SUCCESS;
        level.setBlock(pos, state.setValue(FACING, to), 3);
        if (level.getBlockEntity(pos) instanceof LiftPadBlockEntity pad) pad.rescan(level);
        if (!player.getAbilities().instabuild && io.github.rowena151.endoverhaul.config.GravityConfig.turnUsesShard()) stack.shrink(1);
        level.playSound(null, pos, ModSounds.CRYSTAL_HUM.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        player.displayClientMessage(Component.translatable("message.endoverhaul.lift_pad.turned",
                Component.translatable("message.endoverhaul.lift_pad.facing." + to.getSerializedName())), true);
        return net.minecraft.world.ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // Holding something: let it be placed (End Rods on the sides) rather than reading the pad.
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof LiftPadBlockEntity pad)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isSecondaryUseActive()) feed(level, pos, player, pad);
        else report(player, pad);
        return InteractionResult.CONSUME;
    }

    /** Takes one level from the player into the pad. */
    public static boolean feed(Level level, BlockPos pos, Player player, LiftPadBlockEntity pad) {
        boolean free = player.getAbilities().instabuild;
        if (!free && player.experienceLevel < 1) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.lift_pad.no_xp"), true);
            return false;
        }
        if (pad.storedXp() >= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.liftMaxStoredXp()) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.lift_pad.full"), true);
            return false;
        }
        int points;
        if (free) points = player.getXpNeededForNextLevel();
        else {
            player.giveExperienceLevels(-1);
            points = player.getXpNeededForNextLevel();
        }
        int took = pad.store(points);
        // A nearly full pad takes only what fits; the rest goes back to the player.
        if (!free && took < points) player.giveExperiencePoints(points - took);
        level.playSound(null, pos, ModSounds.CRYSTAL_HUM.get(), SoundSource.BLOCKS, 0.6F, 1.3F);
        report(player, pad);
        return true;
    }

    private static void report(Player player, LiftPadBlockEntity pad) {
        Component msg = pad.domainPowered()
                ? Component.translatable("message.endoverhaul.lift_pad.domain", pad.height())
                : Component.translatable("message.endoverhaul.lift_pad.xp", pad.storedXp(), pad.height());
        player.displayClientMessage(msg, true);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof LiftPadBlockEntity pad
                && pad.spillableXp() > 0)
            ExperienceOrb.award(server, Vec3.atCenterOf(pos), pad.spillableXp()); // what players fed it; a Hoard Crystal's XP doesn't spill
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.lift_pad").withStyle(ChatFormatting.GRAY));
    }
}
