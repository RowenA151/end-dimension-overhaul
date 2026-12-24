package io.github.rowena151.endoverhaul.shelf;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.patchbiome.BladeFan;
import io.github.rowena151.endoverhaul.patchbiome.ShardCrown;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.worldgen.EyrieGen;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Crystal Shelf's formations. Every island in the biome reads as shelf: patches of its top are crusted with Shelf
 * Crystal, crystal hangs from its underside, and clusters of tapering crystals stand on it, the tallest sometimes crowned
 * with a Drift Crystal, the heart of a low-gravity pocket. A small island (few land columns in the chunk) is crusted
 * much more heavily, so the scattered islets of the outer Wastes are themselves the shelf.
 * <p>
 * Land is found by the final surface heightmap, which follows the rough terrain cut earlier in the same chunk (the
 * world-gen heightmap does not: spires used to be set in the air above a terraced island, or not at all). Clusters
 * stand 3 blocks inside the chunk and reach at most 15, so every write stays in the area a feature may touch. Uses
 * only the chunk being decorated; the crust's patches are a pure function of position and seed, so chunks agree.
 * Spires are drawn first from the feature's random; the crust and its buds use randoms seeded from the world seed and
 * the chunk or column, so the rim (whose land depends on the order chunks are made in) cannot shift them. Columns
 * under a structure piece (a village's paving, a gate's court) are left as built.
 */
public class CrystalShelfFeature extends Feature<NoneFeatureConfiguration> {
    private static final java.util.concurrent.ConcurrentHashMap<Long, net.minecraft.world.level.levelgen.synth.SimplexNoise> NOISE = new java.util.concurrent.ConcurrentHashMap<>();

    /** Crystals keep this far off the rim of a Ragwing's nest: they lean. */
    private static final int NEST_CLEAR = 7;

