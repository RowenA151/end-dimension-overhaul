package io.github.rowena151.endoverhaul.fen;

import io.github.rowena151.endoverhaul.life.LifeRules;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.terrain.FenPool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What stands up off a Breath Fen's floor (Dec 23): hummocks of moss, dry steps through the wet, and old willow trunks that
 * have come down across a pool and can be walked over. Each lies whole inside its chunk.
 */
public final class FenGrowth {
    private FenGrowth() {}

    /**
     * A hummock round column (cx, cz) of the chunk at (x0, z0), a block high or two, moss over End Stone, carpet creeping out
     * round it. Only over columns on the middle one's own terrace, so it never climbs a step. {@code floors} (index dx * 16 + dz)
     * is raised with it.
     */
    static boolean hummock(LevelAccessor level, RandomSource r, int x0, int z0, int[] floors, int cx, int cz, boolean alive) {
        int base = floors[cx * 16 + cz];
        double rad = 1.4 + r.nextDouble() * 1.6, turn = r.nextDouble() * Math.PI, flat = 0.65 + 0.35 * r.nextDouble();
        int reach = (int) Math.ceil(rad + 1.2);
        if (base == Integer.MIN_VALUE || cx < reach || cz < reach || cx > 15 - reach || cz > 15 - reach) return false;
        for (int i = -reach; i <= reach; i++)
            for (int j = -reach; j <= reach; j++) {
                double u = i * Math.cos(turn) + j * Math.sin(turn), v = (j * Math.cos(turn) - i * Math.sin(turn)) / flat, d = Math.hypot(u, v);
                int k = (cx + i) * 16 + cz + j;
                if (d > rad + 1.2 || floors[k] != base) continue;
                BlockPos ground = new BlockPos(x0 + cx + i, base, z0 + cz + j);
                if (!level.getBlockState(ground).isSolid()) continue;
                int up = d > rad ? 0 : rad > 2.3 && d < rad * 0.4 ? 2 : 1;
                if (up == 0) {
                    if (alive && r.nextInt(3) > 0 && level.getBlockState(ground.above()).isAir()) level.setBlock(ground.above(), ModGround.BREATH_MOSS_CARPET.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                    continue;
                }
                for (int y = 0; y < up; y++) level.setBlock(ground.above(y), Blocks.END_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                BlockPos top = ground.above(up);
                if (alive) level.setBlock(top, ModBloom.BREATH_MOSS.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                else {
                    level.setBlock(top, Blocks.END_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    level.setBlock(top.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    LifeRules.layDeadFenFloor(level, top, Block.UPDATE_CLIENTS);
                }
                floors[k] = base + up;
            }
        return true;
    }

    /**
     * An old trunk across the pool, from bank to bank over its widest reach, a block over the tears, with moss on it here
     * and there while the fen lives. {@code ground} is each column's top block; false where no two banks lie level and
     * near enough; {@code foot} is the column of the pool's willow (-1: none), which it keeps off. Public for game tests.
     */
    public static boolean trunk(LevelAccessor level, RandomSource r, int x0, int z0, FenPool.Shape pool, int[] ground, int foot, boolean alive) {
        int best = 0, from = 0, row = 0;
        boolean alongX = false;
        for (int way = 0; way < 2; way++)
            for (int c = 1; c < 15; c++) {
                int start = -1;
                for (int a = 1; a < 16; a++) {
                    boolean wet = way == 0 ? pool.wet(a, c) : pool.wet(c, a);
                    if (wet && start < 0) start = a;
                    if (wet || start < 0) continue;
                    int span = a - start;
                    if (span > best && span >= 3 && span <= 10 && start >= 2 && a <= 13 && bank(ground, pool, way == 0, start - 1, c) && bank(ground, pool, way == 0, start - 2, c)
                            && bank(ground, pool, way == 0, a, c) && bank(ground, pool, way == 0, a + 1, c)
                            && (foot < 0 || Math.abs((way == 0 ? foot % 16 : foot / 16) - c) > 1)) {
                        best = span;
                        from = start - 2;
                        row = c;
                        alongX = way == 0;
                    }
                    start = -1;
                }
            }
        if (best == 0) return false;
        BlockState log = ModChorusWood.CHORUS_PITH.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
        int y = pool.level() + 1;
        for (int a = from; a < from + best + 4; a++) if (!open(level, new BlockPos(x0 + (alongX ? a : row), y, z0 + (alongX ? row : a)))) return false;
        for (int a = from; a < from + best + 4; a++) {
            BlockPos p = new BlockPos(x0 + (alongX ? a : row), y, z0 + (alongX ? row : a));
            level.setBlock(p, log, Block.UPDATE_CLIENTS);
            if (alive && r.nextInt(3) == 0 && level.getBlockState(p.above()).isAir()) level.setBlock(p.above(), ModGround.BREATH_MOSS_CARPET.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        // the torn root end, a block up
        BlockPos root = new BlockPos(x0 + (alongX ? from : row), y + 1, z0 + (alongX ? row : from));
        level.setBlock(root, log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), Block.UPDATE_CLIENTS);
        return true;
    }

    private static boolean bank(int[] ground, FenPool.Shape pool, boolean alongX, int a, int c) {
        return ground[alongX ? a * 16 + c : c * 16 + a] == pool.level();
    }

    private static boolean open(LevelAccessor level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || s.is(ModGround.BREATH_MOSS_CARPET.get());
    }
}
