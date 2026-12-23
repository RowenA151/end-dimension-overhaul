package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.KelpBellConfig;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;

/**
 * What creeps over the Void Kelp Forest's floor between its stalks (Dec 23), which was bare End Stone. <b>Runners</b>: the
 * stems the kelp spreads by, each out of the ground, over downwind in one wide arch with a curtain of tendrils to walk
 * through, and back in. <b>Young kelp</b>: little stalks three or four blocks high in twos and threes, hung round with
 * tendrils, most of them in the clearings. All of it lands in its own chunk, like the kelp over it.
 */
public final class KelpFloor {
    private KelpFloor() {}

    private static final long SALT = 0x37D2A96B0E4F18C5L;

    static boolean grow(WorldGenLevel level, long seed, int x0, int z0, boolean grove) {
        SplittableRandom r = new SplittableRandom(GroundMath.hash(seed ^ SALT, x0, 0, z0));
        double wind = Math.toRadians(OpenLandConfig.windDegrees());
        boolean any = false;
        for (double left = KelpBellConfig.runnersPerChunk(); r.nextDouble() < left; left--) {
            // it starts on the chunk's upwind side, to have room to run
            int x = x0 + clamp(8 - Math.cos(wind) * 6 + (r.nextDouble() - 0.5) * 8), z = z0 + clamp(8 - Math.sin(wind) * 6 + (r.nextDouble() - 0.5) * 8);
            BlockPos from = KelpCrownFeature.foot(level, x, z);
            if (from != null) any |= runner(level, from, wind + (r.nextDouble() - 0.5) * 1.2, r.nextLong()) > 0;
        }
        for (double left = KelpBellConfig.youngPerChunk() * (grove ? 0.6 : 1.4); r.nextDouble() < left; left--) {
            int cx = x0 + 3 + r.nextInt(10), cz = z0 + 3 + r.nextInt(10);
            for (int k = 2 + r.nextInt(2); k > 0; k--) {
                BlockPos foot = KelpCrownFeature.foot(level, cx + r.nextInt(7) - 3, cz + r.nextInt(7) - 3);
                if (foot != null) any |= young(level, foot, wind, r.nextLong()) > 0;
            }
        }
        return any;
    }

    private static int clamp(double at) {
        return (int) Math.max(1, Math.min(14, Math.round(at)));
    }

    /**
     * A runner from the End Stone at {@code from}: one wide arch heading {@code way} (radians), its far end in the ground too. Every
     * block touches the last by a face. Returns the blocks placed, 0 where it would leave its chunk or something is
     * in the way. Any level: public for game tests.
     */
    public static int runner(LevelAccessor level, BlockPos from, double way, long roll) {
        SplittableRandom r = new SplittableRandom(roll);
        List<BlockPos> stem = new ArrayList<>(List.of(from)), hang = new ArrayList<>();
        int span = 9 + r.nextInt(3), high = 4 + r.nextInt(2), x = from.getX(), z = from.getZ(), y = from.getY();
        double sway = (r.nextDouble() - 0.5) * 3;
        BlockPos far = ground(level, (int) Math.round(x + Math.cos(way) * span), y, (int) Math.round(z + Math.sin(way) * span));
        if (far == null || Math.abs(far.getY() - y) > 3 || far.getX() >> 4 != x >> 4 || far.getZ() >> 4 != z >> 4) return 0;
        for (int k = 1; k <= span * 2; k++) { // half a block a step
            double t = k / (span * 2.0), bow = sway * Math.sin(Math.PI * t);
            int nx = (int) Math.round(from.getX() + Math.cos(way) * span * t - Math.sin(way) * bow), nz = (int) Math.round(from.getZ() + Math.sin(way) * span * t + Math.cos(way) * bow);
            if (k == span * 2) {
                nx = far.getX();
                nz = far.getZ();
            }
            if (nx >> 4 != from.getX() >> 4 || nz >> 4 != from.getZ() >> 4) return 0;
            int ny = (int) Math.round(from.getY() + (far.getY() - from.getY()) * t + high * Math.pow(Math.sin(Math.PI * t), 0.8));
            // across at the higher of the two heights, one axis at a time, so it stays joined
            while (y < ny) stem.add(new BlockPos(x, ++y, z));
            if (nx != x && nz != z) stem.add(new BlockPos(nx, y, z));
            if (nx != x || nz != z) stem.add(new BlockPos(x = nx, y, z = nz));
            while (y > ny) stem.add(new BlockPos(x, --y, z));
            BlockPos under = ground(level, x, from.getY(), z);
            if (under != null && y - under.getY() >= 4 && r.nextInt(4) > 0) hang.add(new BlockPos(x, y - 1, z));
        }
        for (BlockPos p : stem) {
            var s = level.getBlockState(p);
            if (!s.isAir() && !s.is(Blocks.END_STONE)) return 0;
        }
        for (BlockPos p : stem) level.setBlock(p, KelpCrownFeature.mat(), 2);
        int n = stem.size();
        for (BlockPos p : hang) if (level.getBlockState(p).isAir()) n += KelpCrownFeature.strand(level, SALT, p, 1 + r.nextInt(high), KelpBellConfig.podChance());
        return n;
    }

    /** The End Stone top of column (x, z) near height {@code y} with open air over it, or null. */
    private static BlockPos ground(LevelAccessor level, int x, int y, int z) {
        for (int g = y + 2; g >= y - 5; g--) {
            BlockPos p = new BlockPos(x, g, z);
            if (level.getBlockState(p).isAir()) continue;
            return level.getBlockState(p).is(Blocks.END_STONE) && level.getBlockState(p.above()).isAir() ? p : null;
        }
        return null;
    }

    /**
     * One young kelp from the End Stone at {@code foot}: a short stalk under a small head that nods downwind, tendrils falling
     * round it to the ground. Returns the blocks placed (0 without room). Any level: public for game tests.
     */
    public static int young(LevelAccessor level, BlockPos foot, double wind, long roll) {
        SplittableRandom r = new SplittableRandom(roll);
        int tall = 3 + r.nextInt(2);
        Direction nod = Direction.getNearest(Math.cos(wind), 0, Math.sin(wind));
        for (int y = 1; y <= tall + 1; y++) if (!level.getBlockState(foot.above(y)).isAir()) return 0;
        for (int y = 1; y <= tall; y++) level.setBlock(foot.above(y), KelpCrownFeature.mat(), 2);
        int n = tall;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos leaf = foot.above(d == nod ? tall : tall - 1).relative(d);
            boolean own = leaf.getX() >> 4 == foot.getX() >> 4 && leaf.getZ() >> 4 == foot.getZ() >> 4;
            if (!own || d == nod.getOpposite() || !level.getBlockState(leaf).isAir()) continue;
            level.setBlock(leaf, KelpCrownFeature.mat(), 2);
            n += 1 + KelpCrownFeature.strand(level, SALT, leaf.below(), 1 + r.nextInt(tall), KelpBellConfig.podChance());
        }
        return n;
    }
}