    public CrystalShelfFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private static net.minecraft.world.level.levelgen.synth.SimplexNoise noise(long seed) {
        return NOISE.computeIfAbsent(seed, s -> new net.minecraft.world.level.levelgen.synth.SimplexNoise(
                new net.minecraft.world.level.levelgen.LegacyRandomSource(s ^ 0x243F6A8885A308D3L)));
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int cx = o.getX() >> 4, cz = o.getZ() >> 4;
        int x0 = cx << 4, z0 = cz << 4, minY = level.getMinBuildHeight();
        BlockState crystal = ModShelf.SHELF_CRYSTAL.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // Structure pieces over this chunk and its rim (a village's paving, a gate's court): their floors stay as built.
        java.util.List<BoundingBox> built = structureBoxes(level, cx, cz);
        // The island tops of this chunk that lie in the biome (asked once per 4x4, the grain biomes have).
        long world = level.getSeed();
        boolean nest = EyrieGen.onWildNest(world, x0 + 8, z0 + 8, NEST_CLEAR + 24); // a Ragwing's nest stands near: leave its ground bare
        int[] tops = new int[256];
        int land = 0;
        byte[] shelf = new byte[16]; // 0 not asked, 1 Shelf, 2 not
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4);
            tops[i] = Integer.MIN_VALUE;
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            if (y <= minY + 1 || y + 16 >= level.getMaxBuildHeight()) continue;
            if (!level.getBlockState(m.set(x, y, z)).is(Blocks.END_STONE)) continue; // open sea, a tear spire, someone's structure
            if (built(built, x, y, z) || nest && EyrieGen.onWildNest(world, x, z, NEST_CLEAR)) continue;
            int q = ((i & 15) >> 2) + ((i >> 4) >> 2) * 4;
            if (shelf[q] == 0) shelf[q] = (byte) (level.getBiome(m.set(x, y, z)).is(DriftFields.SHELF_BIOME) ? 1 : 2);
            if (shelf[q] != 1) continue; // follow the biome's edge, not the chunk's
            tops[i] = y;
            land++;
        }
        // The rim: islets that reach over the chunk's edge into a neighbour that has already been decorated (its own
        // shelf could not see them), up to 8 blocks into the chunks around. A neighbour not yet decorated crusts its
        // own columns when its turn comes, so every column is crusted once, by the same rule whichever chunk does it.
        int[] rim = new int[32 * 32];
        int rimLand = 0;
        boolean[] done = new boolean[9];
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                done[(dx + 1) + (dz + 1) * 3] = (dx != 0 || dz != 0) && decorated(level, cx + dx, cz + dz);
        for (int i = 0; i < rim.length; i++) {
            int lx = (i & 31) - 8, lz = (i >> 5) - 8, x = x0 + lx, z = z0 + lz;
            rim[i] = Integer.MIN_VALUE;
            if (!done[((lx >> 4) + 1) + ((lz >> 4) + 1) * 3]) continue; // the chunk's own, or a neighbour still to come
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            if (y <= minY + 1 || y + 16 >= level.getMaxBuildHeight()) continue;
            if (!level.getBlockState(m.set(x, y, z)).is(Blocks.END_STONE)) continue;
            if (built(built, x, y, z) || nest && EyrieGen.onWildNest(world, x, z, NEST_CLEAR)) continue;
            if (!level.getBiome(m.set(x, y, z)).is(DriftFields.SHELF_BIOME)) continue;
            rim[i] = y;
            rimLand++;
        }
        if (land == 0 && rimLand == 0) return false;

        var beams = io.github.rowena151.endoverhaul.city.LiftBeams.near(level, cx, cz);
        // Spires first, with the feature's own random, so they do not hang on what the rim happened to hold.
        java.util.List<BlockPos> placed = new java.util.ArrayList<>();
        BlockPos tallestTop = null;
        int tallest = 0, spires = 0;
        // Spires stand on land 3 blocks inside the chunk: pick among the columns that are land, so an islet is not missed.
        java.util.List<Integer> feet = new java.util.ArrayList<>();
        for (int i = 0; i < 256; i++)
            if (tops[i] != Integer.MIN_VALUE && (i & 15) >= 3 && (i & 15) <= 12 && (i >> 4) >= 3 && (i >> 4) <= 12) feet.add(i);
        for (int n = land == 0 ? 0 : Math.min(EndOverhaulConfig.shelfSpires(), 1 + feet.size() / 24); spires < n && !feet.isEmpty(); ) {
            int i = feet.remove(r.nextInt(feet.size()));
            int x = x0 + (i & 15), z = z0 + (i >> 4), y = tops[i] + 1;
            java.util.List<ShardCrown.Blade> blades = BladeFan.cluster(r.nextLong(), OpenLandConfig.clusterMinHeight(), OpenLandConfig.clusterMaxHeight(),
                    OpenLandConfig.clusterMinSides(), OpenLandConfig.clusterMaxSides(), OpenLandConfig.clusterLean());
            int h = blades.get(0).height();
            BlockPos top = null;
            if (BladeFan.reach(blades) <= 15 && !io.github.rowena151.endoverhaul.city.LiftBeams.meets(beams, x, y, z, (int) Math.ceil(BladeFan.reach(blades)), h + 2)
                    && !io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.roofsMouth(io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(world), x, z, (int) Math.ceil(BladeFan.reach(blades)))
                    && !CathedralSites.near(io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(world), x, z, CrystalCathedralFeature.REACH + 2 + (int) BladeFan.reach(blades))) // stays inside the area a feature may write, and out of a city's gravity lift
                for (ShardCrown.Blade b : blades) {
                    if (!BladeFan.grounded(b, x, y - 1, z, (gx, gy, gz) -> level.getBlockState(new BlockPos(gx, gy, gz)).isSolid())) continue;
                    int[] tip = new int[2];
                    // rooted a few blocks down through air only, so a crystal leaning over a slope still stands on it
                    BladeFan.draw(b, x, y - 1, z, BladeFan.ROOT, tip, (bx, by, bz) -> {
                        BlockPos at = new BlockPos(bx, by, bz);
                        if (!level.getBlockState(at).isAir()) return false;
                        level.setBlock(at, crystal, Block.UPDATE_CLIENTS);
                        placed.add(at);
                        return true;
                    });
                    if (top == null) top = new BlockPos(tip[0], y + h, tip[1]);
                }
            spires++;
            if (h > tallest) {
                tallest = h;
                tallestTop = top;
            }
        }
        if (tallestTop != null && r.nextDouble() < EndOverhaulConfig.shelfDriftChance() && level.getBlockState(tallestTop.above()).isAir()
                && level.getBlockState(tallestTop).isFaceSturdy(level, tallestTop, net.minecraft.core.Direction.UP)) {
            level.setBlock(tallestTop.above(), ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(DriftCrystalBlock.NATURAL, true), Block.UPDATE_CLIENTS);
            suspend(level, r, tallestTop.above(), cx, cz);
        }
        buds(level, r, placed);

        // Then the crust, with randoms of its own (seeded from the world seed and the chunk, or the column), never the
        // feature's: what the rim holds depends on the order chunks are made in, and must not shift anything else.
        long seed = level.getSeed();
        java.util.List<BlockPos> crusted = new java.util.ArrayList<>();
        if (land > 0) crust(level, seed, tops, 16, land, x0, z0, minY, crystal, crusted);
        if (rimLand > 0) crust(level, seed, rim, 32, Math.min(rimLand, 256), x0 - 8, z0 - 8, minY, crystal, crusted);
        buds(level, RandomSource.create(seed ^ net.minecraft.world.level.ChunkPos.asLong(cx, cz) * 0x9E3779B97F4A7C15L), crusted);
        if (land > 0) rimSlate(level, seed, tops, x0, z0);
        fit(level, placed);
        fit(level, crusted);
        return true;
    }

    /** World gen tells no neighbours: once all crystal of a feature stands, gives each block its part of it ({@link ShelfCrystalBlock}). */
    public static void fit(WorldGenLevel level, java.util.Collection<BlockPos> crystal) {
        for (BlockPos p : crystal) {
            BlockState was = level.getBlockState(p);
            if (!(was.getBlock() instanceof ShelfCrystalBlock b)) continue;
            BlockState is = b.fit(level, p);
            if (is != was) level.setBlock(p, is, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Rim patches (Dec 21): where the chunk's own island tops lie near an edge (a column 2 blocks off falls away by more
     * than 3, or is open sea) and the patch field ranks high, the top End Stone turns to Void Slate, so the Shelf's rims
     * read darker than its crusted middles. A pure function of position and seed, reading only the chunk and 2 blocks
     * round it, so chunks agree whichever is made first.
     */
    private static void rimSlate(WorldGenLevel level, long seed, int[] tops, int x0, int z0) {
        double cover = io.github.rowena151.endoverhaul.config.CathedralConfig.rimCover();
        if (cover <= 0) return;
        int scale = io.github.rowena151.endoverhaul.config.CathedralConfig.rimScale();
        BlockState slate = io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256; i++) {
            int y = tops[i];
            if (y == Integer.MIN_VALUE) continue;
            int x = x0 + (i & 15), z = z0 + (i >> 4);
            if (!rimEdge(level, x, y, z)) continue;
            if (io.github.rowena151.endoverhaul.ground.GroundMath.patchRank(seed ^ 0x5A17E5L, x, z, scale) < 1 - cover) continue;
            if (!level.getBlockState(m.set(x, y, z)).is(Blocks.END_STONE)) continue; // crusted already, or a spire's foot
            level.setBlock(m, slate, Block.UPDATE_CLIENTS);
        }
    }

    /** Whether the island top at (x, y, z) is near its edge: a column 2 blocks off is much lower, or empty. */
    static boolean rimEdge(WorldGenLevel level, int x, int y, int z) {
        int[][] off = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}};
        for (int[] o : off) {
            int h = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x + o[0], z + o[1]) - 1;
            if (h < y - 3) return true;
        }
        return false;
    }

    /** Whether chunk (cx, cz) has had its features (its own shelf) made already. */
    private static boolean decorated(WorldGenLevel level, int cx, int cz) {
        if (!level.hasChunk(cx, cz)) return false;
        return level.getChunk(cx, cz).getPersistedStatus().isOrAfter(ChunkStatus.FEATURES);
    }

    /**
     * The bounding boxes of the structure pieces that reach this chunk or the chunks around it (looked up from the
     * chunks' structure references, as the structure manager does; the starts are in reach of a feature).
     */
    private static java.util.List<BoundingBox> structureBoxes(WorldGenLevel level, int cx, int cz) {
        java.util.List<BoundingBox> boxes = new java.util.ArrayList<>();
        java.util.Set<StructureStart> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        int minX = (cx << 4) - 8, maxX = (cx << 4) + 23, minZ = (cz << 4) - 8, maxZ = (cz << 4) + 23;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                if (!level.hasChunk(cx + dx, cz + dz)) continue;
                for (var e : level.getChunk(cx + dx, cz + dz).getAllReferences().entrySet())
                    for (long ref : e.getValue()) {
                        int sx = net.minecraft.world.level.ChunkPos.getX(ref), sz = net.minecraft.world.level.ChunkPos.getZ(ref);
                        if (!level.hasChunk(sx, sz)) continue;
                        StructureStart start = level.getChunk(sx, sz, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(e.getKey());
                        if (start == null || !start.isValid() || !seen.add(start)) continue;
                        for (var piece : start.getPieces()) {
                            BoundingBox b = piece.getBoundingBox();
                            if (b.maxX() >= minX && b.minX() <= maxX && b.maxZ() >= minZ && b.minZ() <= maxZ) boxes.add(b);
                        }
                    }
            }
        return boxes;
    }

    /** Whether a structure piece stands on, or holds, the column's top at (x, y, z) or the island under it. */
    private static boolean built(java.util.List<BoundingBox> boxes, int x, int y, int z) {
        for (BoundingBox b : boxes)
            if (x >= b.minX() && x <= b.maxX() && z >= b.minZ() && z <= b.maxZ() && b.minY() <= y + 1 && b.maxY() >= y - 48) return true;
        return false;
    }

    /**
     * Crusts the island: patches of its top turn to Shelf Crystal (the patches follow a noise of position, so they run
     * across chunks), and crystal hangs in short teeth from its underside. The teeth are drawn from a random of the
     * column's own, so they do not depend on which chunk crusts it or in what order.
     */
    private static void crust(WorldGenLevel level, long seed, int[] tops, int w, int land, int x0, int z0, int minY, BlockState crystal,
            java.util.List<BlockPos> placed) {
        double share = ShelfShapes.crustShare(land, EndOverhaulConfig.shelfSmallIsland(), EndOverhaulConfig.shelfCrustSmall(), EndOverhaulConfig.shelfCrustLarge());
        double hang = EndOverhaulConfig.shelfHangChance() * (land <= EndOverhaulConfig.shelfSmallIsland() ? 2 : 1);
        if (share <= 0 && hang <= 0) return;
        var n = noise(level.getSeed());
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        java.util.List<BlockPos> hung = new java.util.ArrayList<>();
        // The patches follow a noise of position; the line is set per call so that exactly the share of the land looked at
        // lies above it (an islet in a low patch of the noise is crusted all the same).
        double[] v = new double[tops.length];
        int cnt = 0;
        for (int t : tops) if (t != Integer.MIN_VALUE) cnt++;
        double[] sorted = new double[cnt];
        for (int i = 0, k = 0; i < tops.length; i++) {
            if (tops[i] == Integer.MIN_VALUE) continue;
            int x = x0 + i % w, z = z0 + i / w;
            v[i] = 0.75 * n.getValue(x / 20.0, z / 20.0) + 0.25 * n.getValue(x / 5.0, z / 5.0);
            sorted[k++] = v[i];
        }
        java.util.Arrays.sort(sorted);
        int crusted = (int) Math.ceil(share * cnt);
        double line = crusted <= 0 ? Double.MAX_VALUE : sorted[Math.max(0, cnt - crusted)];
        for (int i = 0; i < tops.length; i++) {
            int top = tops[i];
            if (top == Integer.MIN_VALUE) continue;
            int x = x0 + i % w, z = z0 + i / w;
            if (v[i] >= line) {
                level.setBlock(m.set(x, top, z), crystal, Block.UPDATE_CLIENTS);
                placed.add(m.immutable());
            }
            if (hang <= 0) continue;
            RandomSource r = RandomSource.create(seed ^ net.minecraft.util.Mth.getSeed(x, 0, z)); // the column's own, whoever crusts it
            if (r.nextDouble() >= hang) continue;
            // The island's underside: down through its stone to the first air.
            int y = top;
            while (y > minY + 6 && top - y < 48 && !level.getBlockState(m.set(x, y - 1, z)).isAir()) y--;
            if (!level.getBlockState(m.set(x, y, z)).is(Blocks.END_STONE) || !level.getBlockState(m.set(x, y - 1, z)).isAir()) continue;
            level.setBlock(m.set(x, y, z), crystal, Block.UPDATE_CLIENTS);
            hung.add(m.immutable());
            for (int k = 1, len = r.nextInt(4); k <= len; k++) {
                if (!level.getBlockState(m.set(x, y - k, z)).isAir()) break;
                level.setBlock(m, crystal, Block.UPDATE_CLIENTS);
                hung.add(m.immutable());
            }
        }
        fit(level, hung);
    }

    /** Shelf Crystal Buds on the open faces of the spires, small ones commonest; they grow only in a Drift field. */
    private static void buds(WorldGenLevel level, RandomSource r, java.util.List<BlockPos> placed) {
        double chance = EndOverhaulConfig.shelfBudChance();
        if (chance <= 0) return;
        Block[] stages = {ModShelf.SMALL_SHELF_CRYSTAL_BUD.get(), ModShelf.SMALL_SHELF_CRYSTAL_BUD.get(), ModShelf.MEDIUM_SHELF_CRYSTAL_BUD.get(),
                ModShelf.LARGE_SHELF_CRYSTAL_BUD.get(), ModShelf.SHELF_CRYSTAL_CLUSTER.get()};
        for (BlockPos p : placed)
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                if (r.nextDouble() >= chance) continue;
                BlockPos at = p.relative(d);
                if (!level.getBlockState(at).isAir() || !level.getBlockState(p).is(ModShelf.SHELF_CRYSTAL.get())) continue;
                level.setBlock(at, stages[r.nextInt(stages.length)].defaultBlockState().setValue(ShelfCrystalBudBlock.FACING, d), Block.UPDATE_CLIENTS);
            }
    }

    /**
     * Loose clusters of Suspended End Stone hung in the air of a new Drift field (within 8 blocks of the crystal, and
     * within one chunk of the one being decorated, the area a feature may write).
     */
    private static void suspend(WorldGenLevel level, RandomSource r, BlockPos crystal, int cx, int cz) {
        BlockState stone = ModShelf.SUSPENDED_END_STONE.get().defaultBlockState();
        int minX = (cx << 4) - 15, maxX = (cx << 4) + 30, minZ = (cz << 4) - 15, maxZ = (cz << 4) + 30;
        for (int c = 0, n = EndOverhaulConfig.shelfSuspendedClusters(); c < n; c++) {
            BlockPos centre = crystal.offset(r.nextInt(17) - 8, r.nextInt(9) - 2, r.nextInt(17) - 8);
            for (int b = 0, size = 2 + r.nextInt(4); b < size; b++) {
                BlockPos at = centre.offset(r.nextInt(3) - 1, r.nextInt(2) - 1, r.nextInt(3) - 1);
                if (at.getX() < minX || at.getX() > maxX || at.getZ() < minZ || at.getZ() > maxZ) continue;
                if (at.getY() <= level.getMinBuildHeight() || at.getY() >= level.getMaxBuildHeight() - 1) continue;
                if (level.getBlockState(at).isAir()) level.setBlock(at, stone, Block.UPDATE_CLIENTS);
            }
        }
    }
}
