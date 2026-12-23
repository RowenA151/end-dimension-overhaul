package io.github.rowena151.endoverhaul.patchbiome;

import static io.github.rowena151.endoverhaul.patchbiome.DuskcapFeature.put;

import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What breaks up the Duskcap Forest's floor (Dec 23), one at most to a chunk and in place of its giants, so the caps open
 * over it: an old giant that has come down, its hollow stem lying where you can walk through it, or a fairy ring, sprouts
 * standing in a circle on mycelium with Spore Puffs in its middle. Both lie whole inside their own chunk: a neighbour not
 * yet roughened would take what reaches into it for its ground.
 */
public final class DuskcapFloor {
    private DuskcapFloor() {}

    /** Length of a fallen stem past its stump, and the radius of its cap. */
    private static final int LENGTH = 9, CAP = 5;

    /** The middling height of the land under columns lx0..lx1, lz0..lz1 of the chunk, or MIN_VALUE where a tenth of it is no land or most of it does not lie within {@code steep} blocks. */
    private static int level(PatchLand land, int lx0, int lz0, int lx1, int lz1, int steep) {
        int all = (lx1 - lx0 + 1) * (lz1 - lz0 + 1), n = 0;
        int[] tops = new int[all];
        for (int x = lx0; x <= lx1; x++)
            for (int z = lz0; z <= lz1; z++) if (land.top(x, z) != Integer.MIN_VALUE) tops[n++] = land.top(x, z);
        if (n < all * 0.9) return Integer.MIN_VALUE;
        Arrays.sort(tops, 0, n);
        return tops[n * 9 / 10] - tops[n / 10] > steep ? Integer.MIN_VALUE : tops[n / 2];
    }

    /** A fallen giant in the chunk, along one of its axes, if the ground there lies level enough. */
    static boolean fallen(WorldGenLevel level, RandomSource r, PatchLand land) {
        if (land.inner(3).size() < 75) return false;
        boolean alongX = r.nextBoolean();
        int side = 5 + r.nextInt(3); // the stem's first of four rows
        int ground = alongX ? level(land, 1, side, 14, side + 3, 3) : level(land, side, 1, side + 3, 14, 3);
        if (ground == Integer.MIN_VALUE) return false;
        Direction way = Direction.get(r.nextBoolean() ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE, alongX ? Direction.Axis.X : Direction.Axis.Z);
        int start = way.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 0 : 15;
        lay(level, r, new BlockPos(land.x0 + (alongX ? start : side), ground + 1, land.z0 + (alongX ? side : start)), way);
        return true;
    }

    /**
     * Lays a fallen giant from {@code at}, the lowest corner of its broken foot over the ground, {@code way} for 16 blocks:
     * the stump, a gap, the hollow stem and the cap on its edge. The stem is four wide, across toward the positive side.
     * Public for game tests.
     */
    public static void lay(WorldGenLevel level, RandomSource r, BlockPos at, Direction way) {
        Direction across = way.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        BlockState stem = DuskcapFeature.stem(), lying = stem.setValue(RotatedPillarBlock.AXIS, way.getAxis());
        // the stump, torn off at uneven heights
        for (int a = 0; a < 3; a++)
            for (int b = 0; b < 4; b++) {
                boolean heart = a == 1 && (b == 1 || b == 2);
                int tall = heart ? 1 : 1 + r.nextInt(3);
                BlockPos foot = at.relative(way, a).relative(across, b);
                for (int k = 0; k < tall; k++) put(level, foot.above(k), stem);
                down(level, foot, stem);
            }
        // the stem: a tube two blocks wide and high inside, its floor in the ground, its roof fallen in here and there
        int from = 4;
        for (int a = from; a < from + LENGTH; a++)
            for (int b = 0; b < 4; b++) {
                BlockPos p = at.relative(way, a).relative(across, b);
                boolean wall = b == 0 || b == 3, end = a == from || a == from + LENGTH - 1;
                if (wall) {
                    for (int k = 0; k < 2; k++) if (!end || r.nextInt(3) > 0) put(level, p.above(k), lying);
                    down(level, p, lying);
                } else {
                    clear(level, p);
                    clear(level, p.above());
                    if (r.nextDouble() < (end ? 0.4 : 0.85)) put(level, p.above(2), lying);
                }
            }
        // the cap, stood on its edge past the stem's end, crown outward
        int first = from + LENGTH;
        for (int a = 0; a < 3; a++) {
            double outer = CAP * Math.sqrt(1 - a / 3.0) + 0.3, inner = a == 2 ? -1 : CAP * Math.sqrt(1 - (a + 1) / 3.0) - 0.7;
            for (int b = -CAP; b <= CAP; b++)
                for (int k = -1; k <= 2 * CAP; k++) {
                    double d = Math.hypot(b, k - CAP + 2.0);
                    if (d > outer || d < inner) continue;
                    if (d < 1.6 && a < 2) continue;
                    BlockPos p = at.relative(way, first + a).relative(across, 1 + b).above(k);
                    if (a == 0 && d > CAP - 0.6 && r.nextInt(4) == 0) continue; // a ragged rim
                    put(level, p, DuskcapFeature.cap());
                }
        }
        // sprouts have come up on it, and in its shade
        for (int a = 0; a < 16; a++)
            for (int b = -1; b <= 4; b++) {
                if (r.nextInt(4) > 0) continue;
                BlockPos p = at.relative(way, a).relative(across, b).above(4);
                for (int k = 0; k < 7 && level.getBlockState(p.below()).isAir(); k++) p = p.below();
                BlockState under = level.getBlockState(p.below());
                if (level.getBlockState(p).isAir() && (under.is(ModPatchBiomes.DUSKCAP_STEM.get()) || under.is(Blocks.END_STONE) || under.is(Blocks.MYCELIUM)))
                    level.setBlock(p, DuskcapFeature.sprout(1 + r.nextInt(3)), Block.UPDATE_CLIENTS);
            }
    }

