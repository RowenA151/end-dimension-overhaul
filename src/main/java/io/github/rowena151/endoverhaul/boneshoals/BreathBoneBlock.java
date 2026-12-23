package io.github.rowena151.endoverhaul.boneshoals;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * A bone with the dragon's breath still in it. In a fallen dragon's chest and throat it breathes with the dragon ({@link BoneBreath}), which
 * breathes only while it has some. Set down anywhere else it breathes by itself, out of its open end ({@link BreathBones}): every
 * {@code breathBone.every} ticks, or on a redstone signal; while the signal stays it holds its breath. It has no block entity: a scheduled
 * tick wakes it.
 */
public class BreathBoneBlock extends DirectionalBlock {
    public static final MapCodec<BreathBoneBlock> CODEC = simpleCodec(BreathBoneBlock::new);
    public static final BooleanProperty BREATHING = BooleanProperty.create("breathing"), POWERED = BlockStateProperties.POWERED;

    public BreathBoneBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(BREATHING, false).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, BREATHING, POWERED);
    }

    public static int light(BlockState s) {
        return s.getValue(BREATHING) ? BoneShoalsConfig.boneBreathingLight() : BoneShoalsConfig.boneLight();
    }

    /** Its open end toward whoever sets it down, as a Dispenser's. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getNearestLookingDirection().getOpposite()).setValue(POWERED, ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        return s.setValue(FACING, m.mirror(s.getValue(FACING)));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) level.scheduleTick(pos, this, wait(level.random));
    }

    private static int wait(RandomSource r) {
        int every = BoneShoalsConfig.boneEvery();
        return every * 3 / 4 + r.nextInt(every / 2 + 1); // many together don't breathe as one
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, BlockPos fromPos, boolean moved) {
        if (!(level instanceof ServerLevel server)) return;
        boolean on = level.hasNeighborSignal(pos);
        if (on == state.getValue(POWERED)) return;
        level.setBlock(pos, state.setValue(POWERED, on), Block.UPDATE_CLIENTS);
        if (on) BreathBones.breathe(server, pos, false);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (BoneBreath.inADragon(level, pos)) return; // put back: it breathes with the dragon again
        level.scheduleTick(pos, this, wait(r));
        if (BreathBones.breathing(level, pos)) return;
        if (state.getValue(BREATHING)) level.setBlock(pos, state = state.setValue(BREATHING, false), Block.UPDATE_CLIENTS); // left so by a server that stopped
        if (!state.getValue(POWERED)) BreathBones.breathe(level, pos, true);
    }

    /** A wisp of breath seeps out of its open end. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(state.getValue(BREATHING) ? 1 : 3) != 0) return;
        Direction d = state.getValue(FACING);
        if (level.getBlockState(pos.relative(d)).isSolidRender(level, pos.relative(d))) return;
        double x = pos.getX() + 0.5 + d.getStepX() * 0.6 + (d.getStepX() == 0 ? r.nextDouble() * 0.4 - 0.2 : 0), y = pos.getY() + 0.5 + d.getStepY() * 0.6 + (d.getStepY() == 0 ? r.nextDouble() * 0.4 - 0.2 : 0),
                z = pos.getZ() + 0.5 + d.getStepZ() * 0.6 + (d.getStepZ() == 0 ? r.nextDouble() * 0.4 - 0.2 : 0);
        level.addParticle(ModWeather.ABYSS_BREATH.get(), x, y, z, d.getStepX() * 0.03, d.getStepY() * 0.03 + 0.005, d.getStepZ() * 0.03);
    }
}
