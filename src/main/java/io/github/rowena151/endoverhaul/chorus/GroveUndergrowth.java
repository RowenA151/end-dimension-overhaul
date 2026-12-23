package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.GroveConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.EyrieGen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The Chorus Grove between its full-grown trees (Dec 23): young Parasols, a thin stem under one small crown, and here and
 * there an old one that has come down, its geode split open in the stump, with more young ones up in the light it left.
 * Each stands or lies inside its own chunk, but for a little litter round a fallen one, and is rolled from the seed, apart from
 * the trees' own rolls. Whether there is room for it hangs on what already stands there.
 */
public final class GroveUndergrowth {
    private GroveUndergrowth() {}

    private static final long SALT = 0x51A7C3E9B26D0F84L;
    /** Blocks a fallen Parasol takes along its length: its stump, a gap, its trunk and what is left of its crown. */
    public static final int LENGTH = 14;

    static boolean place(WorldGenLevel level, ClusterLattice l, int cx, int cz) {
        int x0 = cx << 4, z0 = cz << 4;
        long seed = level.getSeed();
        if (!EyrieGen.clearForChorus(seed, x0 + 8, z0 + 8, 11) || CaveBiomeDensity.roofsMouth(l, x0 + 8, z0 + 8, 11)) return false;
        double depth = EndBiomes.groveDepth(l, x0 + 8.5, z0 + 8.5);
        if (depth <= 0) return false;
        RandomSource r = RandomSource.create(seed ^ SALT ^ (cx * 341873128712L + cz * 132897987541L));
        ChorusType type = ChorusTreeFeature.typeAt(l, x0 + 8.5, z0 + 8.5, r.nextDouble());
        var beams = io.github.rowena151.endoverhaul.city.LiftBeams.near(level, cx, cz);
        boolean fell = r.nextDouble() < GroveConfig.fallenChance() && depth >= GroveConfig.canopyMinDepth() && ElderPith.site(l, cx, cz) == null && beams.isEmpty() && fallen(level, r, x0, z0, type);
        double share = GroveConfig.youngPerChunk() * (fell ? 2.5 : 1);
        int n = (int) (share * 2 * r.nextDouble() + 0.5), grown = 0;
        for (int k = 0; k < n; k++) {
            int x = x0 + 3 + r.nextInt(10), z = z0 + 3 + r.nextInt(10);
            if (EndBiomes.zone(l, x + 0.5, z + 0.5) != EndZones.Zone.GROVE) continue;
            BlockPos ground = ground(level, x, z);
            if (ground != null && !io.github.rowena151.endoverhaul.city.LiftBeams.meets(beams, x, ground.getY(), z, 4, 10) && young(level, ground.above(), r, type)) grown++;
        }
        return fell || grown > 0;
    }