    /** Fills down from {@code foot} to the ground, a few blocks at most. */
    private static void down(WorldGenLevel level, BlockPos foot, BlockState s) {
        for (int k = 1; k <= 3 && put(level, foot.below(k), s); k++) {}
        DuskcapFeature.root(level, foot);
    }

    /** Opens the way through the stem where the ground rises into it. */
    private static void clear(WorldGenLevel level, BlockPos p) {
        BlockState was = level.getBlockState(p);
        if (was.is(Blocks.END_STONE) || was.is(Blocks.MYCELIUM)) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /** A fairy ring in the chunk, if the ground there lies level enough. */
    static boolean ring(WorldGenLevel level, RandomSource r, PatchLand land) {
        double rad = 4.6 + r.nextDouble() * 1.6;
        if (land.inner(3).size() < 75 || level(land, 2, 2, 13, 13, 2) == Integer.MIN_VALUE) return false;
        int mx = 7 + r.nextInt(2), mz = 7 + r.nextInt(2), puffs = 0;
        double lean = r.nextDouble() * Math.PI, flat = 0.86 + 0.14 * r.nextDouble();
        for (int lx = 0; lx < 16; lx++)
            for (int lz = 0; lz < 16; lz++) {
                int y = land.top(lx, lz);
                if (y == Integer.MIN_VALUE) continue;
                double dx = lx - mx, dz = lz - mz, u = dx * Math.cos(lean) + dz * Math.sin(lean), v = -dx * Math.sin(lean) + dz * Math.cos(lean);
                double d = Math.hypot(u, v / flat);
                if (d > rad + 1.2) continue;
                BlockPos at = new BlockPos(land.x0 + lx, y + 1, land.z0 + lz);
                boolean onRing = Math.abs(d - rad) < 0.62;
                if (!level.getBlockState(at).isAir()) continue;
                // the mycelium feeds outward: thick under the ring, worn away behind it
                if (r.nextDouble() < (onRing ? 0.85 : d < 1.8 ? 0.8 : d < rad ? 0.2 : 0.3) && !DuskcapFeature.stepped(level, land.x0 + lx, y, land.z0 + lz))
                    level.setBlock(at.below(), Blocks.MYCELIUM.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (onRing && r.nextDouble() < 0.92) level.setBlock(at, DuskcapFeature.sprout(2 + r.nextInt(2)), Block.UPDATE_CLIENTS);
                else if (d < 1.8 && puffs < 3 && r.nextInt(3) == 0) {
                    level.setBlock(at, ModPatchBiomes.SPORE_PUFF.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                    puffs++;
                }
            }
        return true;
    }
}
