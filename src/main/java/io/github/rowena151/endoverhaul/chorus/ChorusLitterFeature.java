package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Chorus Litter under chorus, in every End biome and thickest in the Groves: bare End Stone beside a chorus stem may
 * get a layer. Runs after vegetal decoration, so the chorus is there; writes only inside its own chunk and reads at
 * most two blocks past it, so it is safe on any world-gen thread.
 */
public class ChorusLitterFeature extends Feature<NoneFeatureConfiguration> {
    public ChorusLitterFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int x0 = o.getX() & ~15, z0 = o.getZ() & ~15;
        ClusterLattice l = EndLattice.forSeed(level.getSeed());
        // One zone per chunk is plenty: Groves are hundreds of blocks across.
        boolean grove = EndZones.zone(l, x0 + 8.5, z0 + 8.5, EndOverhaulConfig.biomeMargin(), EndOverhaulConfig.biomeDeep(),
                EndOverhaulConfig.shelfStart()) == EndZones.Zone.GROVE;
        double chance = grove ? EndOverhaulConfig.litterGenChanceGrove() : EndOverhaulConfig.litterGenChanceElsewhere();
        if (chance <= 0) return false;
        BlockState litter = ModChorusWood.CHORUS_LITTER.get().defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), q = new BlockPos.MutableBlockPos();
        int placed = 0;
        // Only columns whose whole 5x5 look-around lies in this chunk, so litter never depends on which neighbour decorated first.
        for (int x = x0 + 2; x < x0 + 14; x++)
            for (int z = z0 + 2; z < z0 + 14; z++) {
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                if (y <= level.getMinBuildHeight() + 1) continue;
                p.set(x, y, z);
                if (!level.getBlockState(p).isAir() || !level.getBlockState(p.below()).is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND)) continue;
                if (r.nextDouble() >= chance || !nearChorus(level, p, q) || !io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(level.getSeed(), x, z)) continue;
                level.setBlock(p, litter, 2);
                placed++;
            }
        return placed > 0;
    }

    /** A chorus stem or flower within two blocks sideways at this height or one above. */
    private static boolean nearChorus(WorldGenLevel level, BlockPos at, BlockPos.MutableBlockPos q) {
        for (int dy = 0; dy <= 1; dy++)
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    BlockState s = level.getBlockState(q.setWithOffset(at, dx, dy, dz));
                    if (s.is(Blocks.CHORUS_PLANT) || s.is(Blocks.CHORUS_FLOWER) || s.is(io.github.rowena151.endoverhaul.registry.ModChorus.STABILISED_CHORUS_PLANT.get())
                            || s.is(io.github.rowena151.endoverhaul.registry.ModChorus.STABILISED_CHORUS_FLOWER.get())) return true;
                }
        return false;
    }
}
