package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Well Heart (docs/07): slow to mine and explosion-proof, at the centre of every Void Well. It refills the well,
 * keeps the village, and answers an attack with a shriek; until the First come back the next day it has none left, and can
 * be mined. A thin cloud hangs around it.
 */
public class WellHeartBlock extends BaseEntityBlock {
    public static final MapCodec<WellHeartBlock> CODEC = simpleCodec(WellHeartBlock::new);

    public WellHeartBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WellHeartBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModFirst.WELL_HEART_ENTITY.get(), WellHeartBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return VoidWellBlock.bottle(stack, level, pos, player, hand);
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        // Not a creative player (removing a heart by hand), judged by game mode, not abilities.
        if (level instanceof ServerLevel sl && player instanceof net.minecraft.server.level.ServerPlayer sp
                && !(sp instanceof net.neoforged.neoforge.common.util.FakePlayer) && sp.gameMode.getGameModeForPlayer().isSurvival() && level.getBlockEntity(pos) instanceof WellHeartBlockEntity be && !be.hidden(level.getGameTime()))
            be.shriek(sl, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof WellHeartBlockEntity be) be.abandon(sl);
        super.onRemove(state, level, pos, next, moved);
    }

    /** The thin cloud: a slow dark haze over and around the well. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double r = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wellCloudRadius();
        for (int i = 0; i < io.github.rowena151.endoverhaul.config.LookConfig.HAZE_PUFFS.i(); i++) {
            double a = random.nextDouble() * Math.PI * 2, d = Math.sqrt(random.nextDouble()) * r;
            level.addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.WELL_HAZE.get(), pos.getX() + 0.5 + Math.cos(a) * d, pos.getY() + 1.2 + random.nextDouble() * 1.5,
                    pos.getZ() + 0.5 + Math.sin(a) * d, 0, 0.005, 0);
        }
        if (random.nextInt(4) == 0)
            level.addParticle(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0, 0.02, 0);
    }
}
