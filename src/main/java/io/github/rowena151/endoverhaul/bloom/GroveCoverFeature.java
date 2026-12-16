package io.github.rowena151.endoverhaul.bloom;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The ground cover of a living domain: patches of Breath Moss and Grove Sprouts on its End Stone, as many as the
 * domain's lushness at the chunk allows ({@link GroveLushness}: full at the Eyrie, thin at the edge, none outside).
 * Uses only the chunk being decorated and the lattice's pure maths, so it is thread safe.
 */
public class GroveCoverFeature extends Feature<NoneFeatureConfiguration> {
    public GroveCoverFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int x0 = (o.getX() >> 4) << 4, z0 = (o.getZ() >> 4) << 4;
        ClusterLattice l = EndLattice.forSeed(level.getSeed());
        double lush = GroveLushness.at(l, x0 + 8, z0 + 8);
        if (lush <= 0) return false;
        BlockState moss = ModBloom.BREATH_MOSS.get().defaultBlockState(), sprout = ModBloom.GROVE_SPROUT.get().defaultBlockState();
        int placed = 0;
        int patches = (int) Math.floor(EndOverhaulConfig.groveMossPatches() * lush + r.nextDouble());
        for (int p = 0; p < patches; p++) {
            int cx = x0 + 3 + r.nextInt(10), cz = z0 + 3 + r.nextInt(10);
            for (int i = 0; i < EndOverhaulConfig.groveMossPatchSize(); i++) {
                int bx = cx + r.nextInt(7) - 3, bz = cz + r.nextInt(7) - 3;
                placed += set(level, bx, bz, moss) ? 1 : 0;
            }
        }
        int sprouts = (int) Math.floor(EndOverhaulConfig.groveSprouts() * lush + r.nextDouble());
        for (int i = 0; i < sprouts; i++)
            placed += set(level, x0 + r.nextInt(16), z0 + r.nextInt(16), sprout) ? 1 : 0;
        return placed > 0;
    }

    /** Sets {@code state} on the ground of column (x, z) if it is open End Stone ground inside a domain. */
    private static boolean set(WorldGenLevel level, int x, int z, BlockState state) {
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        if (y <= level.getMinBuildHeight() + 1) return false;
        BlockPos p = new BlockPos(x, y, z);
        if (!level.getBlockState(p).isAir() || !level.getBlockState(p.below()).is(ModBloom.BREATHBLOOM_SOIL)) return false;
        if (!state.canSurvive(level, p)) return false;
        level.setBlock(p, state, 2);
        return true;
    }
}
