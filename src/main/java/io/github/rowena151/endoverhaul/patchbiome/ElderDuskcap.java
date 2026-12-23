package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.biomelife.WayfarerUrnFeature;
import io.github.rowena151.endoverhaul.config.DuskcapConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The Duskcap Forest's landmark (change plan Dec 20, Biome decisions: Duskcap Forest): one <b>Elder Duskcap</b> per
 * patch, in the chunk whose patch depth is the deepest of every chunk {@code duskcapForest.elderSpacingChunks} round
 * it (chunks whose middle is over the void don't count). A 3x3 stem 26-30 tall on a flared 5x5 foot, bracket caps up the stem (the bounce steps while the forest is lit),
 * a radius-10 cap with a drooping rim, and a Wayfarer's urn with an End Rod beside it on the crown. Placement is pure
 * seed and patch maths (cached per chunk), and the whole Elder stays within 12 blocks of a stem kept near its chunk's
 * middle, so this is safe on any world-gen thread.
 */
public final class ElderDuskcap {
    private ElderDuskcap() {}

    /** Forgets what is cached ({@link io.github.rowena151.endoverhaul.worldgen.WorldGenCaches}). */
    public static void clearCaches() {
        DEPTH.clear();
    }

    private static final Map<Long, Double> DEPTH = new ConcurrentHashMap<>();
    private static volatile long depthSeed;

    private static double depth(ClusterLattice l, int cx, int cz) {
        if (depthSeed != l.seed()) {
            DEPTH.clear();
            depthSeed = l.seed();
        }
        if (DEPTH.size() > 200_000) DEPTH.clear();
        long k = ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
        Double d = DEPTH.get(k);
        if (d == null) {
            d = EndBiomes.patchDepth(l, cx * 16 + 8.0, cz * 16 + 8.0, EndZones.Zone.MUSHROOM);
            // a chunk over the void can't hold the Elder (it would be lost), so the deepest chunk with land takes it
            if (d > 0 && io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, cx * 16 + 8, cz * 16 + 8)
                    < io.github.rowena151.endoverhaul.config.DuskcapConfig.elderMinLand()) d = -1.0;
            DEPTH.put(k, d);
        }
        return d;
    }

    /** Whether chunk (cx, cz) holds its patch's Elder: deep enough, and the deepest chunk within the spacing (ties by a seeded roll). */
    public static boolean holdsElder(ClusterLattice l, int cx, int cz) {
        if (!DuskcapConfig.elder()) return false;
        double d = depth(l, cx, cz);
        if (d < DuskcapConfig.elderMinDepth() || d <= 0) return false;
        int s = DuskcapConfig.elderSpacing();
        double tie = roll(l.seed(), cx, cz, 71);
        for (int i = -s; i <= s; i++)
            for (int j = -s; j <= s; j++) {
                if (i == 0 && j == 0) continue;
                double o = depth(l, cx + i, cz + j);
                if (o > d || o == d && roll(l.seed(), cx + i, cz + j, 71) > tie) return false;
            }
        return true;
    }

    /** Local (x, z) in the chunk the Elder's stem aims for: the middle, up to 2 off. */
    static int[] aim(long seed, int cx, int cz) {
        return new int[] {6 + (int) (roll(seed, cx, cz, 72) * 5), 6 + (int) (roll(seed, cx, cz, 73) * 5)};
    }

    /** Blocks an Elder needs over its ground: stem, cap rise, urn and rod. */
    static int headroom() {
        return DuskcapConfig.elderHeightMax() + (int) Math.round(DuskcapConfig.elderCapRadius() / 2.6) + 4;
    }

    /**
     * Grows an Elder Duskcap rooted at {@code foot} (the air block over the ground). Public for game tests: writes
     * within 12 blocks of the foot sideways and {@link #headroom()} up. Returns the urn's position (null if blocked).
     */
    public static BlockPos grow(WorldGenLevel level, RandomSource r, BlockPos foot) {
        int min = DuskcapConfig.elderHeightMin(), max = DuskcapConfig.elderHeightMax();
        int h = min + r.nextInt(max - min + 1);
        int x = foot.getX(), z = foot.getZ();
        // the stem, 3x3
        for (int k = 0; k < h; k++)
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) DuskcapFeature.put(level, new BlockPos(x + dx, foot.getY() + k, z + dz), DuskcapFeature.stem());
        // a flared 5x5 foot, two high, without its corners
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                for (int k = 0; k < 2; k++) DuskcapFeature.put(level, foot.offset(dx, k, dz), DuskcapFeature.stem());
                DuskcapFeature.root(level, foot.offset(dx, 0, dz));
            }
        // bracket caps up the stem, each on its own side
        int n = DuskcapConfig.elderBrackets();
        int start = r.nextInt(4);
        for (int b = 0; b < n; b++) {
            Direction d = Direction.from2DDataValue(start + b * (n == 2 ? 2 : 1));
            int y = foot.getY() + (int) Math.round(h * (b + 1) / (double) (n + 1));
            int rb = DuskcapConfig.bracketRadiusMin() + r.nextInt(DuskcapConfig.bracketRadiusMax() - DuskcapConfig.bracketRadiusMin() + 1);
            bracket(level, x, y, z, d, 2, rb);
        }
        int top = foot.getY() + h;
        int rad = DuskcapConfig.elderCapRadius();
        int apex = DuskcapFeature.dome(level, r, x, z, top, rad);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) DuskcapFeature.meet(level, x + dx, top, z + dz);
        // the urn and its End Rod on the crown
        BlockPos pot = new BlockPos(x, apex + 1, z);
        if (!level.getBlockState(pot).isAir()) return null;
        level.getChunk(pot).removeBlockEntity(pot);
        level.setBlock(pot, io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.from2DDataValue(r.nextInt(4))),
                Block.UPDATE_CLIENTS);
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, r, pot, WayfarerUrnFeature.lootTable("endoverhaul:duskcap_forest"));
        BlockPos rod = pot.relative(Direction.from2DDataValue(start + 1));
        if (level.getBlockState(rod.below()).is(io.github.rowena151.endoverhaul.registry.ModPatchBiomes.DUSKCAP.get()))
            DuskcapFeature.put(level, rod, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        else DuskcapFeature.put(level, pot.above(), Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        return pot;
    }

    /** A half-disc shelf of cap, radius {@code rb}, at height {@code y}, starting {@code out} blocks from (x, z) on side {@code d} (the first column off the stem), its rim a block lower. */
    static void bracket(WorldGenLevel level, int x, int y, int z, Direction d, int out, int rb) {
        int ox = x + d.getStepX() * out, oz = z + d.getStepZ() * out;
        for (int a = 0; a <= rb; a++)
            for (int s = -rb; s <= rb; s++) {
                double dist = Math.hypot(a + 0.5, s);
                if (dist > rb + 0.3) continue;
                int px = ox + d.getStepX() * a + (d.getStepX() == 0 ? s : 0);
                int pz = oz + d.getStepZ() * a + (d.getStepZ() == 0 ? s : 0);
                DuskcapFeature.put(level, new BlockPos(px, y, pz), DuskcapFeature.cap());
                if (dist > rb - 0.9) DuskcapFeature.put(level, new BlockPos(px, y - 1, pz), DuskcapFeature.cap());
            }
    }

    static double roll(long seed, int x, int z, int salt) {
        return io.github.rowena151.endoverhaul.city.CityState.roll(seed, x, 0, z, salt);
    }
}
