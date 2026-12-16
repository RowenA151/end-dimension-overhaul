package io.github.rowena151.endoverhaul.shelf;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Crystal Shelf's formations. Every island in the biome reads as shelf: patches of its top are crusted with Shelf
 * Crystal, crystal hangs from its underside, and leaning crystal spires stand on it, the tallest sometimes crowned
 * with a Drift Crystal, the heart of a low-gravity pocket. A small island (few land columns in the chunk) is crusted
 * much more heavily, so the scattered islets of the outer Wastes are themselves the shelf.
 * <p>
 * Land is found by the final surface heightmap, which follows the rough terrain cut earlier in the same chunk (the
 * world-gen heightmap does not: spires used to be set in the air above a terraced island, or not at all). Spire bases
 * stay 3 blocks inside the chunk and lean at most 3 blocks, so every write stays in the area a feature may touch. Uses
 * only the chunk being decorated; the crust's patches are a pure function of position and seed, so chunks agree.
 */
public class CrystalShelfFeature extends Feature<NoneFeatureConfiguration> {
    private static final java.util.concurrent.ConcurrentHashMap<Long, net.minecraft.world.level.levelgen.synth.SimplexNoise> NOISE = new java.util.concurrent.ConcurrentHashMap<>();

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
        // The island tops of this chunk that lie in the biome (asked once per 4x4, the grain biomes have).
        int[] tops = new int[256];
        int land = 0;
        byte[] shelf = new byte[16]; // 0 not asked, 1 Shelf, 2 not
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4);
            tops[i] = Integer.MIN_VALUE;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            if (y <= minY + 1 || y + 16 >= level.getMaxBuildHeight()) continue;
            if (!level.getBlockState(m.set(x, y, z)).is(Blocks.END_STONE)) continue; // open sea, a tear spire, someone's structure
            int q = ((i & 15) >> 2) + ((i >> 4) >> 2) * 4;
            if (shelf[q] == 0) shelf[q] = (byte) (level.getBiome(m.set(x, y, z)).is(DriftFields.SHELF_BIOME) ? 1 : 2);
            if (shelf[q] != 1) continue; // follow the biome's edge, not the chunk's
            tops[i] = y;
            land++;
        }
        // The rim: islets that reach over the chunk's edge (a neighbour's end_island may set them after that
        // neighbour's own shelf has been made), up to 8 blocks into the chunks around.
        int[] rim = new int[32 * 32];
        int rimLand = 0;
        for (int i = 0; i < rim.length; i++) {
            int lx = (i & 31) - 8, lz = (i >> 5) - 8, x = x0 + lx, z = z0 + lz;
            rim[i] = Integer.MIN_VALUE;
            if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16) continue; // the chunk's own
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            if (y <= minY + 1 || y + 16 >= level.getMaxBuildHeight()) continue;
            if (!level.getBlockState(m.set(x, y, z)).is(Blocks.END_STONE)) continue;
            if (!level.getBiome(m.set(x, y, z)).is(DriftFields.SHELF_BIOME)) continue;
            rim[i] = y;
            rimLand++;
        }
        if (land == 0 && rimLand == 0) return false;
        java.util.List<BlockPos> placed = new java.util.ArrayList<>();
        if (land > 0) crust(level, r, tops, 16, land, x0, z0, minY, crystal, placed);
        if (rimLand > 0) crust(level, r, rim, 32, Math.min(rimLand, 256), x0 - 8, z0 - 8, minY, crystal, placed);
        if (land == 0) {
            buds(level, r, placed);
            return true;
        }

        BlockPos tallestTop = null;
        int tallest = 0, spires = 0;
        // Spires stand on land 3 blocks inside the chunk: pick among the columns that are land, so an islet is not missed.
        java.util.List<Integer> feet = new java.util.ArrayList<>();
        for (int i = 0; i < 256; i++)
            if (tops[i] != Integer.MIN_VALUE && (i & 15) >= 3 && (i & 15) <= 12 && (i >> 4) >= 3 && (i >> 4) <= 12) feet.add(i);
        for (int n = Math.min(EndOverhaulConfig.shelfSpires(), 1 + feet.size() / 24); spires < n && !feet.isEmpty(); ) {
            int i = feet.remove(r.nextInt(feet.size()));
            int x = x0 + (i & 15), z = z0 + (i >> 4), y = tops[i] + 1;
            int h = 4 + r.nextInt(9);
            double lx = (r.nextDouble() * 2 - 1) * 3.0 / h, lz = (r.nextDouble() * 2 - 1) * 3.0 / h; // lean, ≤3 blocks
            BlockPos top = null;
            int lastX = x, lastZ = z;
            for (int k = 0; k < h; k++) {
                int px = x + (int) Math.round(lx * k), pz = z + (int) Math.round(lz * k);
                // Where the lean steps over, fill under the new column so the spire stays joined face to face.
                if (k > 0 && (px != lastX || pz != lastZ)) {
                    BlockPos under = new BlockPos(px, y + k - 1, pz);
                    if (level.getBlockState(under).isAir()) { level.setBlock(under, crystal, Block.UPDATE_CLIENTS); placed.add(under); }
                    if (px != lastX && pz != lastZ) {
                        BlockPos side = new BlockPos(px, y + k - 1, lastZ);
                        if (level.getBlockState(side).isAir()) { level.setBlock(side, crystal, Block.UPDATE_CLIENTS); placed.add(side); }
                    }
                }
                lastX = px;
                lastZ = pz;
                int w = k < h / 3 ? 1 : 0; // a 2x2 foot, then a single column
                for (int dx = 0; dx <= w; dx++)
                    for (int dz = 0; dz <= w; dz++) {
                        BlockPos at = new BlockPos(px + dx, y + k, pz + dz);
                        if (level.getBlockState(at).isAir()) { level.setBlock(at, crystal, Block.UPDATE_CLIENTS); placed.add(at); }
                    }
                top = new BlockPos(px, y + k, pz);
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
        return true;
    }

    /**
     * Crusts the island: patches of its top turn to Shelf Crystal (the patches follow a noise of position, so they run
     * across chunks), and crystal hangs in short teeth from its underside.
     */
    private static void crust(WorldGenLevel level, RandomSource r, int[] tops, int w, int land, int x0, int z0, int minY, BlockState crystal,
            java.util.List<BlockPos> placed) {
        double share = ShelfShapes.crustShare(land, EndOverhaulConfig.shelfSmallIsland(), EndOverhaulConfig.shelfCrustSmall(), EndOverhaulConfig.shelfCrustLarge());
        double hang = EndOverhaulConfig.shelfHangChance() * (land <= EndOverhaulConfig.shelfSmallIsland() ? 2 : 1);
        if (share <= 0 && hang <= 0) return;
        var n = noise(level.getSeed());
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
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
            if (hang <= 0 || r.nextDouble() >= hang) continue;
            // The island's underside: down through its stone to the first air.
            int y = top;
            while (y > minY + 6 && top - y < 48 && !level.getBlockState(m.set(x, y - 1, z)).isAir()) y--;
            if (!level.getBlockState(m.set(x, y, z)).is(Blocks.END_STONE) || !level.getBlockState(m.set(x, y - 1, z)).isAir()) continue;
            level.setBlock(m.set(x, y, z), crystal, Block.UPDATE_CLIENTS);
            for (int k = 1, len = r.nextInt(4); k <= len; k++) {
                if (!level.getBlockState(m.set(x, y - k, z)).isAir()) break;
                level.setBlock(m, crystal, Block.UPDATE_CLIENTS);
            }
        }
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
