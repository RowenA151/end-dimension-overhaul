package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.MarginConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The First's waymarks along their causeways (Dec 21): every {@code margin.causewayWaymarkEvery}-th stone carries the
 * First's ground marker at its middle, an End Rod on the stone's top, so the chain reads from far above. The stones come
 * from {@link CausewayStones} (seed maths); only a stone whose middle is in this chunk is marked, and only on End Stone
 * ground open above, so every write stays in the chunk (C2ME safe).
 */
public class CausewayWaymarkFeature extends Feature<NoneFeatureConfiguration> {
    public CausewayWaymarkFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        int every = MarginConfig.causewayWaymarkEvery();
        if (every <= 0) return false;
        WorldGenLevel level = ctx.level();
        var cw = CausewayStones.of(EndLattice.forSeed(level.getSeed()));
        if (cw == null) return false;
        int x0 = ctx.origin().getX() >> 4 << 4, z0 = ctx.origin().getZ() >> 4 << 4;
        boolean any = false;
        for (var s : cw.waymarks(x0, z0, x0 + 15, z0 + 15, every)) {
            int x = (int) Math.floor(s.x()), z = (int) Math.floor(s.z());
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            if (y <= level.getMinBuildHeight() + 1) continue;
            BlockPos top = new BlockPos(x, y, z);
            if (!level.getBlockState(top).is(Blocks.END_STONE) || !level.getBlockState(top.above()).isAir()) continue;
            level.setBlock(top.above(), Blocks.END_ROD.defaultBlockState(), 2);
            any = true;
        }
        return any;
    }
}
