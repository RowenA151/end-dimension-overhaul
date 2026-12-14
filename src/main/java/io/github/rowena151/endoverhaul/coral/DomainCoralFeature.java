package io.github.rowena151.endoverhaul.coral;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModCoral;
import io.github.rowena151.endoverhaul.worldgen.ChainPostFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Patches of Domain Coral on the End Stone of domain land, likelier toward the Eyrie (every domain starts alive). Uses
 * only the seed's lattice and the chunk being decorated, so it is safe on any world-gen thread.
 */
public class DomainCoralFeature extends Feature<NoneFeatureConfiguration> {
    public DomainCoralFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Whether chunk (cx, cz) holds a coral patch: a fixed roll per chunk, likelier toward the Eyrie. */
    public static boolean holdsPatch(long seed, ClusterLattice l, int cx, int cz) {
        int e = l.settings().endScale();
        double x = (cx * 16 + 8.0) / e, z = (cz * 16 + 8.0) / e;
        Cluster c = l.nearestCluster(x, z);
        if (!c.inDomain(x, z)) return false;
        double d = c.distance(x, z) / Math.max(1, c.domainRadius());
        return io.github.rowena151.endoverhaul.city.CityState.roll(seed, cx, 0, cz, 11)
                < ChainPostFeature.chance(d, EndOverhaulConfig.coralChanceCenter(), EndOverhaulConfig.coralChanceEdge());
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int cx = o.getX() >> 4, cz = o.getZ() >> 4;
        ClusterLattice l = EndLattice.forSeed(level.getSeed());
        if (!holdsPatch(level.getSeed(), l, cx, cz)) return false;
        int e = l.settings().endScale();
        BlockState coral = ModCoral.DOMAIN_CORAL.get().defaultBlockState();
        int placed = 0, size = EndOverhaulConfig.coralPatchSize();
        for (int t = 0; t < 4 && placed == 0; t++) {
            // A patch centre a little inside the chunk, so the patch stays in the chunks this feature may write.
            int px = (cx << 4) + 3 + r.nextInt(10), pz = (cz << 4) + 3 + r.nextInt(10);
            for (int i = 0; i < size * 3 && placed < size; i++) {
                int x = px + r.nextInt(7) - 3, z = pz + r.nextInt(7) - 3;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                if (y <= level.getMinBuildHeight() + 1) continue;
                BlockPos at = new BlockPos(x, y, z);
                if (!level.getBlockState(at).isAir() || !DomainCoralBlock.ground(level.getBlockState(at.below()))) continue;
                // Each coral inside the domain itself, or it would bleach at its first tick.
                double bx = (x + 0.5) / e, bz = (z + 0.5) / e;
                if (!l.nearestCluster(bx, bz).inDomain(bx, bz)) continue;
                level.setBlock(at, coral, Block.UPDATE_CLIENTS);
                placed++;
            }
        }
        return placed > 0;
    }
}
