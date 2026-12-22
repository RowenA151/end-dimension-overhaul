package io.github.rowena151.endoverhaul.chain;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.ChainConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A Chain Anchor: the gold rune block a crystal tower's top becomes once its crystal is broken (dragon attacks, "Anchor +
 * Thrash"). Right-clicked with the dragon within {@code chains.anchorRange}, it shoots a chain at the dragon that holds
 * it low over the anchor for {@code chains.bindTicks}; then it is spent for {@code chains.anchorRecharge}. When the
 * dragon may be chained down at all is the dragon's to say ({@link ClusterDragon#canBeAnchored}). It cannot be mined: it
 * is part of the tower.
 */
public class ChainAnchorBlock extends Block {
    public static final MapCodec<ChainAnchorBlock> CODEC = simpleCodec(ChainAnchorBlock::new);
    /** Ready to chain (glows); off while it recharges. */
    public static final BooleanProperty CHARGED = BlockStateProperties.LIT;

    public ChainAnchorBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(CHARGED, true));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(CHARGED);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        return use(server, pos, player) ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    /** A player uses the anchor: chains the nearest dragon within reach down if it may be, and says why not otherwise. */
    public static boolean use(ServerLevel level, BlockPos pos, Player player) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ChainAnchorBlock)) return false;
        if (!state.getValue(CHARGED)) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.chain_anchor.spent"), true);
            return false;
        }
        int r = ChainConfig.anchorRange();
        Vec3 at = Vec3.atCenterOf(pos);
        ClusterDragon d = level.getEntitiesOfClass(ClusterDragon.class, new AABB(pos).inflate(r + 16),
                        x -> x.isAlive() && x.distanceToSqr(at) <= (double) r * r)
                .stream().min(Comparator.comparingDouble(x -> x.distanceToSqr(at))).orElse(null);
        if (d == null) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.chain_anchor.no_dragon"), true);
            return false;
        }
        if (!d.canBeAnchored()) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.chain_anchor.not_yet"), true);
            return false;
        }
        ChainShot.fire(level, ChainShot.Kind.ANCHOR, at.add(0, 0.6, 0), d, ChainConfig.anchorShotSpeed(), 0.0F, 0, pos);
        level.setBlock(pos, state.setValue(CHARGED, false), Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), ChainConfig.anchorRecharge());
        level.playSound(null, pos, ModSounds.CHAIN_ANCHOR_FIRE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(CHARGED)) {
            level.setBlock(pos, state.setValue(CHARGED, true), Block.UPDATE_ALL);
            level.playSound(null, pos, ModSounds.CHAIN_ANCHOR_READY.get(), SoundSource.BLOCKS, 1.2F, 1.0F);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(CHARGED) && random.nextInt(3) == 0)
            level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.8,
                    pos.getY() + 1.05, pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.8, 0, 0.02, 0);
    }
}
