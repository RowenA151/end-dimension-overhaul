package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.biomelife.WayfarerUrnFeature;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModLith;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The First Margin's way cairns (Dec 22): piles of worn stone the First left on their walks out, thicker on the ground and
 * taller the nearer their well. A capstone juts from each toward that well, so a traveller who reads them finds it. The
 * great ones stand three blocks wide with a long arm and a light, to be seen from the next island; the
 * odd one has fallen, its stones strewn away from the well. World gen only: it writes this chunk and at most a block past
 * it, and finds the well from the seed ({@link io.github.rowena151.endoverhaul.lattice.FirstWellSites}), so it is C2ME safe.
 */
public class MarginCairnFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceKey<Biome> MARGIN = ResourceKey.create(Registries.BIOME, io.github.rowena151.endoverhaul.EndOverhaul.id("first_margin"));

    public MarginCairnFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        int cx = ctx.origin().getX() >> 4, cz = ctx.origin().getZ() >> 4, x0 = cx << 4, z0 = cz << 4;
        double range = OpenLandConfig.cairnRange();
        var near = EndLattice.wells(level.getSeed()).near(x0 + 8, z0 + 8, range);
        if (near.isEmpty()) return false;
        var well = near.get(0);
        double close = 1 - Math.min(1, well.distance(x0 + 8, z0 + 8) / range);
        if (r.nextDouble() >= OpenLandConfig.cairnChance() * (0.35 + 0.65 * close)) return false;
        if (!WayfarerUrnFeature.free(level, cx, cz)) return false;
        for (int t = 0; t < 24; t++) {
            int x = x0 + 2 + r.nextInt(12), z = z0 + 2 + r.nextInt(12), y = ground(level, x, z);
            if (y == Integer.MIN_VALUE || well.distance(x, z) < EndOverhaulConfig.wellFeatureClearance()) continue;
            if (!level.getBiome(new BlockPos(x, y, z)).is(MARGIN)) continue;
            int height = 3 + (int) Math.round(close * Math.max(0, OpenLandConfig.cairnHeight() - 3) * (0.6 + 0.4 * r.nextDouble()));
            Direction to = Direction.getNearest(well.x() - x, 0, well.z() - z);
            if (r.nextDouble() < OpenLandConfig.cairnGreat() && great(level, r, new BlockPos(x, y + 1, z), OpenLandConfig.cairnGreatHeight() - r.nextInt(5), to)) return true;
            build(level, r, new BlockPos(x, y + 1, z), height, to, r.nextDouble() < OpenLandConfig.cairnFallen());
            return true;
        }
        return false;
    }

    /** The y of open level island ground at (x, z) (End Stone, its four neighbours within a block of it), or MIN_VALUE. */
    private static int ground(WorldGenLevel level, int x, int z) {
        int y = top(level, x, z);
        if (y < 1 || !level.getBlockState(new BlockPos(x, y, z)).is(Blocks.END_STONE)) return Integer.MIN_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) if (Math.abs(top(level, x + d.getStepX(), z + d.getStepZ()) - y) > 1) return Integer.MIN_VALUE;
        return y;
    }

    private static int top(WorldGenLevel level, int x, int z) {
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z) - 1;
    }

    /** A cairn on {@code foot}: a skirt of loose stones, a pillar, and a capstone pointing {@code to} the well. Public for tests and the tour. */
    public static void build(WorldGenLevel level, RandomSource r, BlockPos foot, int height, Direction to, boolean fallen) {
        int stands = fallen ? Math.max(1, height / 2) : height;
        for (int k = 0; k < stands; k++) set(level, foot.above(k), k == 0 ? ModEndStone.END_COBBLESTONE.get().defaultBlockState() : stone(r));
        BlockState slab = Blocks.END_STONE_BRICK_SLAB.defaultBlockState();
        // the skirt: a stone or slab against each side, higher on a tall cairn
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int up = stands >= 4 && r.nextInt(2) == 0 ? 2 : r.nextInt(5) == 0 ? 0 : 1;
            for (int k = 0; k < up; k++) {
                BlockPos at = foot.relative(d).above(k);
                if (!level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) break;
                set(level, at, k == up - 1 ? slab : ModEndStone.END_COBBLESTONE.get().defaultBlockState());
            }
        }
        if (fallen) { // the top lies strewn away from the well
            for (int k = 0; k < height - stands; k++) {
                BlockPos at = foot.relative(to.getOpposite(), 2).relative(to.getClockWise(), k % 2 == 0 ? 0 : r.nextInt(3) - 1);
                if (k > 1) at = at.relative(to.getClockWise(), r.nextInt(3) - 1);
                if (level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) set(level, at, k == 0 ? stone(r) : slab);
            }
            return;
        }
        // the capstone: a chiseled head, and a step upside down under its lip that juts toward the well
        BlockPos head = foot.above(stands);
        set(level, head, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        set(level, head.relative(to), Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, to.getOpposite()).setValue(StairBlock.HALF, Half.TOP));
        if (r.nextDouble() < OpenLandConfig.cairnLit()) set(level, head.above(), Blocks.END_ROD.defaultBlockState());
        else set(level, head.above(), slab.setValue(SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.BOTTOM));
    }

    /**
     * A great cairn on {@code foot}: three blocks wide at the bottom, drawing in to a single stone, with an arm two blocks
     * long pointing {@code to} the well and a light on its head. False, with nothing built, where the ground is too uneven.
     */
    public static boolean great(WorldGenLevel level, RandomSource r, BlockPos foot, int height, Direction to) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (level.getBlockState(foot.offset(dx, -1, dz)).isAir() && level.getBlockState(foot.offset(dx, -2, dz)).isAir()) return false;
        for (int k = -1; k < height; k++)
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    int out = Math.abs(dx) + Math.abs(dz);
                    double top = out == 0 ? height : height * (out == 1 ? 0.62 : 0.28) + r.nextInt(3) - 1; // ragged where a course draws in
                    if (k < top) set(level, foot.offset(dx, k, dz), k < height * 0.25 && r.nextInt(3) != 0 ? ModEndStone.END_COBBLESTONE.get().defaultBlockState() : stone(r));
                }
        BlockPos head = foot.above(height);
        set(level, head, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
        set(level, head.relative(to), Blocks.END_STONE_BRICKS.defaultBlockState());
        set(level, head.relative(to, 2), Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, to.getOpposite()).setValue(StairBlock.HALF, Half.TOP));
        set(level, head.above(), Blocks.END_ROD.defaultBlockState());
        return true;
    }

    private static BlockState stone(RandomSource r) {
        return switch (r.nextInt(4)) {
            case 0 -> ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState();
            case 1 -> ModLith.WORN_END_STONE.get().defaultBlockState();
            case 2 -> ModEndStone.END_COBBLESTONE.get().defaultBlockState();
            default -> Blocks.END_STONE_BRICKS.defaultBlockState();
        };
    }

    private static void set(WorldGenLevel level, BlockPos at, BlockState s) {
        if (level.getBlockState(at).isAir()) level.setBlock(at, s, Block.UPDATE_CLIENTS);
    }
}
