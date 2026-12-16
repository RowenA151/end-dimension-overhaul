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
 * domain's lushness at the chunk allows ({@link GroveLushness}: full at the Eyrie, thin at the edge, none outside, none in a dead domain).
 * Uses only the chunk being decorated, the lattice's pure maths and the domain registry's world-gen view, so it is thread safe.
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
        double lush = GroveLushness.living(l, x0 + 8, z0 + 8);
        if (lush <= 0) return false;
        BlockState moss = ModBloom.BREATH_MOSS.get().defaultBlockState(), sprout = ModBloom.GROVE_SPROUT.get().defaultBlockState();
        // The chunk's open ground: patches start on it, so an island in a corner of the chunk is not missed.
        java.util.List<Integer> ground = new java.util.ArrayList<>();
        for (int i = 0; i < 256; i++)
            if (open(level, x0 + (i & 15), z0 + (i >> 4))) ground.add(i);
        if (ground.isEmpty()) return false;
        double share = Math.min(1.0, ground.size() / 64.0); // a quarter chunk of ground takes the full count
        int placed = 0;
        int patches = (int) Math.floor(EndOverhaulConfig.groveMossPatches() * lush * share + r.nextDouble());
        for (int p = 0; p < patches; p++) {
            int c = ground.get(r.nextInt(ground.size())), cx = x0 + (c & 15), cz = z0 + (c >> 4);
            for (int i = 0; i < EndOverhaulConfig.groveMossPatchSize(); i++) {
                int bx = Math.max(x0, Math.min(x0 + 15, cx + r.nextInt(5) - 2)), bz = Math.max(z0, Math.min(z0 + 15, cz + r.nextInt(5) - 2));
                placed += set(level, bx, bz, moss) ? 1 : 0;
            }
        }
        int sprouts = (int) Math.floor(EndOverhaulConfig.groveSprouts() * lush * share + r.nextDouble());
        for (int i = 0; i < sprouts; i++) {
            int c = ground.get(r.nextInt(ground.size()));
            placed += set(level, x0 + (c & 15), z0 + (c >> 4), sprout) ? 1 : 0;
        }
        return placed > 0;
    }

    /** Whether column (x, z) is open ground: air over a soil block at the surface. */
    private static boolean open(WorldGenLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        if (y <= level.getMinBuildHeight() + 1) return false;
        BlockPos p = new BlockPos(x, y, z);
        return level.getBlockState(p).isAir() && level.getBlockState(p.below()).is(ModBloom.BREATHBLOOM_SOIL);
    }

    /** Sets {@code state} on the ground of column (x, z) if it is open End Stone ground inside a domain. */
    private static boolean set(WorldGenLevel level, int x, int z, BlockState state) {
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        if (y <= level.getMinBuildHeight() + 1) return false;
        BlockPos p = new BlockPos(x, y, z);
        if (!level.getBlockState(p).isAir() || !level.getBlockState(p.below()).is(ModBloom.BREATHBLOOM_SOIL)) return false;
        if (!state.canSurvive(level, p)) return false;
        level.setBlock(p, state, 2);
        return true;
    }
}
