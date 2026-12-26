package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The End Respawn Anchor (docs/08): First-origin, a respawn point in any dimension that never explodes. Its charges
 * do not pay for respawning; they pay for a death. Charged, it pulls everything a player carried back to itself when
 * they die, and that death spends one charge. Uncharged it is only a place to wake. Setting it never touches the
 * sleep timer (phantoms still come).
 */
public class EndRespawnAnchorBlock extends TooltipBlock {
    public static final IntegerProperty CHARGE = BlockStateProperties.RESPAWN_ANCHOR_CHARGES;
    /** First Liquid poured in toward the next charge (the low-efficiency fuel). */
    public static final IntegerProperty MOTES = IntegerProperty.create("motes", 0, 3);
    /**
     * A Waypost's anchor (Ribbons landmark, Dec 21): the tower keeps it, so it drops nothing when mined and can't be blown
     * up ({@code waypost.anchorFixed}). Only world gen sets it; a placed anchor never has it.
     */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty FIXED =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("fixed");

    public EndRespawnAnchorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CHARGE, 0).setValue(MOTES, 0).setValue(FIXED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(CHARGE, MOTES, FIXED);
    }

    /** Whether {@code s} is a Waypost's kept anchor (and the config keeps it). */
    public static boolean fixed(BlockState s) {
        return s.getBlock() instanceof EndRespawnAnchorBlock && s.getValue(FIXED) && io.github.rowena151.endoverhaul.config.WaypostConfig.anchorFixed();
    }

    /** The kept anchor breaks like any other, but is not anyone's to take: it drops nothing. */
    @Override
    protected java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        return fixed(state) ? java.util.List.of() : super.getDrops(state, params);
    }

    @Override
    public float getExplosionResistance(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.world.level.Explosion explosion) {
        return fixed(state) ? 3_600_000.0F : super.getExplosionResistance(state, level, pos, explosion);
    }

    /** A Wither or a dragon would break the kept anchor (and drop a free one): they cannot. */
    @Override
    public boolean canEntityDestroy(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.world.entity.Entity entity) {
        return !fixed(state) && super.canEntityDestroy(state, level, pos, entity);
    }

    /** Never dropped by an explosion that somehow gets through (a mod's blast ignoring resistance). */
    @Override
    public boolean canDropFromExplosion(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.world.level.Explosion explosion) {
        return !fixed(state) && super.canDropFromExplosion(state, level, pos, explosion);
    }

    @Override
    public net.minecraft.world.level.material.PushReaction getPistonPushReaction(BlockState state) {
        return fixed(state) ? net.minecraft.world.level.material.PushReaction.BLOCK : super.getPistonPushReaction(state);
    }

    public static int charge(BlockState s) {
        return s.getValue(CHARGE);
    }

    public static boolean isCharged(BlockState s) {
        return s.getBlock() instanceof EndRespawnAnchorBlock && s.getValue(CHARGE) > 0;
    }

    public static int maxCharge() {
        return Math.min(4, EndOverhaulConfig.anchorMaxCharge());
    }

    /** The state after one unit of fuel, or null if it is full. Motes add a charge only once enough are poured. */
    public static BlockState fuelled(BlockState s, boolean mote) {
        int c = s.getValue(CHARGE);
        if (c >= maxCharge()) return null;
        if (!mote) return s.setValue(CHARGE, c + 1);
        int m = s.getValue(MOTES) + 1;
        return m >= Math.min(4, EndOverhaulConfig.anchorMotesPerCharge()) ? s.setValue(CHARGE, c + 1).setValue(MOTES, 0) : s.setValue(MOTES, m);
    }

    public static boolean isFuel(ItemStack s) {
        return s.is(Items.SCULK) || s.is(ModFirst.FIRST_LIQUID.get()) || s.is(ModFirst.SEALED_FIRST_LIQUID.get()) || s.is(io.github.rowena151.endoverhaul.registry.ModMotes.BOTTLED_VOID_MOTE.get());
    }

    /** A player's experience in points, from level and progress (totalExperience drifts: enchanting never lowers it). */
    public static int points(Player p) {
        long l = p.experienceLevel;
        long base = l <= 16 ? l * l + 6 * l : l <= 31 ? (long) (2.5 * l * l - 40.5 * l + 360) : (long) (4.5 * l * l - 162.5 * l + 2220);
        return (int) Math.min(Integer.MAX_VALUE, base + Math.round(p.experienceProgress * p.getXpNeededForNextLevel()));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        // Sealed First Liquid: the whole bottle at once, a full charge.
        if (stack.is(ModFirst.SEALED_FIRST_LIQUID.get())) {
            if (state.getValue(CHARGE) >= maxCharge()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!level.isClientSide) {
                BlockState full = state.setValue(CHARGE, maxCharge()).setValue(MOTES, 0);
                level.setBlock(pos, full, Block.UPDATE_ALL);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                chargeSound(level, pos, full);
                if (level instanceof ServerLevel sl)
                    sl.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.02);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        boolean sculk = stack.is(Items.SCULK);
        boolean mote = stack.is(ModFirst.FIRST_LIQUID.get()) || stack.is(io.github.rowena151.endoverhaul.registry.ModMotes.BOTTLED_VOID_MOTE.get());
        if (!sculk && !mote) {
            // Fuel in the off hand: let that hand's use charge it instead of this one setting the spawn.
            if (hand == InteractionHand.MAIN_HAND && isFuel(player.getOffhandItem()) && fuelled(state, false) != null)
                return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        BlockState next = fuelled(state, mote);
        if (next == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            level.setBlock(pos, next, Block.UPDATE_ALL);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            if (mote) player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
            else stack.consume(1, player);
            chargeSound(level, pos, next);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown()) {
            // Raw XP: an empty hand while sneaking pours experience in.
            BlockState next = fuelled(state, false);
            int cost = EndOverhaulConfig.anchorXpPerCharge();
            if (next == null || (!player.getAbilities().instabuild && points(player) < cost)) return InteractionResult.PASS;
            if (!level.isClientSide) {
                if (!player.getAbilities().instabuild) player.giveExperiencePoints(-cost);
                level.setBlock(pos, next, Block.UPDATE_ALL);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                chargeSound(level, pos, next);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp) {
            boolean same = pos.equals(sp.getRespawnPosition()) && level.dimension() == sp.getRespawnDimension();
            sp.setRespawnPosition(level.dimension(), pos, 0.0F, false, false);
            if (!same) {
                sp.sendSystemMessage(Component.translatable("block.minecraft.set_spawn"));
                level.playSound(null, pos, ModSounds.END_ANCHOR_SET.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            // you wake here either way, but an empty one keeps nothing: say what fills it
            if (state.getValue(CHARGE) == 0) sp.displayClientMessage(Component.translatable("message.endoverhaul.end_respawn_anchor.empty"), true);
        }
        return InteractionResult.CONSUME;
    }

    private static void chargeSound(Level level, BlockPos pos, BlockState next) {
        level.playSound(null, pos, next.getValue(MOTES) > 0 ? ModSounds.END_ANCHOR_MOTE.get() : ModSounds.END_ANCHOR_CHARGE.get(),
                SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    @Override
    public Optional<ServerPlayer.RespawnPosAngle> getRespawnPosition(BlockState state, EntityType<?> type, LevelReader level, BlockPos pos, float orientation) {
        return RespawnAnchorBlock.findStandUpPosition(type, level, pos).map(v -> ServerPlayer.RespawnPosAngle.of(v, pos));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(CHARGE) == 0) return;
        if (random.nextInt(100) == 0) level.playLocalSound(pos, ModSounds.END_ANCHOR_AMBIENT.get(), SoundSource.BLOCKS, 1.0F, 1.0F, false);
        level.addParticle(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5 + 0.5 - random.nextDouble(), pos.getY() + 1.0, pos.getZ() + 0.5 + 0.5 - random.nextDouble(),
                0.0, random.nextFloat() * 0.04, 0.0);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return RespawnAnchorBlock.getScaledChargeLevel(state, 15);
    }

    /** The anchor's half of a death: spend its charge ({@code anchor.chargesPerDeath}, never below empty) and say so. */
    public static void spend(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(CHARGE, Math.max(0, charge(state) - EndOverhaulConfig.anchorChargesPerDeath())), Block.UPDATE_ALL);
        level.playSound(null, pos, ModSounds.END_ANCHOR_DEPLETE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 16, 0.3, 0.3, 0.3, 0.02);
    }
}
