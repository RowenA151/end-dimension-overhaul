package io.github.rowena151.endoverhaul.home;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Void Anchor (docs/08): a cage of Void Slate that holds up to four Ender Pearls and spends one to pull back a player
 * who falls off nearby ({@link VoidCatch}). How many it holds shows as lit pins on its foot. Broken, it gives them back.
 */
public class VoidAnchorBlock extends TooltipBlock {
    public static final IntegerProperty PEARLS = BlockStateProperties.RESPAWN_ANCHOR_CHARGES;
    public static final int MOST = 4;

    public VoidAnchorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PEARLS, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(PEARLS);
    }

    public static int light(BlockState s) {
        return s.getValue(PEARLS) * 3;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.ENDER_PEARL)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        // Full: the pearl stays in the hand instead of being thrown at the block.
        if (state.getValue(PEARLS) >= MOST) return ItemInteractionResult.CONSUME;
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(PEARLS, state.getValue(PEARLS) + 1), Block.UPDATE_ALL);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            stack.consume(1, player);
            level.playSound(null, pos, ModSounds.VOID_ANCHOR_CHARGE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        // Pushed by a piston it keeps them: the block that arrives still holds its pearls.
        if (!moved && !state.is(now.getBlock()) && state.getValue(PEARLS) > 0) popResource(level, pos, new ItemStack(Items.ENDER_PEARL, state.getValue(PEARLS)));
        super.onRemove(state, level, pos, now, moved);
    }

    /** Charged, grains of light rise round it and are drawn back in. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) >= state.getValue(PEARLS)) return;
        double a = random.nextDouble() * Math.PI * 2, x = pos.getX() + 0.5 + Math.cos(a) * 0.7, z = pos.getZ() + 0.5 + Math.sin(a) * 0.7;
        level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.END_ROD : ModWeather.VOID_SPARK.get(), x, pos.getY() + random.nextDouble() * 0.6, z,
                -Math.cos(a) * 0.02, 0.03, -Math.sin(a) * 0.02);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(PEARLS) * 15 / MOST;
    }

    @Override
    protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
        return false;
    }
}
