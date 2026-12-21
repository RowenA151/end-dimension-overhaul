package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Dresses the deep layer, once per chunk (placed with no height and no biome filter): the Tearspout columns of the
 * chunk's spout slabs (from the sea up through the slab's hole to the spray crown) and its Great Spout (from the sea up
 * past a big island's rim to its top), Hoard Crystal veins exposed on slab rims, and now and then a one-block tear pool
 * on a slab top (a sealed slate floor: only wet). Spout centres stay 3 blocks inside their chunk, so every write is in
 * the chunk; reads round a Great Spout stay within the 3x3 window. Thread safe: works on the WorldGenLevel it is given.
 */
public class DeepLayerFeature extends Feature<NoneFeatureConfiguration> {
    public DeepLayerFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Spouts and Great Spouts placed so far (diagnostics for the smoke test; never read by world gen). */
    public static final java.util.concurrent.atomic.AtomicIntegerArray STATS = new java.util.concurrent.atomic.AtomicIntegerArray(2);
    public static final java.util.concurrent.ConcurrentLinkedDeque<BlockPos> SPOUTS = new java.util.concurrent.ConcurrentLinkedDeque<>();

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        DeepLayer.Settings s = UnderConfig.deepLayer();
        if (l == null || !s.enabled()) return false;
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        int chunkX = ctx.origin().getX() >> 4, chunkZ = ctx.origin().getZ() >> 4;
        DeepLayer layer = DeepLayerDensity.layer(l);
        boolean any = false;
        int sea = VoidTearsBlock.SEA_LEVEL;
        BlockState spout = ModUnder.TEARSPOUT.get().defaultBlockState();
        for (DeepLayer.Slab sl : layer.spoutsIn(chunkX, chunkZ))
            any |= column(level, sl.sx(), sl.sz(), sea, (int) Math.floor(sl.top()) + sl.crown(), s.spoutRadius(), spout);
        int[] g = layer.greatIn(chunkX, chunkZ);
        if (g.length > 0) {
            int top = sea, reach = UnderConfig.greatSpoutReach();
            for (int k = 0; k < 16; k++) {
                double a = k * Math.PI / 8;
                int x = g[0] + (int) Math.round(Math.cos(a) * reach), z = g[1] + (int) Math.round(Math.sin(a) * reach);
                if (level.hasChunk(x >> 4, z >> 4)) top = Math.max(top, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z));
            }
            if (top > sea + 8 && column(level, g[0], g[1], sea, Math.min(level.getMaxBuildHeight() - 2, top + 1), s.spoutRadius(), spout)) {
                any = true;
                STATS.incrementAndGet(1);
            }
        }
        int x0 = chunkX << 4, z0 = chunkZ << 4;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockState hoard = ModHoard.HOARD_CRYSTAL.get().defaultBlockState();
        for (int t = 0; t < UnderConfig.hoardVeinTries(); t++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
            boolean roll = r.nextDouble() < UnderConfig.hoardVeinChance();
            for (int y = (int) s.topMax() + 1; y >= s.bottomMin(); y--) {
                if (!slate(level.getBlockState(m.set(x, y, z)))) continue;
                Direction open = null;
                for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(m.set(x, y, z).move(d)).isAir()) open = d;
                if (open == null) continue;
                if (roll) {
                    int n = 1 + r.nextInt(3);
                    for (int k = 0; k < n; k++) {
                        m.set(x, y, z).move(open.getOpposite(), k);
                        if ((m.getX() >> 4) == chunkX && (m.getZ() >> 4) == chunkZ && slate(level.getBlockState(m))) level.setBlock(m, hoard, Block.UPDATE_CLIENTS);
                    }
                    any = true;
                }
                break;
            }
        }
        if (r.nextDouble() < UnderConfig.poolChance()) any |= pool(level, x0, z0, s, r);
        return any;
    }

    private static boolean slate(BlockState st) {
        return st.is(ModGround.VOID_SLATE.get()) || st.is(ModUnder.ABYSS_MOSS.get());
    }

    /** A spout column of radius {@code rad} at (cx, cz) from {@code y0} up to {@code y1}, into open air only. */
    private static boolean column(WorldGenLevel level, int cx, int cz, int y0, int y1, int rad, BlockState spout) {
        if (y1 <= y0) return false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int dx = -rad; dx <= rad; dx++)
            for (int dz = -rad; dz <= rad; dz++) {
                if (dx * dx + dz * dz > rad * rad + rad) continue;
                for (int y = y0; y <= y1; y++)
                    if (level.getBlockState(m.set(cx + dx, y, cz + dz)).isAir()) {
                        level.setBlock(m, spout, Block.UPDATE_CLIENTS);
                        any = true;
                    }
            }
        if (any) {
            STATS.incrementAndGet(0);
            SPOUTS.addFirst(new BlockPos(cx, y0, cz));
            while (SPOUTS.size() > 32) SPOUTS.pollLast();
        }
        return any;
    }

    /** A small one-deep tear pool sunk into a slab top, every cell with slate under it and slate (or moss) round it. */
    private static boolean pool(WorldGenLevel level, int x0, int z0, DeepLayer.Settings s, RandomSource r) {
        int w = UnderConfig.poolWidthMin() + r.nextInt(UnderConfig.poolWidthMax() - UnderConfig.poolWidthMin() + 1);
        int px = x0 + 1 + r.nextInt(Math.max(1, 14 - w)), pz = z0 + 1 + r.nextInt(Math.max(1, 14 - w));
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int top = Integer.MIN_VALUE;
        for (int y = (int) s.topMax() + 1; y >= s.bottomMin(); y--)
            if (slate(level.getBlockState(m.set(px + w / 2, y, pz + w / 2)))) {
                top = y;
                break;
            }
        if (top == Integer.MIN_VALUE) return false;
        for (int dx = -1; dx <= w; dx++)
            for (int dz = -1; dz <= w; dz++) {
                if (!slate(level.getBlockState(m.set(px + dx, top, pz + dz)))) return false;
                if (!level.getBlockState(m.set(px + dx, top + 1, pz + dz)).isAir()) return false;
                if (dx >= 0 && dx < w && dz >= 0 && dz < w && !slate(level.getBlockState(m.set(px + dx, top - 1, pz + dz)))) return false;
            }
        BlockState tears = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
        for (int dx = 0; dx < w; dx++)
            for (int dz = 0; dz < w; dz++) level.setBlock(m.set(px + dx, top, pz + dz), tears, Block.UPDATE_CLIENTS);
        return true;
    }
}
