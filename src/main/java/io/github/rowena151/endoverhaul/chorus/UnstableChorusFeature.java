package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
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
 * Unstable Chorus in the wild: at a domain's edge, main or wild (thickest at the edge itself, a little past it;
 * {@link ChorusMix#unstableShare}), gathered in thickets with open land between. World gen reads only the seeded domains, never whether one is dead (V1-D). Each plant starts four blocks inside its chunk with a small
 * spread. Uses only the seed's lattice and the region being decorated: thread safe.
 */
public class UnstableChorusFeature extends Feature<NoneFeatureConfiguration> {
    private static final long THICKET_SALT = 0x5BE0CD19137E2179L;

    public UnstableChorusFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** The unstable share at End block (x, z): 0 outside a domain's reach. */
    public static double share(ClusterLattice l, double x, double z) {
        // The nearest dragon's domain, main or wild, as seeded (V1-D): world gen never reads whether it is dead.
        double frac = io.github.rowena151.endoverhaul.worldgen.EndBiomes.domainFraction(l, x, z);
        if (frac > 1 + EndOverhaulConfig.unstableEdgeBeyond()) return 0;
        return ChorusMix.unstableShare(frac, false, EndOverhaulConfig.unstableEdgeStart(), EndOverhaulConfig.unstableEdgeShare(),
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
        boolean thicket = GroundMath.patchRank(level.getSeed() ^ THICKET_SALT, x0 + 8, z0 + 8, OpenLandConfig.thicketScale()) > 1 - OpenLandConfig.thicketCover();
        double density = thicket ? OpenLandConfig.thicketDensity() : OpenLandConfig.thicketLone();
        int n = (int) Math.floor(EndOverhaulConfig.unstablePlants() * share * density + r.nextDouble());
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
