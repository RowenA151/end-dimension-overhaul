package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.chorus.Driftvine;
import io.github.rowena151.endoverhaul.chorus.DriftvineBlock;
import io.github.rowena151.endoverhaul.config.InvertedShelfConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock;
import io.github.rowena151.endoverhaul.gravity.UpfallCrystalBlock;
import io.github.rowena151.endoverhaul.worldgen.InvertedShelfRule;
import io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.stray.StrayDoors;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * What hangs from the Inverted Shelf's undersides (docs/11, 1.0.0). The hanging rock itself is terrain (the spires,
 * shelves and terraces of {@link io.github.rowena151.endoverhaul.terrain.InvertedShelf}); this feature dresses its
 * downward faces: Driftvine (thick where the seeded life is high, {@code vineQuiet} to {@code vineAlive}, ripe in
 * {@code berryShare} of it at full life), End Rod lanterns on the spires' needle tips ({@code lanternQuiet} to
 * {@code lanternAlive}) and Upfall Clusters (pearl crystals whose fields flip gravity), one per {@code crystalCell}
 * with pearl veins in the rock round each,
 * so their fields join and the whole underside can be walked round to the island's edge, each with
 * at least {@code vinesPerCluster} Driftvine within {@code vineReach}, and an Upfall
 * Chandelier of pearl prisms under a big island's underside, one per {@code chandelierCell} at most. The Shelf is a
 * vertical biome now: an underside is dressed where the biome just under it is the Shelf. World gen reads only the seeded life, never the
 * live state; the live life shows in the upfall motes on the client ({@code client/PatchBiomeAmbience}).
 *
 * <p>Reads and writes only the chunk being decorated (a needle tip's neighbours may be read one block into the next
 * chunk, which the region allows), with the seed and the lattice's pure maths: thread safe. Leaves chunks alone where a
 * structure on or by them reaches down into the Shelf's band (one standing on the island's top does not count).
 */
