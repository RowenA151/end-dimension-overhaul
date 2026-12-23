package io.github.rowena151.endoverhaul.hoard;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * End Stone part way to a Hoard Crystal: it holds the XP poured in so far (its block entity) and shows it as one to
 * three stages of glints. Crouch-use with an empty hand pours in another level. Broken, it gives back every point it
 * holds and drops what End Stone drops. It has no item of its own. Stage {@link #KEPT} is another thing: a stone the
 * Onlookers put a player's XP into, however much it is.
 */
public class SteepedEndStoneBlock extends BaseEntityBlock {
    public static final MapCodec<SteepedEndStoneBlock> CODEC = simpleCodec(SteepedEndStoneBlock::new);
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 1, 4);
    /** The stage of a stone that keeps a player's own XP for them (the Onlookers', {@code onlooker/KeptXp}): brimming, takes no more, never sets. */
    public static final int KEPT = 4;

    public SteepedEndStoneBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 1));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(STAGE);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SteepedEndStoneBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) return InteractionResult.PASS;
        if (!player.isSecondaryUseActive()) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof SteepedEndStoneBlockEntity be) report(player, state, be.points());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (state.getValue(STAGE) == KEPT) {
            if (level.getBlockEntity(pos) instanceof SteepedEndStoneBlockEntity be) report(player, state, be.points());
            return InteractionResult.CONSUME;
        }
        HoardSteeping.pour(level, pos, player);
        return InteractionResult.CONSUME;
    }

    /** A stone that keeps XP shows where it is: green motes rise off it. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (state.getValue(STAGE) != KEPT || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) return;
        for (int i = 0; i < 3; i++)
            level.addParticle(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, pos.getX() + random.nextDouble(), pos.getY() + 1.05 + random.nextDouble() * 1.4, pos.getZ() + random.nextDouble(), 0, 0.02, 0);
    }

    private static void report(Player player, BlockState state, int points) {
        if (state.getValue(STAGE) == KEPT) player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endoverhaul.onlooker.stone", points), true);
        else HoardSteeping.report(player, points);
    }

    /** Whoever breaks a stone that kept XP has it back (the advancement). */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && state.getValue(STAGE) == KEPT)
            io.github.rowena151.endoverhaul.ModAdvancements.moment(player, io.github.rowena151.endoverhaul.advancement.Moment.ONLOOKER_STONE);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        // moving: a mod carrying the block (Create, Carry On) keeps its points with it
        if (!moving && !state.is(newState.getBlock()) && level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof SteepedEndStoneBlockEntity be
                && be.points() > 0)
            ExperienceOrb.award(sl, Vec3.atCenterOf(pos), be.points());
        super.onRemove(state, level, pos, newState, moving);
    }
}
