package io.github.rowena151.endoverhaul.under;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * Abyss Moss (plan "Deep layer"): the cyan moss on deep slab tops. It glows (light 6 by default) while the dragons above live
 * and dulls (light 2) when they are gone; either way any block light stops hostile spawns in the End (its monster light
 * limit is 0). Landing on it takes {@code deepLayer.abyssMossFallCut} of the fall damage away. It smelts into Cyan Dye.
 */
public class AbyssMossBlock extends Block {
    public static final MapCodec<AbyssMossBlock> CODEC = simpleCodec(AbyssMossBlock::new);

    public AbyssMossBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(TearspoutBlock.QUIET, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(TearspoutBlock.QUIET);
    }

    /** {@code deepLayer.abyssMossLight} alive, {@code abyssMossLightQuiet} quiet (read once, when block states are cached). */
    public static int light(BlockState s) {
        return s.getValue(TearspoutBlock.QUIET) ? UnderConfig.abyssMossLightQuiet() : UnderConfig.abyssMossLight();
    }

    /** Laid where it is quiet (or outside the End) it is dull at once, not bright until its first random tick. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(TearspoutBlock.QUIET, ctx.getLevel() instanceof ServerLevel level && DeepLife.quiet(level, ctx.getClickedPos()));
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        boolean quiet = DeepLife.quiet(level, pos);
        if (quiet != state.getValue(TearspoutBlock.QUIET) && !io.github.rowena151.endoverhaul.life.LifeCatchup.holds(level, pos)) level.setBlock(pos, state.setValue(TearspoutBlock.QUIET, quiet), Block.UPDATE_ALL);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity e, float fallDistance) {
        e.causeFallDamage(fallDistance, (float) (1.0 - UnderConfig.abyssMossFallCut()), level.damageSources().fall());
    }
}
