package io.github.rowena151.endoverhaul.pinstone;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.joml.Vector3f;

/**
 * Pinstone (docs/19): end stone that stopped moving under a dragon's island. Nothing teleports within
 * {@code pinstone.radius} blocks of it ({@link Pinstone}); a redstone signal switches its field off (POWERED), like a
 * lamp. It drops itself and nothing else. While its field is on, a few motes hang still round it: the one still thing.
 */
public class PinstoneBlock extends io.github.rowena151.endoverhaul.block.TooltipBlock {
    public static final MapCodec<PinstoneBlock> CODEC = simpleCodec(PinstoneBlock::new);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final DustParticleOptions MOTE = new DustParticleOptions(new Vector3f(0.62F, 0.56F, 0.78F), 0.6F);

    public PinstoneBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(POWERED);
    }

    /** Whether this state's field is on (no redstone signal). */
    public static boolean active(BlockState s) {
        return s.getBlock() instanceof PinstoneBlock && !s.getValue(POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(POWERED, ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, BlockPos fromPos, boolean moving) {
        if (level.isClientSide) return;
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) level.setBlock(pos, state.setValue(POWERED, powered), 2);
    }

    /** Now and then a mote hangs still beside an open face while the field is on. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED) || random.nextInt(3) != 0) return;
        double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 2.6;
        double y = pos.getY() + 0.5 + (random.nextDouble() - 0.5) * 2.6;
        double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 2.6;
        BlockPos at = BlockPos.containing(x, y, z);
        if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) return;
        level.addParticle(MOTE, x, y, z, 0, 0, 0);
    }
}
