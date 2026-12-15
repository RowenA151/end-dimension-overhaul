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
                    if (level.getBlockState(under).isAir()) level.setBlock(under, crystal, Block.UPDATE_CLIENTS);
                    if (px != lastX && pz != lastZ) {
                        BlockPos side = new BlockPos(px, y + i - 1, lastZ);
                        if (level.getBlockState(side).isAir()) level.setBlock(side, crystal, Block.UPDATE_CLIENTS);
                    }
                }
                lastX = px;
                lastZ = pz;
                int w = i < h / 3 ? 1 : 0; // a 2x2 foot, then a single column
                for (int dx = 0; dx <= w; dx++)
                    for (int dz = 0; dz <= w; dz++) {
                        BlockPos at = new BlockPos(px + dx, y + i, pz + dz);
                        if (level.getBlockState(at).isAir()) level.setBlock(at, crystal, Block.UPDATE_CLIENTS);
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
        }
        return spires > 0;
    }
}
