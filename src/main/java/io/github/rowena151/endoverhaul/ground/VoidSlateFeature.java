package io.github.rowena151.endoverhaul.ground;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.worldgen.BigSpireDensity;
import io.github.rowena151.endoverhaul.worldgen.SpireShape;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Void Slate, the End's deepslate: every End Stone block with more than {@code ground.slateDepth} (give or take
 * {@code slateJitter}) blocks of rock over it, counted down from the last open air, becomes Void Slate. So island cores
 * and undersides are slate, while tops, cave floors and thin islands stay End Stone. The big spires keep their End
 * Stone (their rock is left alone). Runs last (top-layer step), after every feature that looks for End Stone.
 * Reads and writes only its own chunk, with the seed and the lattice's pure maths: thread safe.
 */
public class VoidSlateFeature extends Feature<NoneFeatureConfiguration> {
    public VoidSlateFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        if (!EndOverhaulConfig.voidSlate()) return false;
        WorldGenLevel level = ctx.level();
        BlockPos o = ctx.origin();
        int x0 = o.getX() & ~15, z0 = o.getZ() & ~15;
        ChunkAccess chunk = level.getChunk(x0 >> 4, z0 >> 4);
        long seed = level.getSeed();
        ClusterLattice lattice = EndOverhaulConfig.bigSpires() ? EndLattice.forSeed(seed) : null;
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState();
        int depth = EndOverhaulConfig.slateDepth(), jitter = EndOverhaulConfig.slateJitter(), min = level.getMinBuildHeight();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int placed = 0;
        for (int lx = 0; lx < 16; lx++)
            for (int lz = 0; lz < 16; lz++) {
                int x = x0 + lx, z = z0 + lz;
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
                if (top <= min + depth) continue;
                SpireShape spire = lattice == null ? null : BigSpireDensity.spireFor(lattice, x, z);
                int limit = GroundMath.slateDepth(seed, x, z, depth, jitter);
                int run = 0;
                for (int y = top; y >= min; y--) {
                    BlockState s = chunk.getBlockState(m.set(x, y, z));
                    if (s.isAir() || !s.getFluidState().isEmpty()) {
                        run = 0;
                        continue;
                    }
                    run++;
                    if (run <= limit || !s.is(Blocks.END_STONE)) continue;
                    // A ragged line, not a flat one: the first block past the limit is slate half the time.
                    if (run == limit + 1 && GroundMath.unit(seed, x, y, z) < 0.5) continue;
                    if (spire != null && spire.density(x, y, z) > 0) continue;
                    chunk.setBlockState(m, slate, false);
                    placed++;
                }
            }
        return placed > 0;
    }
}
