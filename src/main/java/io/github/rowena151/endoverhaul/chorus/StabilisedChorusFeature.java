package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.worldgen.ChainPostFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Grown Stabilised Chorus on the End Stone of domain land, likelier toward the Eyrie. Uses only the seed's lattice and
 * the chunk being decorated (each plant stays inside it), so it is safe on any world-gen thread.
 */
public class StabilisedChorusFeature extends Feature<NoneFeatureConfiguration> {
    public StabilisedChorusFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Whether chunk (cx, cz) holds a plant: a fixed roll per chunk, likelier toward the Eyrie. */
    public static boolean holdsPlant(long seed, ClusterLattice l, int cx, int cz) {
        int e = l.settings().endScale();
        double x = (cx * 16 + 8.0) / e, z = (cz * 16 + 8.0) / e;
        // Any dragon's domain, main or wild (V1-D), by the seeded nests: never the live state.
        var dom = l.domainAt(x, z);
        if (dom.isEmpty()) return false;
        double d = dom.get().distance(x, z) / Math.max(1, dom.get().radius());
        return io.github.rowena151.endoverhaul.city.CityState.roll(seed, cx, 0, cz, 13)
                < ChainPostFeature.chance(d, EndOverhaulConfig.stabilisedChanceCenter(), EndOverhaulConfig.stabilisedChanceEdge());
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int cx = o.getX() >> 4, cz = o.getZ() >> 4;
        ClusterLattice l = EndLattice.forSeed(level.getSeed());
        if (!holdsPlant(level.getSeed(), l, cx, cz)) return false;
        int e = l.settings().endScale();
        for (int t = 0; t < 6; t++) {
            // Two blocks in from the chunk's edge: the arms reach one block out, the room check two.
            int x = (cx << 4) + 2 + r.nextInt(12), z = (cz << 4) + 2 + r.nextInt(12);
            double bx = (x + 0.5) / e, bz = (z + 0.5) / e;
            if (l.domainAt(bx, bz).isEmpty()) continue;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            if (y <= level.getMinBuildHeight() + 1) continue;
            BlockPos ground = new BlockPos(x, y - 1, z);
            if (!io.github.rowena151.endoverhaul.worldgen.EyrieGen.clearForChorus(level.getSeed(), x, z, 2)) continue; // its arms reach one out
            if (!level.getBlockState(ground).is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND)) continue;
            if (StabilisedChorusFlowerBlock.generate(level, ground)) return true;
        }
        return false;
    }
}
