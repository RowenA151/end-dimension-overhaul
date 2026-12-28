package io.github.rowena151.endoverhaul.shell;

import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.config.ShellConfig;
import io.github.rowena151.endoverhaul.effect.Grounding;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;

/**
 * Shell Lift (Rowen 2026-12-28, for Shulker Shells): on a redstone signal its two shells swing open, and whoever stands on it
 * is given Levitation, as a Shulker's bullet gives it, for longer the stronger the signal is. Sneak to stay down. It does
 * nothing at all while it is shut: a signal starts it, and it looks after itself in block ticks until it has shut again.
 */
public class ShellLiftBlock extends TooltipBlock {
    /** How far the shells are open, a step a tick: 0 shut, {@link #OPEN} upright. */
    public static final int OPEN = 4;
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, OPEN);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    public ShellLiftBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0).setValue(AXIS, Direction.Axis.Z));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(STAGE, AXIS);
    }

    /** The seam runs away from whoever sets it down. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(AXIS, ctx.getHorizontalDirection().getAxis());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation r) {
        return r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90 ? state.cycle(AXIS) : state;
    }

    /** Ticks of Levitation on a signal of {@code signal} (1 to 15). Pure. */
    public static int ticks(int signal, int most) {
        return Math.max(1, Math.round(most * Math.min(15, signal) / 15F));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState was, boolean moved) {
        super.onPlace(state, level, pos, was, moved);
        if (!was.is(this)) wake(state, level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block by, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, by, from, moved);
        wake(state, level, pos);
    }

    private void wake(BlockState state, Level level, BlockPos pos) {
        if (level.isClientSide || level.getBlockTicks().hasScheduledTick(pos, this)) return;
        if (state.getValue(STAGE) > 0 || level.hasNeighborSignal(pos)) level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int signal = level.getBestNeighborSignal(pos), stage = state.getValue(STAGE);
        if (signal > 0 && stage == 0) sound(level, pos, ModSounds.SHELL_LIFT_OPEN.get());
        if (signal <= 0 && stage == OPEN) sound(level, pos, ModSounds.SHELL_LIFT_CLOSE.get());
        int next = Math.clamp(stage + (signal > 0 ? 1 : -1), 0, OPEN);
        if (next != stage) level.setBlock(pos, state.setValue(STAGE, next), Block.UPDATE_CLIENTS);
        if (next == OPEN) lift(level, pos, ticks(signal, ShellConfig.liftTicks()));
        if (next > 0) level.scheduleTick(pos, this, next == OPEN && stage == OPEN ? ShellConfig.liftCheckTicks() : 1);
    }

    private static void lift(ServerLevel level, BlockPos pos, int ticks) {
        AABB on = new AABB(pos.getX() + 0.1, pos.getY() + 0.95, pos.getZ() + 0.1, pos.getX() + 0.9, pos.getY() + 1.5, pos.getZ() + 0.9);
        boolean any = false;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, on, ShellLiftBlock::takes)) {
            any |= !e.hasEffect(MobEffects.LEVITATION);
            e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, ticks, ShellConfig.liftLevel() - 1));
        }
        if (!any) return;
        sound(level, pos, ModSounds.SHELL_LIFT_LIFT.get());
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.25, 0.1, 0.25, 0.04);
    }

    private static boolean takes(LivingEntity e) {
        return e.isAlive() && !e.isSpectator() && !e.isPassenger() && !e.isShiftKeyDown() && !Grounding.boss(e) && !(e instanceof Player p && p.getAbilities().flying);
    }

    private static void sound(ServerLevel level, BlockPos pos, SoundEvent s) {
        level.playSound(null, pos, s, SoundSource.BLOCKS, 0.8F, 0.95F + level.random.nextFloat() * 0.1F);
    }

    /** Open, bright motes rise from the pearl in it. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) == OPEN && random.nextInt(3) > 0)
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 1.05, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.04 + random.nextDouble() * 0.05, 0);
    }
}
