package io.github.rowena151.endoverhaul.fen;

import io.github.rowena151.endoverhaul.bloom.GroveFloorBlock;
import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.terrain.BreathFen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fen Ash (docs/20): a thin grey layer that settles on a dead Breath Fen's floor. Where the spot has life again it blows
 * away on random ticks ({@code breathFen.ashClearChance}).
 */
public class FenAshBlock extends GroveFloorBlock {
    public FenAshBlock(Properties properties) {
        super(properties, Block.box(0, 0, 0, 16, 1, 16), null);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() >= FenConfig.ashClearChance() || io.github.rowena151.endoverhaul.life.LifeCatchup.holds(level, pos)) return; // the dice before the life lookup
        if (BreathFen.look(FenLife.life(level, pos), FenConfig.deadLife(), FenConfig.aliveLife()) == BreathFen.Look.ALIVE)
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    /** One random tick's work at {@code life}: blown away where the fen is alive. Public for game tests. */
    public static void settle(ServerLevel level, BlockPos pos, double life, RandomSource random) {
        if (BreathFen.look(life, FenConfig.deadLife(), FenConfig.aliveLife()) == BreathFen.Look.ALIVE && random.nextDouble() < FenConfig.ashClearChance())
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }
}
