package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.terrain.Rubble;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A floating islet (Dec 22), in place of vanilla's {@code end_island} plate, which looked the same everywhere: a lump of
 * one to three lobes ({@link Rubble}, as the Ribbons' loose chunks), some thin and tilted, some trailing a long root, its
 * underside darkening to Void Slate like the big islands'. Fills air only, reaches at most 15 blocks from its middle (the
 * area a feature may write), and reads nothing but the region it is given, so any world-gen thread may place it.
 */
public class IsletFeature extends Feature<NoneFeatureConfiguration> {
    /** Farthest an islet may reach from its middle column, blocks. */
    static final int REACH = 15;

    public IsletFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        double kind = r.nextDouble();
        Rubble.Shape shape = kind < OpenLandConfig.isletShardShare() ? OpenLandConfig.isletShard()
                : kind < OpenLandConfig.isletShardShare() + OpenLandConfig.isletRootShare() ? OpenLandConfig.isletRoot() : OpenLandConfig.islet();
        Rubble.Lump lump = new Rubble.Lump();
        Rubble.make(r.nextLong(), 0, 0, o.getX(), o.getZ(), o.getY(), shape, lump);
        BlockState stone = Blocks.END_STONE.defaultBlockState();
        BlockState dark = (level.getBiome(o).is(ModPatchBiomes.OBSIDIAN_WASTES) ? Blocks.OBSIDIAN : ModGround.VOID_SLATE.get()).defaultBlockState();
        double tip = OpenLandConfig.isletDarkTip(), deepest = 0;
        for (int k = 0; k < lump.n; k++) deepest = Math.max(deepest, lump.down[k] - lump.h[k]);
        int reach = Math.min(REACH, (int) Math.ceil(lump.extent));
        double[] span = new double[3];
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++) {
                int x = o.getX() + dx, z = o.getZ() + dz;
                for (int k = 0; k < lump.n; k++) {
                    if (!Rubble.span(lump, k, x, z, span)) continue;
                    int hi = (int) Math.floor(span[0]), lo = Math.max((int) Math.ceil(span[1]), level.getMinBuildHeight() + 1);
                    for (int y = hi; y >= lo; y--) {
                        if (!level.getBlockState(m.set(x, y, z)).isAir()) continue;
                        // the dark starts at a ragged line down the islet, never on the skin of its top
                        boolean low = y < hi - 1 && o.getY() - y > deepest * (1 - tip) + r.nextInt(3) - 1;
                        level.setBlock(m, low ? dark : stone, Block.UPDATE_CLIENTS);
                        placed = true;
                    }
                }
            }
        return placed;
    }
}
