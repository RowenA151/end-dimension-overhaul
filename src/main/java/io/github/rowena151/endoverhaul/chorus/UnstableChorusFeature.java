package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Unstable Chorus in the wild: at a domain's edge (thickest at the edge itself, a little past it) and all through a
 * dying or dead domain ({@link ChorusMix#unstableShare}). Each plant starts four blocks inside its chunk with a small
 * spread. Uses only the seed's lattice, the domain registry's world-gen view and the region being decorated: thread safe.
 */
public class UnstableChorusFeature extends Feature<NoneFeatureConfiguration> {
    public UnstableChorusFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** The unstable share at End block (x, z): 0 outside a domain's reach. */
    public static double share(ClusterLattice l, double x, double z) {
        int e = l.settings().endScale();
        Cluster c = EndZones.domainCluster(l, x / e, z / e);
        if (c.domainRadius() <= 0) return 0;
        double frac = c.distance(x / e, z / e) / c.domainRadius();
        if (frac > 1 + EndOverhaulConfig.unstableEdgeBeyond()) return 0;
        var entry = io.github.rowena151.endoverhaul.domain.DomainRegistry.viewOf(c.cell());
        boolean dead = entry != null && entry.state() != io.github.rowena151.endoverhaul.domain.DomainState.ACTIVE;
        return ChorusMix.unstableShare(frac, dead, EndOverhaulConfig.unstableEdgeStart(), EndOverhaulConfig.unstableEdgeShare(),
                EndOverhaulConfig.unstableDeadShare());
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int x0 = (o.getX() >> 4) << 4, z0 = (o.getZ() >> 4) << 4;
        double share = share(EndLattice.forSeed(level.getSeed()), x0 + 8, z0 + 8);
        if (share <= 0) return false;
        int n = (int) Math.floor(EndOverhaulConfig.unstablePlants() * share + r.nextDouble());
        boolean any = false;
        for (int i = 0; i < n; i++) {
            int x = x0 + 4 + r.nextInt(8), z = z0 + 4 + r.nextInt(8);
            if (!io.github.rowena151.endoverhaul.worldgen.EyrieGen.clearForChorus(level.getSeed(), x, z)) continue;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            if (y <= level.getMinBuildHeight() + 1) continue;
            BlockPos at = new BlockPos(x, y, z);
            if (!level.isEmptyBlock(at) || !StabilisedChorusFlowerBlock.rootsIn(level.getBlockState(at.below()))) continue;
            any |= ChorusGrowth.grow(level, at, r, EndOverhaulConfig.unstableSpread(), ChorusType.UNSTABLE);
        }
        return any;
    }
}
