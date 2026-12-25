package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ground a creature's pastimes are tried and filmed on: a shelf {@link #DROP} blocks up with a brink on +x, a wall on -x,
 * a step, a boulder, a chorus plant, a patch of Breath Moss and a little pool of tears. Positions are from the middle of its top.
 */
public final class PastimeYard {
    private PastimeYard() {}

    public static final int DROP = 5, BRINK = 4, WALL = -5;

    /** Hands every block of it to {@code set}, the air over it too. */
    public static void lay(BiConsumer<BlockPos, BlockState> set) {
        BlockState stone = Blocks.END_STONE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(-12, -DROP - 1, -12, 12, 9, 12)) {
            int x = p.getX(), y = p.getY(), z = p.getZ();
            boolean wall = x <= WALL && y < 4, shelf = x <= BRINK && y < 0, bottom = y == -DROP - 1;
            set.accept(p.immutable(), wall || shelf || bottom ? stone : air);
        }
        set.accept(new BlockPos(-2, 0, 5), stone); // a boulder
        set.accept(new BlockPos(-3, 0, 5), stone);
        set.accept(new BlockPos(-3, 1, 5), stone);
        for (int x = 0; x < 3; x++) for (int z = 4; z < 6; z++) set.accept(new BlockPos(x, -1, z), ModBloom.BREATH_MOSS.get().defaultBlockState());
        for (int x = -4; x < -2; x++) for (int z = 8; z < 10; z++) set.accept(new BlockPos(x, -1, z), ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
        for (int y = 0; y < 3; y++) set.accept(new BlockPos(3, y, 6), Blocks.CHORUS_PLANT.defaultBlockState()
                .setValue(net.minecraft.world.level.block.PipeBlock.UP, true).setValue(net.minecraft.world.level.block.PipeBlock.DOWN, true));
        set.accept(new BlockPos(3, 3, 6), Blocks.CHORUS_FLOWER.defaultBlockState());
    }
}
