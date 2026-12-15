package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * What the End caves hold besides their walls, once per chunk (research/end-ecosystem-blocks-v2, "End caves"): small
 * void-tear pools on the floors of the deep chambers, old First carvings on their walls (end stone bricks, lore only, no
 * sculk), and Crawler Sacs stuck in cave walls. Looks at {@code caves.decorTries} random spots in the cave band; a spot
 * counts only if it is open air at least {@code caves.roofThickness} under the top of its column with a solid block
 * within {@code caves.roofReach} over it (inside an island, not the void under one).
 * Only touches end stone and the air beside it. Thread safe: works on the WorldGenLevel it is given.
 */
public class CaveDecorFeature extends Feature<NoneFeatureConfiguration> {
    public CaveDecorFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        if (!EndOverhaulConfig.cavesEnabled()) return false;
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        int minY = EndOverhaulConfig.cavesMinY(), maxY = EndOverhaulConfig.cavesMaxY(), deepY = EndOverhaulConfig.cavesDeepY();
        boolean any = false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int t = 0; t < EndOverhaulConfig.cavesDecorTries(); t++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
            int y = minY + r.nextInt(Math.max(1, maxY - minY + 1));
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            if (top - y < EndOverhaulConfig.cavesRoof() || !level.getBlockState(m.set(x, y, z)).isAir()) continue;
            // not the open void under the island's underside: a roof close overhead
            if (!io.github.rowena151.endoverhaul.crawler.SeamCrawlerSpawner.roofWithin(level, m, EndOverhaulConfig.cavesRoofReach())) continue;
            // a wall: the first end stone within 4 blocks in a random horizontal direction
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            BlockPos wall = null;
            for (int i = 1; i <= 4; i++) {
                BlockState s = level.getBlockState(m.set(x + d.getStepX() * i, y, z + d.getStepZ() * i));
                if (s.is(Blocks.END_STONE)) {
                    wall = m.immutable();
                    break;
                }
                if (!s.isAir()) break;
            }
            // the floor under the spot
            m.set(x, y, z);
            while (m.getY() > minY - 4 && level.getBlockState(m).isAir()) m.move(Direction.DOWN);
            BlockPos floor = level.getBlockState(m).is(Blocks.END_STONE) && m.getY() < y ? m.immutable() : null;

            if (floor != null && floor.getY() <= deepY && r.nextDouble() < EndOverhaulConfig.cavesPoolChance()) any |= pool(level, floor, r);
            else if (wall != null && wall.getY() <= deepY + 6 && r.nextDouble() < EndOverhaulConfig.cavesCarvingChance()) any |= carving(level, wall, d);
            else if (wall != null && r.nextDouble() < EndOverhaulConfig.cavesSacChance()) {
                level.setBlock(wall, ModCaves.CRAWLER_SAC.get().defaultBlockState(), 2);
                any = true;
            }
        }
        return any;
    }

    /** A small pool sunk one block into a chamber floor: each cell needs end stone under it and on every side not in the pool. */
    private static boolean pool(WorldGenLevel level, BlockPos floor, RandomSource r) {
        int w = 1 + r.nextInt(2), l = 1 + r.nextInt(2);
        for (int dx = -1; dx <= w; dx++)
            for (int dz = -1; dz <= l; dz++) {
                boolean inside = dx >= 0 && dx < w && dz >= 0 && dz < l;
                BlockPos p = floor.offset(dx, 0, dz);
                if (inside) {
                    if (!level.getBlockState(p).is(Blocks.END_STONE) || !level.getBlockState(p.below()).is(Blocks.END_STONE)
                            || !level.getBlockState(p.above()).isAir()) return false;
                } else if ((dx == -1 || dx == w) == (dz == -1 || dz == l)) {
                    continue; // corners don't hold the water in
                } else if (!level.getBlockState(p).isSolidRender(level, p)) return false;
            }
        BlockState tears = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
        for (int dx = 0; dx < w; dx++)
            for (int dz = 0; dz < l; dz++) level.setBlock(floor.offset(dx, 0, dz), tears, 2);
        return true;
    }

    /** An old First carving: a 3-wide, 2-tall panel of end stone bricks with an obsidian mark, set into the wall face. */
    private static boolean carving(WorldGenLevel level, BlockPos wall, Direction facing) {
        Direction side = facing.getClockWise();
        int set = 0;
        for (int i = -1; i <= 1; i++)
            for (int j = 0; j <= 1; j++) {
                BlockPos p = wall.relative(side, i).above(j);
                if (!level.getBlockState(p).is(Blocks.END_STONE)) continue;
                BlockState s = i == 0 && j == 1 ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState();
                level.setBlock(p, s, 2);
                set++;
            }
        return set > 0;
    }
}
