package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * The deep layer's slabs as part of the End's noise ({@code endoverhaul:deep_layer}; the router takes the max of it and
 * the rest): {@link DeepLayer}'s pure shapes, fed the lattice's island height and the cover share for a spot (denser
 * under the Void Kelp Forest and the Inverted Shelf, sparser under a domain's inner half).
 *
 * <p>Thread safe: one {@link DeepLayer} per lattice (its caches are concurrent); each worker thread keeps its own last
 * chunk of columns. Never touches a level.
 */
public final class DeepLayerDensity implements DensityFunction.SimpleFunction {
    public static final DeepLayerDensity INSTANCE = new DeepLayerDensity();
    public static final MapCodec<DeepLayerDensity> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<DeepLayerDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private DeepLayerDensity() {}

    private static final ConcurrentHashMap<ClusterLattice, DeepLayer> LAYERS = new ConcurrentHashMap<>();

    /** The deep layer of a lattice (the active world's, as world gen sees it). */
    public static DeepLayer layer(ClusterLattice l) {
        if (LAYERS.size() > 8) LAYERS.clear();
        return LAYERS.computeIfAbsent(l, DeepLayerDensity::make);
    }

    private static DeepLayer make(ClusterLattice l) {
        return new DeepLayer(l.seed(), UnderConfig.deepLayer(), new DeepLayer.Probe() {
            @Override
            public double islandHeight(int x, int z) {
                return ClusterIslandsDensity.height(l, x, z);
            }

            @Override
            public double cover(int x, int z) {
                EndZones.Zone zone = EndBiomes.zone(l, x, z);
                // The Shelf is read from its hanging-range placement, not the zone: since E2 (#360) it is a vertical
                // biome and the 2D zone is never INVERTED.
                if (zone == EndZones.Zone.DEEP || zone == EndZones.Zone.INVERTED || EndBiomes.invertedDepth(l, x, z) > 0) return UnderConfig.slabCoverDense();
                int e = l.settings().endScale();
                Cluster c = EndZones.domainCluster(l, x / (double) e, z / (double) e);
                if (c != null && c.domainRadius() > 0 && c.distance(x / (double) e, z / (double) e) < c.domainRadius() * 0.5) return UnderConfig.slabCoverInner();
                return UnderConfig.slabCover();
            }
        });
    }

    /** Clears the per-lattice layers (a new world's settings). */
    public static void clear() {
        LAYERS.clear();
    }

    private static final class ChunkCache {
        DeepLayer layer;
        int cx = Integer.MIN_VALUE, cz = Integer.MIN_VALUE;
        final boolean[] valid = new boolean[256];
        final double[] lo = new double[256], hi = new double[256];
        final double[] tmp = new double[2];
    }

    private static final ThreadLocal<ChunkCache> CACHE = ThreadLocal.withInitial(ChunkCache::new);

    @Override
    public double compute(FunctionContext ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return -1;
        int y = ctx.blockY();
        DeepLayer.Settings s = UnderConfig.deepLayer();
        if (!s.enabled() || y > s.topMax() + 1 || y < s.bottomMin() - 1) return -1;
        int x = ctx.blockX(), z = ctx.blockZ();
        DeepLayer layer = layer(l);
        ChunkCache c = CACHE.get();
        int cx = x >> 4, cz = z >> 4;
        if (c.layer != layer || c.cx != cx || c.cz != cz) {
            c.layer = layer;
            c.cx = cx;
            c.cz = cz;
            java.util.Arrays.fill(c.valid, false);
        }
        int i = ((x & 15) << 4) | (z & 15);
        if (!c.valid[i]) {
            layer.column(x, z, c.tmp);
            c.lo[i] = c.tmp[0];
            c.hi[i] = c.tmp[1];
            c.valid[i] = true;
        }
        c.tmp[0] = c.lo[i];
        c.tmp[1] = c.hi[i];
        return DeepLayer.density(c.tmp, y);
    }

    @Override
    public double minValue() {
        return -1;
    }

    @Override
    public double maxValue() {
        return 1;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
