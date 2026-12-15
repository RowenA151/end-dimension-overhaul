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
 * The Crystal Shelf's formations: a few leaning crystal spires on a chunk's End Stone, and sometimes a Drift Crystal
 * crowning the tallest, the heart of a low-gravity pocket. Spire bases stay 3 blocks inside the chunk and lean at most
 * 3 blocks, so every write stays in the area a feature may touch. Uses only the chunk being decorated.
 */
public class CrystalShelfFeature extends Feature<NoneFeatureConfiguration> {
    public CrystalShelfFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int cx = o.getX() >> 4, cz = o.getZ() >> 4;
        BlockState crystal = ModShelf.SHELF_CRYSTAL.get().defaultBlockState();
        BlockPos tallestTop = null;
        int tallest = 0, spires = 0;
        java.util.List<BlockPos> placed = new java.util.ArrayList<>();
        for (int t = 0, n = EndOverhaulConfig.shelfSpires(); t < n * 2 && spires < n; t++) {
            int x = (cx << 4) + 3 + r.nextInt(10), z = (cz << 4) + 3 + r.nextInt(10);
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            if (y <= level.getMinBuildHeight() + 1 || y + 14 >= level.getMaxBuildHeight()) continue;
            if (!level.getBlockState(new BlockPos(x, y - 1, z)).is(Blocks.END_STONE)) continue;
            if (!level.getBiome(new BlockPos(x, y, z)).is(DriftFields.SHELF_BIOME)) continue; // follow the biome's edge, not the chunk's
            int h = 4 + r.nextInt(9);
            double lx = (r.nextDouble() * 2 - 1) * 3.0 / h, lz = (r.nextDouble() * 2 - 1) * 3.0 / h; // lean, ≤3 blocks
            BlockPos top = null;
            int lastX = x, lastZ = z;
            for (int i = 0; i < h; i++) {
                int px = x + (int) Math.round(lx * i), pz = z + (int) Math.round(lz * i);
                // Where the lean steps over, fill under the new column so the spire stays joined face to face.
                if (i > 0 && (px != lastX || pz != lastZ)) {
                    BlockPos under = new BlockPos(px, y + i - 1, pz);
                    if (level.getBlockState(under).isAir()) { level.setBlock(under, crystal, Block.UPDATE_CLIENTS); placed.add(under); }
                    if (px != lastX && pz != lastZ) {
                        BlockPos side = new BlockPos(px, y + i - 1, lastZ);
                        if (level.getBlockState(side).isAir()) { level.setBlock(side, crystal, Block.UPDATE_CLIENTS); placed.add(side); }
                    }
                }
                lastX = px;
                lastZ = pz;
                int w = i < h / 3 ? 1 : 0; // a 2x2 foot, then a single column
                for (int dx = 0; dx <= w; dx++)
                    for (int dz = 0; dz <= w; dz++) {
                        BlockPos at = new BlockPos(px + dx, y + i, pz + dz);
                        if (level.getBlockState(at).isAir()) { level.setBlock(at, crystal, Block.UPDATE_CLIENTS); placed.add(at); }
                    }
                top = new BlockPos(px, y + i, pz);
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
        return spires > 0;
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