    /** The top block of the ground at (x, z), looked for down through crowns and plants; null where a tree or anything built stands there. */
    private static BlockPos ground(WorldGenLevel level, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), z);
        while (p.getY() > level.getMinBuildHeight() + 1 && through(level.getBlockState(p))) p.move(Direction.DOWN);
        BlockState s = level.getBlockState(p);
        return s.is(Blocks.END_STONE) || s.is(ModGround.END_GROUND) ? p.immutable() : null;
    }

    private static boolean through(BlockState s) {
        return ChorusTreeFeature.trunkSpace(s) || ChorusTreeFeature.overhead(s);
    }

    /**
     * A young Parasol on {@code base}, three to six blocks to its crown: one bend in a thin stem, one small crown. False
     * without room for it. Public for game tests.
     */
    public static boolean young(LevelAccessor level, BlockPos base, RandomSource r, ChorusType type) {
        int h = 3 + r.nextInt(4), bend = 1 + r.nextInt(h - 1), radius = h < 5 ? 1 : 2;
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(1, h + 1, 1)))
            if (p.getY() > base.getY() + 1 && !level.getBlockState(p).isAir() || p.getX() == base.getX() && p.getZ() == base.getZ() && !ChorusTreeFeature.trunkSpace(level.getBlockState(p))) return false;
        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        level.setBlock(base, ModChorusWood.CHORUS_PITH.get().defaultBlockState(), 2);
        BlockState limb = ModChorusWood.PITH_LIMB.get().defaultBlockState();
        BlockPos at = base;
        java.util.List<BlockPos> stem = new java.util.ArrayList<>();
        for (int k = 1; k < h; k++) {
            stem.add(at = at.above());
            if (k == bend) stem.add(at = at.relative(lean));
        }
        for (BlockPos p : stem) level.setBlock(p, limb, 2);
        ParasolTree.crown(level, at.above(), r, type, radius);
        ParasolTree.trim(level, at.above(), radius);
        for (BlockPos p : stem) level.setBlock(p, PithLimbBlock.joined(level, p, limb), 2);
        return true;
    }

    /** An old Parasol lying in the chunk along one axis, where the ground under it is level enough and clear of other trees. */
    private static boolean fallen(WorldGenLevel level, RandomSource r, int x0, int z0, ChorusType type) {
        Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        boolean alongX = way.getAxis() == Direction.Axis.X, up = way.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        int side = 4 + r.nextInt(8), n = 0;
        int[] tops = new int[LENGTH * 3];
        for (int a = 1; a <= LENGTH; a++)
            for (int b = -1; b <= 1; b++) {
                BlockPos g = ground(level, x0 + (alongX ? a : side + b), z0 + (alongX ? side + b : a));
                if (g == null) return false;
                tops[n++] = g.getY();
            }
        java.util.Arrays.sort(tops);
        if (tops[n - 1] - tops[0] > 3 || tops[n * 9 / 10] - tops[n / 10] > 2) return false;
        int start = up ? 1 : LENGTH;
        lay(level, r, new BlockPos(x0 + (alongX ? start : side), tops[n / 2] + 1, z0 + (alongX ? side : start)), way, type);
        return true;
    }

    /**
     * Lays an old great Parasol from {@code at}, the middle of its stump's near edge, {@code way} for {@link #LENGTH} blocks:
     * the torn stump with the geode open in it, the trunk's foot with the geode's other half, the thin leader and
     * what is left of the crown. Three wide. Public for game tests.
     */
    public static void lay(LevelAccessor level, RandomSource r, BlockPos at, Direction way, ChorusType type) {
        BlockState pith = ModChorusWood.CHORUS_PITH.get().defaultBlockState(), lying = pith.setValue(RotatedPillarBlock.AXIS, way.getAxis());
        BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState(), cluster = Blocks.AMETHYST_CLUSTER.defaultBlockState();
        Direction across = way.getClockWise();
        // the stump: a ring of wood of uneven height round the geode's floor
        BlockPos stump = at.relative(way);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos foot = stump.relative(d);
            int tall = d == way ? 1 : 1 + r.nextInt(3); // torn lowest on the side it fell to
            for (int k = 0; k < tall; k++) put(level, foot.above(k), pith);
            down(level, foot, pith);
        }
        put(level, stump, amethyst);
        down(level, stump, pith);
        put(level, stump.above(), cluster.setValue(AmethystClusterBlock.FACING, Direction.UP));
        // the foot of the trunk, a plus shape on its side: the geode shows in its broken end
        for (int a = 4; a < 8; a++) {
            BlockPos heart = at.relative(way, a).above();
            put(level, heart, a == 4 ? cluster.setValue(AmethystClusterBlock.FACING, way.getOpposite()) : a == 5 ? amethyst : lying);
            if (a == 4 && r.nextBoolean()) continue; // a splintered end
            put(level, heart.below(), lying);
            for (Direction d : new Direction[] {across, across.getOpposite()}) if (a > 4 || r.nextBoolean()) put(level, heart.relative(d), lying);
            if (a > 4) put(level, heart.above(), lying);
        }
        // the leader, lying on the ground, and the stub of a limb
        for (int a = 8; a < LENGTH; a++) put(level, at.relative(way, a), lying); // over a dip it lies free, like any log
        put(level, at.relative(way, 9).above(), pith);
        // the crown, stove in: fronds heaped round the leader's end, thinner outward
        BlockState frond = ModChorusWood.CHORUS_FRONDS.get().defaultBlockState().setValue(ChorusFrondsBlock.TYPE, type);
        for (int a = 9; a < LENGTH; a++)
            for (int b = -1; b <= 1; b++)
                for (int k = 0; k < 3; k++) {
                    BlockPos p = at.relative(way, a).relative(across, b).above(k);
                    boolean held = !ChorusTreeFeature.open(level.getBlockState(p.below())) || level.getBlockState(p.below()).is(ModChorusWood.CHORUS_FRONDS.get());
                    if (held && level.getBlockState(p).isAir() && r.nextDouble() < 0.85 - 0.3 * k - (a == 9 ? 0.4 : 0)) level.setBlock(p, frond, 2);
                }
        ChorusTreeFeature.litter(level, at.relative(way, LENGTH / 2), r, type, 6, EndOverhaulConfig.treeLitter());
    }

    private static boolean put(LevelAccessor level, BlockPos p, BlockState s) {
        return ChorusTreeFeature.trunkSpace(level.getBlockState(p)) && level.setBlock(p, s, 2);
    }

    /** Fills down from {@code foot} to the ground, two blocks at most. */
    private static void down(LevelAccessor level, BlockPos foot, BlockState s) {
        for (int k = 1; k <= 2 && put(level, foot.below(k), s); k++) {}
    }
}
