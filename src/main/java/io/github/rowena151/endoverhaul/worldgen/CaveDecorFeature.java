package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.crawler.SeamCaches;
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
 * <p>
 * w6 "Seams worth the dark": a share ({@code caves.cacheShare}) of the carvings are sealed caches, a Polished Void Slate
 * mark with a decorated pot on {@code endoverhaul:chests/seam_cache} in the stone behind it and a few more Crawler Sacs
 * round it ({@link SeamCaches}); and a chunk whose decor found a chamber cuts a seam mouth now and then
 * ({@code caves.mouthChance}), a narrow shaft from the chamber straight up to the sky inside the chunk, the only place an
 * island's roof is holed. Both roll from the decorator's random only.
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
        BlockPos chamber = null;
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
            if (floor != null && chamber == null) chamber = new BlockPos(x, y, z);

            if (floor != null && floor.getY() <= deepY && r.nextDouble() < EndOverhaulConfig.cavesPoolChance()) any |= pool(level, floor, r);
            else if (wall != null && wall.getY() <= deepY + 6 && r.nextDouble() < EndOverhaulConfig.cavesCarvingChance()) any |= carving(level, wall, d, r, EndOverhaulConfig.cavesCacheShare());
            else if (wall != null && r.nextDouble() < EndOverhaulConfig.cavesSacChance()) {
                level.setBlock(wall, ModCaves.CRAWLER_SAC.get().defaultBlockState(), 2);
                any = true;
            }
        }
        if (chamber != null && EndOverhaulConfig.cavesMouthChance() > 0 && r.nextDouble() < EndOverhaulConfig.cavesMouthChance() && offRooms(chamber) && offArches(chamber)
                && !EyrieGen.onWildNest(level.getSeed(), chamber.getX(), chamber.getZ(), EndOverhaulConfig.cavesMouthWidthMax()))
            any |= mouth(level, chamber, x0, z0, r, Heightmap.Types.WORLD_SURFACE_WG);
        return any;
    }

    /** Whether a mouth cut over {@code at} stays off the cave biomes' rooms, which have their own way in: it would hole their roof and cut down what stands there. */
    private static boolean offRooms(BlockPos at) {
        var l = io.github.rowena151.endoverhaul.lattice.EndLattice.activeOrNull();
        return l == null || !CaveBiomeDensity.sites(l).nearRoom(at.getX(), at.getZ(), (Math.max(EndOverhaulConfig.cavesMouthWidthMin(), EndOverhaulConfig.cavesMouthWidthMax()) + 1) * 1.5);
    }

    /** Whether a mouth cut over {@code at} stays clear of every arch: it goes up to the open sky, so it would hole the arch and cut down the bench and the paving under it. */
    private static boolean offArches(BlockPos at) {
        var l = io.github.rowena151.endoverhaul.lattice.EndLattice.activeOrNull();
        if (l == null) return true;
        int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++)
                for (Object o : TallTerrainDensity.featuresIn(l, cx + i, cz + j)) if (o instanceof io.github.rowena151.endoverhaul.terrain.TallTerrain.Arch) return false;
        return true;
    }

    /** Seam mouths and caches placed so far (diagnostics for the smoke test; never read by world gen). */
    public static final java.util.concurrent.atomic.AtomicIntegerArray STATS = new java.util.concurrent.atomic.AtomicIntegerArray(2);
    /** The latest few mouths (their chamber spot) and caches (the pot), for the smoke test to look at. */
    public static final java.util.concurrent.ConcurrentLinkedDeque<BlockPos> MOUTHS = new java.util.concurrent.ConcurrentLinkedDeque<>(),
            CACHES = new java.util.concurrent.ConcurrentLinkedDeque<>();

    private static void note(java.util.concurrent.ConcurrentLinkedDeque<BlockPos> list, BlockPos p) {
        list.addFirst(p);
        while (list.size() > 32) list.pollLast();
    }

    /**
     * A seam mouth: a {@code mouthWidthMin..Max} wide shaft from the chamber spot {@code at} straight up through the roof to
     * the open sky, kept one block inside the chunk so its rim is too. Nothing is cut near a structure (no structure
     * reference in the chunks within {@code mouthClear}), through a block entity or a fluid. A share ({@code mouthRubble})
     * of the rim's top blocks become cracked or plain end stone bricks, and another share ({@code mouthLip}) crumble a block or
     * two into the shaft, so the hole reads ragged, not square. {@code surface} is the
     * heightmap to read (WORLD_SURFACE_WG in world gen; a game test's live chunk keeps WORLD_SURFACE). Public for tests.
     */
    public static boolean mouth(WorldGenLevel level, BlockPos at, int x0, int z0, RandomSource r, Heightmap.Types surface) {
        int lo = Math.max(1, EndOverhaulConfig.cavesMouthWidthMin()), hi = Math.max(lo, EndOverhaulConfig.cavesMouthWidthMax());
        int w = Math.min(14, lo + r.nextInt(hi - lo + 1));
        int clear = (EndOverhaulConfig.cavesMouthClear() + 15) >> 4, cx = x0 >> 4, cz = z0 >> 4;
        for (int i = -clear; i <= clear; i++)
            for (int j = -clear; j <= clear; j++) {
                if (!level.hasChunk(cx + i, cz + j)) continue;
                var c = level.getChunk(cx + i, cz + j);
                if (!c.getAllReferences().isEmpty() || !c.getAllStarts().isEmpty()) return false;
            }
        int sx = Math.max(x0 + 1, Math.min(x0 + 15 - w, at.getX() - w / 2)), sz = Math.max(z0 + 1, Math.min(z0 + 15 - w, at.getZ() - w / 2));
        int y0 = at.getY();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int[][] tops = new int[w][w];
        for (int dx = 0; dx < w; dx++)
            for (int dz = 0; dz < w; dz++) {
                int top = level.getHeight(surface, sx + dx, sz + dz);
                if (top <= y0 + 1) return false; // not under the island here
                tops[dx][dz] = top;
                for (int y = y0; y < top; y++) {
                    m.set(sx + dx, y, sz + dz);
                    if (level.getBlockEntity(m) != null || !level.getFluidState(m).isEmpty()) return false;
                }
            }
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dx = 0; dx < w; dx++)
            for (int dz = 0; dz < w; dz++)
                for (int y = y0; y < tops[dx][dz]; y++)
                    if (!level.getBlockState(m.set(sx + dx, y, sz + dz)).isAir()) level.setBlock(m, air, 2);
        double rubble = EndOverhaulConfig.cavesMouthRubble(), lip = EndOverhaulConfig.cavesMouthLip();
        BlockState cracked = io.github.rowena151.endoverhaul.registry.ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState(),
                bricks = Blocks.END_STONE_BRICKS.defaultBlockState();
        for (int dx = -1; dx <= w; dx++)
            for (int dz = -1; dz <= w; dz++) {
                if (dx >= 0 && dx < w && dz >= 0 && dz < w) continue;
                double roll = r.nextDouble();
                int top = level.getHeight(surface, sx + dx, sz + dz) - 1;
                m.set(sx + dx, top, sz + dz);
                if (top <= y0 + 3 || !level.getBlockState(m).isSolidRender(level, m) || level.getBlockEntity(m) != null) continue;
                if (roll < rubble) level.setBlock(m, r.nextInt(3) == 0 ? bricks : cracked, 2);
                else if (roll < rubble + lip) { // a crumbled lip: the rim falls away a block or two into the shaft
                    int drop = 1 + r.nextInt(2);
                    for (int k = 0; k < drop; k++) if (level.getBlockEntity(m.set(sx + dx, top - k, sz + dz)) == null) level.setBlock(m, air, 2);
                }
            }
        STATS.incrementAndGet(0);
        note(MOUTHS, new BlockPos(sx, y0, sz));
        return true;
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

    /**
     * An old First carving: a 3-wide, 2-tall panel of end stone bricks with an obsidian mark, set into the wall face. With
     * {@code caves.cacheShare} it is a sealed cache instead: a 3x3 frame, its middle mark Polished Void Slate, and the stone behind it holds
     * a decorated pot ({@link SeamCaches#seal}), with a few more Crawler Sacs on the cave walls round it.
     */
    private static boolean carving(WorldGenLevel level, BlockPos wall, Direction facing, RandomSource r, double cacheShare) {
        Direction side = facing.getClockWise();
        // A cache's mark is the wall block the spot looked at, so it always faces open cave; the pot is sealed in solid
        // stone behind it, and the panel is a 3x3 frame of pale bricks round it (built over void slate, obsidian or a
        // recess too, so the tell reads in any cave). A plain carving stays a 3x2 panel with an obsidian mark on top.
        BlockPos behind = wall.relative(facing);
        boolean cache = r.nextDouble() < cacheShare && SeamCaches.stone(level, wall) && SeamCaches.sealable(level, behind, wall);
        int set = 0;
        for (int i = -1; i <= 1; i++)
            for (int j = cache ? -1 : 0; j <= 1; j++) {
                BlockPos p = wall.relative(side, i).above(j);
                if (!(cache ? SeamCaches.stone(level, p) || level.getBlockState(p).isAir() : level.getBlockState(p).is(Blocks.END_STONE))) continue;
                BlockState s = cache ? (i == 0 && j == 0 ? io.github.rowena151.endoverhaul.registry.ModGround.POLISHED_VOID_SLATE.get().defaultBlockState()
                        : r.nextInt(3) == 0 ? io.github.rowena151.endoverhaul.registry.ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState())
                        : i == 0 && j == 1 ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState();
                level.setBlock(p, s, 2);
                set++;
            }
        if (cache) {
            SeamCaches.seal(level, behind, facing.getOpposite(), r);
            SeamCaches.sacsRound(level, wall, r);
            STATS.incrementAndGet(1);
            note(CACHES, behind.immutable());
        }
        return set > 0;
    }

    /** {@link #carving} for tests: the panel at {@code wall} facing into the wall along {@code facing}, with its own cache share. */
    public static boolean carvingForTest(WorldGenLevel level, BlockPos wall, Direction facing, RandomSource r, double cacheShare) {
        return carving(level, wall, facing, r, cacheShare);
    }
}
