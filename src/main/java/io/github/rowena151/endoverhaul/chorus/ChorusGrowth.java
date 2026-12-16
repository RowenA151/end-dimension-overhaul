package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.registry.ModChorus;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChorusFlowerBlock;

/**
 * Grows a whole chorus plant of any type at once (world gen, a sprout given bone meal, a pith tree's joints). Plain
 * chorus is vanilla's own generator; stable chorus grows its candelabra; unstable chorus grows vanilla's shape with
 * its own blocks. Writes only within {@code spread} blocks sideways of {@code pos}, so it is world-gen safe.
 */
public final class ChorusGrowth {
    private ChorusGrowth() {}

    /**
     * Grows a plant of {@code type} whose first stem is at {@code pos} (air; the soil or a Pith Joint below). Returns
     * whether anything grew.
     */
    public static boolean grow(LevelAccessor level, BlockPos pos, RandomSource r, int spread, ChorusType type) {
        if (!level.isEmptyBlock(pos)) return false;
        switch (type) {
            case PLAIN -> ChorusFlowerBlock.generatePlant(level, pos, r, Math.max(1, spread));
            case STABLE -> {
                if (StabilisedChorusFlowerBlock.generate(level, pos.below())) untend(level, pos);
                else
                    level.setBlock(pos, ModChorus.STABILISED_CHORUS_FLOWER.get().defaultBlockState()
                            .setValue(ChorusFlowerBlock.AGE, StabilisedChorusFlowerBlock.RIPE), Block.UPDATE_CLIENTS);
            }
            case UNSTABLE -> unstable(level, pos, r, Math.max(1, spread));
        }
        return true;
    }

    /**
     * A candelabra grown from a sprout or a tree is not a Crawler's work: generate marks blocks grown on a live level
     * outside stable space as tended (plain fruit), so clear that over the shape it can have grown.
     */
    private static void untend(LevelAccessor level, BlockPos pos) {
        int h = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.stabilisedTrunk() + 4;
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, h, 1))) {
            var s = level.getBlockState(q);
            if (s.is(ModChorus.STABILISED_CHORUS_FLOWER.get()) && s.getValue(StabilisedChorusFlowerBlock.TENDED))
                level.setBlock(q, s.setValue(StabilisedChorusFlowerBlock.TENDED, false), Block.UPDATE_CLIENTS);
            else if (s.is(ModChorus.STABILISED_CHORUS_PLANT.get()) && s.getValue(StabilisedChorusPlantBlock.TENDED))
                level.setBlock(q, s.setValue(StabilisedChorusPlantBlock.TENDED, false), Block.UPDATE_CLIENTS);
        }
    }

    /** Vanilla's ChorusFlowerBlock.generatePlant with Unstable Chorus blocks, the shapes set once all is placed. */
    private static void unstable(LevelAccessor level, BlockPos pos, RandomSource r, int spread) {
        List<BlockPos> stems = new ArrayList<>();
        set(level, pos, stems);
        recurse(level, pos, r, pos, spread, 0, stems);
        for (BlockPos p : stems)
            if (level.getBlockState(p).is(ModChorus.UNSTABLE_CHORUS_PLANT.get()))
                level.setBlock(p, UnstableChorusPlantBlock.connections(level, p, level.getBlockState(p)), Block.UPDATE_CLIENTS);
    }

    private static void set(LevelAccessor level, BlockPos p, List<BlockPos> stems) {
        level.setBlock(p, ModChorus.UNSTABLE_CHORUS_PLANT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        stems.add(p.immutable());
    }

    private static boolean emptyAround(LevelAccessor level, BlockPos p, Direction except) {
        for (Direction d : Direction.Plane.HORIZONTAL) if (d != except && !level.isEmptyBlock(p.relative(d))) return false;
        return true;
    }

    private static void recurse(LevelAccessor level, BlockPos branch, RandomSource r, BlockPos origin, int spread, int depth, List<BlockPos> stems) {
        int up = r.nextInt(4) + 1 + (depth == 0 ? 1 : 0);
        for (int j = 0; j < up; j++) {
            BlockPos p = branch.above(j + 1);
            if (!emptyAround(level, p, null) || !level.isEmptyBlock(p)) return;
            set(level, p, stems);
        }
        boolean branched = false;
        if (depth < 4) {
            int n = r.nextInt(4) + (depth == 0 ? 1 : 0);
            for (int k = 0; k < n; k++) {
                Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
                BlockPos p = branch.above(up).relative(d);
                if (Math.abs(p.getX() - origin.getX()) < spread && Math.abs(p.getZ() - origin.getZ()) < spread && level.isEmptyBlock(p)
                        && level.isEmptyBlock(p.below()) && emptyAround(level, p, d.getOpposite())) {
                    branched = true;
                    set(level, p, stems);
                    recurse(level, p, r, origin, spread, depth + 1, stems);
                }
            }
        }
        if (!branched) // the top stem becomes the ripe tip, as in vanilla
            level.setBlock(branch.above(up), ModChorus.UNSTABLE_CHORUS_FLOWER.get().defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5), Block.UPDATE_CLIENTS);
    }
}
