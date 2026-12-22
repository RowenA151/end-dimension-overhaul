package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.block.VoidTendrilBlock;
import io.github.rowena151.endoverhaul.config.KelpBellConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Void Kelp Forest's Bell (Dec 21, {@link KelpBells}): under the square's biggest island a ring of 22-30 block
 * tendrils hangs between 0.72 and 0.97 of its radius, and only a few short ones inside, so the bell reads hollow. Every
 * ring tendril is a ladder to the top. Each column of this chunk is hung from a hash of its own (never the feature's
 * random), and only this chunk's columns are written, so chunks agree in any order (C2ME safe).
 */
public class KelpBellFeature extends Feature<NoneFeatureConfiguration> {
    public KelpBellFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        long seed = level.getSeed();
        ClusterLattice l = EndLattice.forSeed(seed);
        int x0 = ctx.origin().getX() >> 4 << 4, z0 = ctx.origin().getZ() >> 4 << 4;
        var bells = KelpBells.near(l, x0 + 8, z0 + 8);
        if (bells.isEmpty()) return false;
        boolean any = false;
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4);
            for (KelpBells.Bell b : bells) {
                int len = KelpBells.length(seed, b, x, z);
                if (len < 0) continue;
                if (len > 0) any |= hang(level, seed, x, z, len, KelpBellConfig.podChance()) > 0;
                break;
            }
        }
        return any;
    }

    /**
     * Hangs a tendril {@code len} long from the first island underside in column (x, z), top down; pods drawn from a
     * hash of each block. Returns the blocks placed.
     */
    public static int hang(WorldGenLevel level, long seed, int x, int z, int len, double pods) {
        return hang(level, seed, x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), z, len, pods);
    }

    /** As above, scanning down from {@code top} (for tests: a built level keeps no world-gen heightmap). */
    public static int hang(WorldGenLevel level, long seed, int x, int top, int z, int len, double pods) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, top, z);
        int floor = level.getMinBuildHeight() + 1;
        boolean solid = false;
        var tendril = ModWorldgen.VOID_TENDRIL.get().defaultBlockState();
        for (int y = top; y > floor; y--) {
            p.setY(y);
            boolean s = level.getBlockState(p).isSolid();
            if (solid && level.getBlockState(p).isAir() && (VoidTendrilFeature.inHalls(level, p, KelpBells.unit(seed, x, z, 0x3D1L))
                    || VoidTendrilFeature.inCave(EndLattice.forSeed(seed), p, KelpBells.unit(seed, x, z, 0x7A3L)))) {
                solid = false; // on down, to the island's own underside
                continue;
            }
            if (solid && level.getBlockState(p).isAir()) {
                if (!tendril.canSurvive(level, p)) return 0;
                int placed = 0;
                for (int i = 0; i < len && y - i > floor; i++) {
                    p.setY(y - i);
                    if (!level.getBlockState(p).isAir()) break;
                    level.setBlock(p, tendril.setValue(VoidTendrilBlock.PODS, KelpBells.unit(seed, x * 31 + (y - i), z, 0x51ED27L) < pods), 2);
                    placed++;
                }
                return placed;
            }
            solid = s;
        }
        return 0;
    }
}
