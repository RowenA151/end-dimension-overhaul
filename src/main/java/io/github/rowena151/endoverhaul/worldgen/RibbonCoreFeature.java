package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.TerrainShapeConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.terrain.Ribbons;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Fragment cores in the Ribbons' big loose lumps (Dec 21): a seeded {@code ribbons.fragmentCoreShare} of the lumps whose
 * rock reaches at least {@code fragmentCoreMinExtent} from their middle hold a few Fragment Rubble blocks round that
 * middle, the reason to hop or bridge out to them. Each lump is decided from the seed at its middle column (pure
 * {@link Ribbons} maths), by the chunk holding that column, and only swaps the lump's own End Stone, so it is C2ME-safe
 * and writes at most a block past the chunk.
 */
public class RibbonCoreFeature extends Feature<NoneFeatureConfiguration> {
    private static final long SALT = 0x2545F4914F6CDD1DL ^ 0x1F83D9ABFB41BD6BL;

    public RibbonCoreFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Whether the lump whose middle is End column (x, z) holds a core: seeded, and only for a big lump. */
    public static boolean core(long seed, int x, int z, double extent, double minExtent, double share) {
        return extent >= minExtent && GroundMath.unit(seed ^ SALT, x, 0, z) < share;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        double share = TerrainShapeConfig.ribbonCoreShare();
        if (share <= 0) return false;
        long seed = level.getSeed();
        ClusterLattice l = EndLattice.forSeed(seed);
        Ribbons ribbons = EndBiomes.ribbons(l);
        if (ribbons == null) return false;
        int x0 = ctx.origin().getX() >> 4 << 4, z0 = ctx.origin().getZ() >> 4 << 4;
        double e = l.settings().endScale(), min = TerrainShapeConfig.ribbonCoreMinExtent();
        Ribbons.Column c = new Ribbons.Column();
        boolean placed = false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4);
            if (!ribbons.mayHold(x, z)) continue;
            ribbons.column(x, z, EndZones.pastAnyEdge(l, x / e, z / e), c);
            for (int k = 0; k < c.layers; k++) {
                if (!c.loose[k] || c.lumpX[k] != x || c.lumpZ[k] != z || !core(seed, x, z, c.lumpExtent[k], min, share)) continue;
                int want = TerrainShapeConfig.ribbonCoreMin() + (int) (GroundMath.unit(seed ^ SALT, x, 1, z)
                        * (TerrainShapeConfig.ribbonCoreMax() - TerrainShapeConfig.ribbonCoreMin() + 1));
                int y = (int) Math.floor(c.lumpY[k]), n = 0;
                // the middle first, then out through the lump's own rock (never its surface: a core is found by digging)
                for (int r = 0; r <= 1 && n < want; r++)
                    for (int dy = -r; dy <= r && n < want; dy++)
                        for (int dx = -r; dx <= r && n < want; dx++)
                            for (int dz = -r; dz <= r && n < want; dz++) {
                                if (Math.max(Math.abs(dy), Math.max(Math.abs(dx), Math.abs(dz))) != r) continue;
                                m.set(x + dx, y + dy, z + dz);
                                if (!level.getBlockState(m).is(Blocks.END_STONE) || level.getBlockState(m.above()).isAir() && r > 0) continue;
                                level.setBlock(m, ModCities.FRAGMENT_RUBBLE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                                n++;
                                placed = true;
                            }
                break; // one lump per middle column
            }
        }
        return placed;
    }
}
