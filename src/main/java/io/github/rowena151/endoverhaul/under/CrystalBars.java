package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.Tune;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Amethyst that rings a note of its own ({@link Tune}), wherever it stands: a bar, up to six blocks upright with crystal grown on
 * its end, or a chime, one block hung from a chain. The shorter the higher. A Chime Warren's are the First's.
 */
public final class CrystalBars {
    private CrystalBars() {}

    /** Ticks before the same bar rings again: an arrow or a rocket held against it touches it every tick. */
    private static final int REST = 3;
    private static final Map<Level, Map<Long, Long>> RUNG = new WeakHashMap<>();

    /** The bar or chime at {@code foot}, its lowest block, {@code tall} blocks of amethyst; {@code length} is what it rings by, its chain counted in. */
    public record Bar(BlockPos foot, int tall, int length) {
        long[] cells() {
            long[] out = new long[tall];
            for (int i = 0; i < tall; i++) out[i] = foot.above(i).asLong();
            return out;
        }
    }

    /** What rings when the block at {@code pos} is touched, or null when that is no bar and no chime. */
    public static Bar at(BlockGetter level, BlockPos pos) {
        BlockState b = level.getBlockState(pos);
        if (b.getBlock() instanceof AmethystClusterBlock && b.getValue(AmethystClusterBlock.FACING) == Direction.UP) pos = pos.below();
        if (!amethyst(level, pos)) return null;
        BlockPos lo = pos, hi = pos;
        while (pos.getY() - lo.getY() < Tune.LONGEST && amethyst(level, lo.below())) lo = lo.below();
        while (hi.getY() - pos.getY() < Tune.LONGEST && amethyst(level, hi.above())) hi = hi.above();
        int tall = hi.getY() - lo.getY() + 1;
        if (tall > Tune.LONGEST) return null;
        BlockState on = level.getBlockState(hi.above());
        if (on.getBlock() instanceof AmethystClusterBlock && on.getValue(AmethystClusterBlock.FACING) == Direction.UP) return new Bar(lo, tall, tall);
        if (tall > 1) return null;
        int length = 1;
        while (length <= Tune.LONGEST && chain(level, hi.above(length))) length++;
        return length == 1 || length > Tune.LONGEST ? null : new Bar(lo, 1, length);
    }

    /** A bar that has lost the crystal on its end: {@code foot} up as far as it still stands, or null. */
    public static Bar bare(BlockGetter level, BlockPos foot) {
        int tall = 0;
        while (tall <= Tune.LONGEST && amethyst(level, foot.above(tall))) tall++;
        return tall == 0 || tall > Tune.LONGEST ? null : new Bar(foot, tall, tall);
    }

    private static boolean amethyst(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.AMETHYST_BLOCK);
    }

    private static boolean chain(BlockGetter level, BlockPos pos) {
        BlockState b = level.getBlockState(pos);
        return b.is(Blocks.CHAIN) && b.getValue(ChainBlock.AXIS) == Direction.Axis.Y;
    }

    /** Rings it from {@code from}; false while it still shakes from the last touch. */
    static boolean ring(ServerLevel level, Bar bar, BlockPos from) {
        long now = level.getGameTime();
        Map<Long, Long> rung = RUNG.computeIfAbsent(level, k -> new HashMap<>());
        if (rung.size() > 256) rung.values().removeIf(t -> t <= now);
        Long until = rung.get(bar.foot().asLong());
        if (until != null && until > now) return false;
        rung.put(bar.foot().asLong(), now + REST);
        sound(level, from, bar.length(), bar.cells(), DungeonConfig.tuneGlow(), 1, 1.5F);
        return true;
    }

    /** The note of something {@code length} blocks long, and its light through {@code cells} for {@code hold} ticks. */
    public static void sound(ServerLevel level, BlockPos at, int length, long[] cells, int hold, float glow, float volume) {
        CrystalChoir.light(level, at, cells, hold, glow);
        CrystalChoir.note(level, at, Tune.pitch(length), volume);
    }
}
