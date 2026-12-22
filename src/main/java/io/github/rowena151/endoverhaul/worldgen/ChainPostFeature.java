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

    /**
     * Whether chunk (cx, cz) is one that holds a post: a fixed roll per chunk at {@link #chance}, measured from the
     * chunk's centre. World gen and the domain's replanting use the same set, so replanting restores the domain and
     * never thickens it. Pure apart from the config read.
     */
    public static boolean holdsPost(long seed, ClusterLattice l, int cx, int cz) {
        int e = l.settings().endScale();
        double x = (cx * 16 + 8.0) / e, z = (cz * 16 + 8.0) / e;
        // Any dragon's domain holds posts, a wild one's too (V1-A: every wild dragon grounds fliers in its own).
        var c = l.domainAt(x, z).orElse(null);
        if (c == null) return false;
        double d = c.distance(x, z) / Math.max(1, c.radius());
        return io.github.rowena151.endoverhaul.city.CityState.roll(seed, cx, 0, cz, 7)
                < chance(d, EndOverhaulConfig.postChanceCenter(), EndOverhaulConfig.postChanceEdge());
    }

    /** Tries this many spots in a chunk for bare ground. */
    public static final int TRIES = 8;

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        ClusterLattice l = EndLattice.forSeed(level.getSeed());
        int cx = o.getX() >> 4, cz = o.getZ() >> 4;
        if (!holdsPost(level.getSeed(), l, cx, cz)) return false;
        for (int i = 0; i < TRIES; i++) {
            int x = (cx << 4) + r.nextInt(16), z = (cz << 4) + r.nextInt(16);
            if (EyrieGen.onWildNest(level.getSeed(), x, z, 0)) continue; // the rim is laid there
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            if (y <= level.getMinBuildHeight() + 1) continue;
            BlockPos at = new BlockPos(x, y, z);
            var below = level.getBlockState(at.below());
            if (!io.github.rowena151.endoverhaul.registry.ModGround.postGround(below) && !below.is(BlockTags.BASE_STONE_OVERWORLD)) continue;
            if (!level.getBlockState(at).isAir()) continue;
            level.setBlock(at, ModDomain.CHAIN_POST.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            return true;
        }
        return false;
    }
}
