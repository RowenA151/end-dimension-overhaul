package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Scatters Chain Posts over domain land: at most one per chunk, likelier toward the Eyrie. Uses only the seed's
 * lattice and the chunk being decorated, so it is safe on any world-gen thread.
 */
public class ChainPostFeature extends Feature<NoneFeatureConfiguration> {
    public ChainPostFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Chance of a post in a chunk at fraction {@code d} (0 at the Eyrie, 1 at the edge) of the domain's radius. */
    public static double chance(double d, double center, double edge) {
        double t = Math.max(0.0, Math.min(1.0, d));
        return edge + (center - edge) * (1.0 - t);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        ClusterLattice l = EndLattice.forSeed(level.getSeed());
        int e = l.settings().endScale();
        int x = (o.getX() & ~15) + r.nextInt(16), z = (o.getZ() & ~15) + r.nextInt(16);
        Cluster c = l.nearestCluster((double) x / e, (double) z / e);
        if (!c.inDomain((double) x / e, (double) z / e)) return false;
        double d = c.distance((double) x / e, (double) z / e) / Math.max(1, c.domainRadius());
        if (r.nextDouble() >= chance(d, EndOverhaulConfig.postChanceCenter(), EndOverhaulConfig.postChanceEdge())) return false;
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        if (y <= level.getMinBuildHeight() + 1) return false;
        BlockPos at = new BlockPos(x, y, z);
        var below = level.getBlockState(at.below());
        if (!below.is(Blocks.END_STONE) && !below.is(BlockTags.BASE_STONE_OVERWORLD)) return false;
        if (!level.getBlockState(at).isAir()) return false;
        level.setBlock(at, ModDomain.CHAIN_POST.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        return true;
    }

}