public class InvertedShelfFeature extends Feature<NoneFeatureConfiguration> {
    public InvertedShelfFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        var l = EndLattice.forSeed(level.getSeed());
        // Only a structure reaching down into the Shelf's band keeps the undersides bare; one on the island's top does not.
        if (!PatchLand.freeBelow(level, x0 >> 4, z0 >> 4, bandTop(l, x0, z0) + UNDERSIDE_REACH)) return false;
        double life = EndBiomes.potential(l, x0 + 8, z0 + 8);
        double vine = lerp(InvertedShelfConfig.vineQuiet(), InvertedShelfConfig.vineAlive(), life);
        double lantern = lerp(InvertedShelfConfig.lanternQuiet(), InvertedShelfConfig.lanternAlive(), life);
        double berries = InvertedShelfConfig.berryShare() * life;
        int vineMax = Math.max(1, InvertedShelfConfig.vineMaxLength()), vineMin = Math.max(1, InvertedShelfConfig.vineMinLength());
        Growth g = new Growth(vine, vineMin, vineMax, InvertedShelfConfig.vineTipAgeMin(), InvertedShelfConfig.vineTipAgeMax(), berries, lantern);
        // nothing hangs below the range's floor: start the scan just under it, not at the bottom of the world
        int minY = Math.max(level.getMinBuildHeight() + 2, (int) Math.floor(InvertedShelfConfig.shape().floor()) - 1);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(), n = new BlockPos.MutableBlockPos();
        boolean changed = chandelier(level, r, l, x0, z0, g);
        changed |= crystals(level, r, l, x0, z0, g);
        for (int i = 0; i < 256; i++) {
            int lx = i & 15, lz = i >> 4, x = x0 + lx, z = z0 + lz;
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            if (top <= minY) continue;
            // walk up from the bottom: every rock block with open air under it, in the Shelf's band, is an underside
            boolean airBelow = level.getBlockState(m.set(x, minY - 1, z)).isAir();
            for (int y = minY; y <= top; y++) {
                BlockState st = level.getBlockState(m.set(x, y, z));
                boolean air = st.isAir();
                if (!air && airBelow && rock(st) && shelfAt(level, l, n, x, y - 1, z))
                    changed |= dress(level, r, m.immutable(), n, g);
                airBelow = air;
            }
        }
        return changed;
    }

    /** Blocks over the Shelf's band the growth may reach up to find the underside a vine hangs from ({@link #vinesNear} looks 24 up). */
    private static final int UNDERSIDE_REACH = 26;

    /**
     * The highest y the Shelf claims in the chunk at (x0, z0), sampled every 4 blocks (the margin of
     * {@link #UNDERSIDE_REACH} covers the columns between); the rule's ceiling where no sample hangs.
     */
    private static int bandTop(io.github.rowena151.endoverhaul.lattice.ClusterLattice l, int x0, int z0) {
        int top = Integer.MIN_VALUE;
        for (int i = 0; i < 16; i++) top = Math.max(top, InvertedShelfRule.top(l, x0 + 2 + (i & 3) * 4, z0 + 2 + (i >> 2) * 4));
        return top == Integer.MIN_VALUE ? new InvertedShelfRule().maxY() : top;
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * Math.max(0, Math.min(1, t));
    }

    private static boolean rock(BlockState s) {
        return s.is(Blocks.END_STONE);
    }

    /** What a chunk's undersides grow (its config values, with the seeded life already applied). */
    private record Growth(double vine, int vineMin, int vineMax, int ageMin, int ageMax, double berries, double lantern) {}

    /** Dresses one underside block at {@code at}: a lantern on a needle tip, else maybe a vine. */
    private static boolean dress(WorldGenLevel level, RandomSource r, BlockPos at, BlockPos.MutableBlockPos n, Growth g) {
        BlockPos below = at.below();
        if (!level.getBlockState(below).isAir()) return false;
        boolean needle = true;
        for (Direction d : Direction.Plane.HORIZONTAL)
            if (!level.getBlockState(n.setWithOffset(at, d)).isAir()) {
                needle = false;
                break;
            }
        if (needle) {
            if (r.nextDouble() >= g.lantern()) return false;
            level.setBlock(below, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN), Block.UPDATE_CLIENTS);
            return true;
        }
        double roll = r.nextDouble();
        if (roll < g.vine()) {
            int len = g.vineMin() + r.nextInt(Math.max(1, g.vineMax() - g.vineMin() + 1));
            return hang(level, r, at, len, g.ageMin(), g.ageMax(), g.berries()) > 0;
        }
        return false;
    }

    /**
     * Whether the air at (x, y, z) under an underside belongs to the Shelf: its biome there, or, below the biome's floor
     * ({@code invertedShelf.biomeFloor}, where the deep layer's biome takes over), the hanging range's own column (the
     * spires and deep terraces reach far below -14 and keep their lanterns, vines and crystals).
     */
    private static boolean shelfAt(WorldGenLevel level, io.github.rowena151.endoverhaul.lattice.ClusterLattice l, BlockPos.MutableBlockPos n, int x, int y, int z) {
        if (level.getBiome(n.set(x, y, z)).is(ModPatchBiomes.INVERTED_SHELF)) return true;
        return y < InvertedShelfConfig.biomeFloor() && y <= InvertedShelfRule.top(l, x, z);
    }

    private static BlockState upfall() {
        return ModGravity.UPFALL_CLUSTER.get().defaultBlockState().setValue(UpfallClusterBlock.FACING, Direction.DOWN).setValue(UpfallClusterBlock.NATURAL, true);
    }

    /** Each crystal cell's spot ({x, z}, or none), per seed: pure, so cached and shared by the chunks round it. */
    private static final java.util.concurrent.ConcurrentHashMap<CrystalKey, int[]> SPOTS = new java.util.concurrent.ConcurrentHashMap<>();

    private record CrystalKey(long seed, int cell, int i, int j) {}

    /**
     * Where cell (i, j)'s Upfall Cluster hangs: a spot by the cell's middle where the underside is plain (no spire or shelf
     * under it), so its field starts at the ceiling you walk; where the range covers only a corner of the cell (an
     * island's edge), any such spot in the cell. Null where no range hangs. Pure seed and lattice maths.
     */
    public static int[] crystalSpot(io.github.rowena151.endoverhaul.lattice.ClusterLattice l, int i, int j) {
        int cell = InvertedShelfConfig.crystalCell();
        if (SPOTS.size() > 16384) SPOTS.clear();
        int[] p = SPOTS.computeIfAbsent(new CrystalKey(l.seed(), cell, i, j), k -> {
            var col = new io.github.rowena151.endoverhaul.terrain.InvertedShelf.Column();
            RandomSource r = RandomSource.create(mix(l.seed() ^ 0x6A09E667F3BCC909L ^ ((long) i << 32) ^ (j & 0xFFFFFFFFL)));
            int x0 = i * cell, z0 = j * cell, mid = cell / 2;
            int[] best = NONE;
            double highest = Double.NEGATIVE_INFINITY;
            int start = r.nextInt(9);
            for (int t = 0; t < 9; t++) {
                int q = (start + t * 4) % 9;
                int x = x0 + mid + (q % 3 - 1) * Math.max(1, cell / 6), z = z0 + mid + (q / 3 - 1) * Math.max(1, cell / 6);
                TallTerrainDensity.hangingColumn(l, x, z, col);
                if (!col.any()) continue;
                if (col.shelves == 0 && col.bottom >= col.base - 1) return new int[] {x, z};
                if (col.minY() > highest) {
                    highest = col.minY();
                    best = new int[] {x, z};
                }
            }
            if (best.length > 0) return best;
            // the island's edge: the range reaches only part of the cell
            for (int x = x0; x < x0 + cell; x += 2)
                for (int z = z0; z < z0 + cell; z += 2) {
                    TallTerrainDensity.hangingColumn(l, x, z, col);
                    if (col.any() && col.minY() > highest) {
                        highest = col.minY();
                        best = new int[] {x, z};
                    }
                }
            return best;
        });
        return p.length == 0 ? null : p;
    }

    /** Hangs the Upfall Clusters whose cells pick a spot in this chunk, each with its Driftvine. */
    private static boolean crystals(WorldGenLevel level, RandomSource r, io.github.rowena151.endoverhaul.lattice.ClusterLattice l, int x0, int z0, Growth g) {
        int cell = InvertedShelfConfig.crystalCell();
        var col = new io.github.rowena151.endoverhaul.terrain.InvertedShelf.Column();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int i = Math.floorDiv(x0, cell); i <= Math.floorDiv(x0 + 15, cell); i++)
            for (int j = Math.floorDiv(z0, cell); j <= Math.floorDiv(z0 + 15, cell); j++) {
                int[] p = crystalSpot(l, i, j);
                if (p == null || (p[0] & ~15) != x0 || (p[1] & ~15) != z0) continue;
                TallTerrainDensity.hangingColumn(l, p[0], p[1], col);
                if (!col.any()) continue;
                // the underside, from a little below where the maths puts it (what is left of a keel hangs lower at a patch's
                // edge), up past anything a cave took
                int from = (int) Math.floor(Math.min(col.minY(), TallTerrainDensity.fadedKeelBottom(l, p[0], p[1], col.strength))) - 3;
                for (int y = from; y <= from + 24; y++) {
                    BlockState st = level.getBlockState(m.set(p[0], y, p[1]));
                    if (st.isAir() || !level.isEmptyBlock(m.set(p[0], y - 1, p[1]))) continue;
                    if (!st.isFaceSturdy(level, m.set(p[0], y, p[1]), Direction.DOWN)) break; // a chandelier's tip or a vine is here already
                    BlockPos at = new BlockPos(p[0], y - 1, p[1]);
                    if (StrayDoors.pulls(l, at.getX(), at.getY(), at.getZ(), false)) break;
                    level.setBlock(at, upfall(), Block.UPDATE_CLIENTS);
                    stubs(level, r, at);
                    io.github.rowena151.endoverhaul.gravity.UpfallVeins.grow(level, at, Direction.DOWN,
                            InvertedShelfConfig.crystalVeinsMin() + r.nextInt(InvertedShelfConfig.crystalVeinsMax() - InvertedShelfConfig.crystalVeinsMin() + 1), r);
                    vinesNear(level, r, at, InvertedShelfConfig.guardVineLength(), g);
                    any = true;
                    break;
                }
            }
        return any;
    }

    /** A few short prisms hanging close round the cluster at {@code c}, in its chunk: the crystal patch it stands in. */
    private static void stubs(WorldGenLevel level, RandomSource r, BlockPos c) {
        BlockState crystal = ModGravity.UPFALL_CRYSTAL.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int n = InvertedShelfConfig.crystalStubs() == 0 ? 0 : 1 + r.nextInt(InvertedShelfConfig.crystalStubs());
        for (int k = 0; k < n; k++) {
            int dx = r.nextInt(5) - 2, dz = r.nextInt(5) - 2, x = c.getX() + dx, z = c.getZ() + dz;
            if (Math.abs(dx) + Math.abs(dz) < 2 && dx * dz == 0 && r.nextBoolean() || dx == 0 && dz == 0) continue;
            if (x >> 4 != c.getX() >> 4 || z >> 4 != c.getZ() >> 4) continue;
            for (int y = c.getY() + 3; y >= c.getY() - 3; y--) {
                if (!level.isEmptyBlock(m.set(x, y, z)) || !rock(level.getBlockState(m.set(x, y + 1, z)))) continue;
                int len = 1 + r.nextInt(InvertedShelfConfig.crystalStubLength());
                List<BlockPos> hung = new ArrayList<>();
                for (int i = 0; i < len && level.isEmptyBlock(m.set(x, y - i, z)); i++) {
                    level.setBlock(m, crystal, Block.UPDATE_CLIENTS);
                    hung.add(m.immutable());
                }
                UpfallCrystalBlock.fit(level, hung);
                break;
            }
        }
    }

    /**
     * Hangs {@code vinesPerCluster} Driftvine within {@code vineReach} of the cluster at {@code c} (in this chunk), from the
     * underside over each spot, reaching {@code depth} blocks below the cluster (a break never leaves you without one to
     * grab). Returns how many it hung.
     */
    static int vinesNear(WorldGenLevel level, RandomSource r, BlockPos c, int depth, Growth g) {
        int want = InvertedShelfConfig.vinesPerCluster(), reach = InvertedShelfConfig.vineReach(), got = 0;
        int cx0 = c.getX() & ~15, cz0 = c.getZ() & ~15;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int tries = 0; tries < want * 8 && got < want; tries++) {
            int x = c.getX() + r.nextInt(2 * reach + 1) - reach, z = c.getZ() + r.nextInt(2 * reach + 1) - reach;
            if ((x & ~15) != cx0 || (z & ~15) != cz0 || (x == c.getX() && z == c.getZ())) continue;
            // the underside over this spot: the first solid block above air, from a little below the cluster up
            int rock = Integer.MIN_VALUE;
            for (int y = c.getY() - 2; y <= c.getY() + 24; y++) {
                if (!level.getBlockState(m.set(x, y, z)).isAir() && level.getBlockState(m.set(x, y - 1, z)).isAir()) {
                    rock = y;
                    break;
                }
            }
            if (rock == Integer.MIN_VALUE || !level.getBlockState(m.set(x, rock, z)).isFaceSturdy(level, m, Direction.DOWN)) continue;
            int len = Math.min(32, Math.max(g.vineMin(), rock - (c.getY() - depth) + 1));
            if (hang(level, r, new BlockPos(x, rock, z), len, g.ageMin(), g.ageMax(), Math.max(g.berries(), 0.15)) > 0) got++;
        }
        return got;
    }

    /** Forgets what is cached ({@link io.github.rowena151.endoverhaul.worldgen.WorldGenCaches}). */
    public static void clearCaches() {
        SPOTS.clear();
        PICKS.clear();
    }

    /** Each chandelier cell's pick ({x0, z0} of the chunk it hangs in, or none), per seed: pure, so cached and shared. */
    private static final java.util.concurrent.ConcurrentHashMap<Long, int[]> PICKS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final int[] NONE = {};

    /**
     * Where cell (cellX, cellZ)'s Upfall Chandelier hangs: the chunk whose middle hangs deepest under the Shelf (the
     * deepest terrace), of all the chunks whose middle is in the cell, under an island of radius
     * {@code chandelierMinIslandRadius} or more; null when no range hangs in the cell. Pure seed and lattice maths, so
     * every chunk (and the smoke test) finds the same spot.
     */
    public static int[] chandelierChunk(io.github.rowena151.endoverhaul.lattice.ClusterLattice l, int cellX, int cellZ) {
        int cell = InvertedShelfConfig.chandelierCell();
        long key = l.seed() * 31 + ((long) cellX << 32 ^ (cellZ & 0xFFFFFFFFL)) * 0x9E3779B97F4A7C15L + cell;
        if (PICKS.size() > 4096) PICKS.clear();
        int[] p = PICKS.computeIfAbsent(key, q -> {
            io.github.rowena151.endoverhaul.terrain.InvertedShelf.Column col = new io.github.rowena151.endoverhaul.terrain.InvertedShelf.Column();
            int[] best = NONE;
            double deepest = Double.POSITIVE_INFINITY;
            int min = InvertedShelfConfig.chandelierMinIslandRadius();
            for (int cx = Math.floorDiv(cellX * cell, 16); cx * 16 + 8 < (cellX + 1) * cell; cx++)
                for (int cz = Math.floorDiv(cellZ * cell, 16); cz * 16 + 8 < (cellZ + 1) * cell; cz++) {
                    int mx = cx * 16 + 7, mz = cz * 16 + 7;
                    if (mx < cellX * cell || mz < cellZ * cell) continue;
                    if (InvertedShelfRule.top(l, mx, mz) == Integer.MIN_VALUE) continue;
                    double[] rad = {0};
                    TallTerrainDensity.quartHeight(l, mx, mz, rad);
                    if (rad[0] < min) continue;
                    TallTerrainDensity.hangingColumn(l, mx, mz, col);
                    if (!col.any()) continue;
                    double low = col.minY();
                    if (low < deepest) {
                        deepest = low;
                        best = new int[] {cx * 16, cz * 16};
                    }
                }
            return best;
        });
        return p.length == 0 ? null : p;
    }

    /**
     * The Upfall Chandelier: one per {@code chandelierCell}, in the chunk {@link #chandelierChunk} picks (the deepest
     * underside in the cell), its core at the chunk's middle so its prisms stay in the chunk: a bundle of four core
     * prisms, the longest {@code prismMaxLength} long and each other {@code prismCoreStep} shorter, and a ring of {@code chandelierPrismsMin..Max} shorter ones, each tipped with an Upfall
     * Cluster (the chandelier's big field); the two shortest carry long Driftvine instead. A ring prism with no rock over
     * its first spot tries others round the core, so the ring is always full where the underside is.
     */
    private static boolean chandelier(WorldGenLevel level, RandomSource unused, io.github.rowena151.endoverhaul.lattice.ClusterLattice l, int x0, int z0, Growth g) {
        int cell = InvertedShelfConfig.chandelierCell();
        int[] pick = chandelierChunk(l, Math.floorDiv(x0 + 8, cell), Math.floorDiv(z0 + 8, cell));
        if (pick == null || pick[0] != x0 || pick[1] != z0) return false;
        int cx = x0 + 7, cz = z0 + 7; // the core at the chunk's middle: a ring of radius 6 stays inside
        RandomSource r = RandomSource.create(mix(level.getSeed() ^ 0x5DEECE66DL ^ ((long) x0 << 20) ^ z0));
        int minLen = InvertedShelfConfig.prismMinLength(), maxLen = InvertedShelfConfig.prismMaxLength();
        int coreLen = Math.max(minLen, maxLen - r.nextInt(3));
        boolean any = false;
        for (int dx = 0; dx <= 1; dx++)
            for (int dz = 0; dz <= 1; dz++) any |= prism(level, cx + dx, cz + dz, Math.max(minLen, coreLen - (dx + 2 * dz) * InvertedShelfConfig.prismCoreStep()), dx == 0 && dz == 0, g, r, false) > 0;
        if (!any) return false;
        int n = InvertedShelfConfig.chandelierPrismsMin() - 1 + r.nextInt(InvertedShelfConfig.chandelierPrismsMax() - InvertedShelfConfig.chandelierPrismsMin() + 1);
        int vines = 0;
        java.util.Set<Long> used = new java.util.HashSet<>();
        for (int dx = -1; dx <= 2; dx++)
            for (int dz = -1; dz <= 2; dz++) used.add(BlockPos.asLong(cx + dx, 0, cz + dz)); // the core and a block round it
        for (int k = 0; k < n; k++) {
            boolean vine = vines < InvertedShelfConfig.vinesPerCluster() && k % Math.max(1, n / 2) == 0;
            int len = minLen + r.nextInt(Math.max(1, coreLen - 4 - minLen + 1));
            for (int t = 0; t < 6; t++) {
                double a = (k + r.nextDouble() * 0.5 + t * 0.37) * 2 * Math.PI / Math.max(1, n);
                double dist = 3 + r.nextDouble() * 3 - (t > 2 ? 1 : 0);
                int x = cx + (int) Math.round(Math.cos(a) * dist), z = cz + (int) Math.round(Math.sin(a) * dist);
                if (!used.add(BlockPos.asLong(x, 0, z))) continue;
                if (prism(level, x, z, len, true, g, r, vine) > 0) {
                    if (vine) vines++;
                    break;
                }
            }
        }
        return true;
    }

    /**
     * One pearl prism hanging {@code len} blocks from the underside over (x, z) (the lowest rock with air under it, in the
     * Shelf's band), tipped with an Upfall Cluster ({@code tip}) or a long Driftvine ({@code vine}). Returns its length.
     */
    private static int prism(WorldGenLevel level, int x, int z, int len, boolean tip, Growth g, RandomSource r, boolean vine) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int floor = Math.max(level.getMinBuildHeight() + 2, (int) Math.floor(InvertedShelfConfig.shape().floor()) - 1);
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        int rock = Integer.MIN_VALUE;
        for (int y = floor; y <= top; y++)
            if (!level.getBlockState(m.set(x, y, z)).isAir()) {
                rock = y;
                break;
            }
        if (rock == Integer.MIN_VALUE || rock <= floor || !shelfAt(level, EndLattice.forSeed(level.getSeed()), m, x, rock - 1, z)) return 0;
        int k = 0;
        List<BlockPos> all = new ArrayList<>();
        BlockState crystal = ModGravity.UPFALL_CRYSTAL.get().defaultBlockState();
        while (k < len && rock - k - 1 > floor && level.isEmptyBlock(m.set(x, rock - k - 1, z))) {
            level.setBlock(m, crystal, Block.UPDATE_CLIENTS);
            all.add(m.immutable());
            k++;
        }
        if (k == 0) return 0;
        BlockPos end = new BlockPos(x, rock - k, z);
        if (vine) hang(level, r, end, 32, g.ageMin(), g.ageMax(), Math.max(g.berries(), 0.15));
        else if (tip && level.isEmptyBlock(end.below()) && !StrayDoors.pulls(EndLattice.forSeed(level.getSeed()), x, end.getY() - 1, z, true)) level.setBlock(end.below(), upfall(), Block.UPDATE_CLIENTS);
        UpfallCrystalBlock.fit(level, all);
        return k;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** Hangs up to {@code length} Driftvine segments under {@code from}, stopping at anything not air; ripe in {@code berries} of them. */
    public static int hang(WorldGenLevel level, RandomSource r, BlockPos from, int length, int ageMin, int ageMax, double berries) {
        int k = 0;
        while (k < length && level.isEmptyBlock(from.below(k + 1)) && from.below(k + 1).getY() > level.getMinBuildHeight() + 1) k++;
        if (k == 0) return 0;
        for (int i = 1; i <= k; i++) {
            boolean tip = i == k;
            BlockState s = (tip ? ModChorus.DRIFTVINE.get().defaultBlockState().setValue(DriftvineBlock.AGE, Math.min(25, ageMin + r.nextInt(Math.max(1, ageMax - ageMin + 1))))
                    : ModChorus.DRIFTVINE_PLANT.get().defaultBlockState()).setValue(Driftvine.BERRIES, r.nextDouble() < berries);
            level.setBlock(from.below(i), s, Block.UPDATE_CLIENTS);
        }
        return k;
    }
}
