package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.terrain.DragonBones;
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
public final class DeepLayerDensity implements DensityFunction.SimpleFunction, CellFold {
    public static final DeepLayerDensity INSTANCE = new DeepLayerDensity();
    public static final MapCodec<DeepLayerDensity> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<DeepLayerDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private DeepLayerDensity() {}

    private static final ConcurrentHashMap<ClusterLattice, DeepLayer> LAYERS = new ConcurrentHashMap<>();

    /** The deep layer of a lattice (the active world's, as world gen sees it). */
    public static DeepLayer layer(ClusterLattice l) {
        Last c = last;
        if (c != null && c.lattice == l) return c.layer;
        if (LAYERS.size() > 8) LAYERS.clear();
        DeepLayer d = LAYERS.computeIfAbsent(l, DeepLayerDensity::make);
        last = new Last(l, d);
        return d;
    }

    /** The last lattice asked for and its layer (perf pass: one volatile read per block instead of a map look-up). */
    private record Last(ClusterLattice lattice, DeepLayer layer) {}

    private static volatile Last last;

    private static DeepLayer make(ClusterLattice l) {
        return new DeepLayer(l.seed(), UnderConfig.deepLayer(), UnderConfig.deepForms(), new DeepLayer.Probe() {
            @Override
            public double islandHeight(int x, int z) {
                return ClusterIslandsDensity.height(l, x, z);
            }

            @Override
            public double cover(int x, int z) {
                EndZones.Zone zone = EndBiomes.zone(l, x, z);
                if (zone == EndZones.Zone.DEEP || EndBiomes.invertedDepth(l, x, z) > 0) return UnderConfig.slabCoverDense();
                int e = l.settings().endScale();
                Cluster c = EndZones.domainCluster(l, x / (double) e, z / (double) e);
                if (c != null && c.domainRadius() > 0 && c.distance(x / (double) e, z / (double) e) < c.domainRadius() * 0.5) return UnderConfig.slabCoverInner();
                return UnderConfig.slabCover();
            }

            @Override
            public boolean keepOut(int x, int z, double r) {
                return breachNear(l, x, z, r) || DragonfallSource.at(l, x, z, r + DragonBones.OVERHANG) != null;
            }

            @Override
            public boolean breach(int x, int z, double r) {
                return breachNear(l, x, z, r);
            }

            @Override
            public double underTop(int x, int z, double r, double fallback) {
                // only the Inverted Shelf's hanging range reaches below the ordinary keels: look across the whole shoal for it
                if (inverted(x, z)) return fallback;
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4;
                    if (inverted((int) Math.floor(x + Math.cos(a) * r), (int) Math.floor(z + Math.sin(a) * r))) return fallback;
                }
                return UnderConfig.underTopPlain();
            }

            private boolean inverted(int x, int z) {
                return EndBiomes.invertedDepth(l, x, z) > 0;
            }
        });
    }

    /** Whether rock within {@code r} of (x, z) would crowd a Deep Breach. */
    static boolean breachNear(ClusterLattice l, int x, int z, double r) {
        // a Deep Breach's Throat and landing slab (and what stands on it) keep the deep layer's rock away
        io.github.rowena151.endoverhaul.terrain.CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.breachIndex(l);
        if (k < 0) return false;
        int cell = sites.kinds().get(k).cell();
        int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                io.github.rowena151.endoverhaul.terrain.CaveSites.Site s = sites.site(k, cx + i, cz + j);
                if (s == null || s.kind().breach() == null) continue;
                double keep = r + s.kind().reach() + 4;
                if ((double) (s.x() - x) * (s.x() - x) + (double) (s.z() - z) * (s.z() - z) < keep * keep) return true;
                if (io.github.rowena151.endoverhaul.under.DrownedReliquary.outside(s, x, z) < r + 4) return true;
            }
        return false;
    }

    /** Clears the per-lattice layers (a new world's settings). */
    public static void clear() {
        last = null;
        LAYERS.clear();
        HangingWatersSource.clear();
        DragonfallSource.clear();
    }

    private static final class ChunkCache {
        DeepLayer layer;
        int cx = Integer.MIN_VALUE, cz = Integer.MIN_VALUE;
        final boolean[] valid = new boolean[256];
        final DeepLayer.Column[] cols = new DeepLayer.Column[256];

        ChunkCache() {
            for (int i = 0; i < 256; i++) cols[i] = new DeepLayer.Column();
        }
    }

    private static final ThreadLocal<ChunkCache> CACHE = ThreadLocal.withInitial(ChunkCache::new);

    @Override
    public double compute(FunctionContext ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return -1;
        DeepLayer.Settings s = UnderConfig.deepLayer();
        if (!s.enabled()) return -1;
        DeepLayer layer = layer(l);
        int y = ctx.blockY();
        int x = ctx.blockX(), z = ctx.blockZ();
        if (HangingWatersSource.rock(l, x, y, z)) return 1; // a reef hung in the Hanging Waters
        if (y > layer.ceiling()) return -1;
        DeepLayer.Column col = column(chunk(layer, x >> 4, z >> 4), layer, x, z);
        if (col.n == 0 && col.stack == null) return -1;
        return layer.density(col, y);
    }

    /** This thread's columns of chunk (cx, cz). */
    private static ChunkCache chunk(DeepLayer layer, int cx, int cz) {
        ChunkCache c = CACHE.get();
        if (c.layer != layer || c.cx != cx || c.cz != cz) {
            c.layer = layer;
            c.cx = cx;
            c.cz = cz;
            java.util.Arrays.fill(c.valid, false);
        }
        return c;
    }

    private static DeepLayer.Column column(ChunkCache c, DeepLayer layer, int x, int z) {
        int i = ((x & 15) << 4) | (z & 15);
        DeepLayer.Column col = c.cols[i];
        if (!c.valid[i]) {
            layer.column(x, z, col);
            c.valid[i] = true;
        }
        return col;
    }

    @Override
    public boolean foldsMax() {
        return true;
    }

    @Override
    public void fold(double[] a, Cell cell) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null || !UnderConfig.deepLayer().enabled()) return;
        DeepLayer layer = layer(l);
        boolean reefs = HangingWatersSource.reefsIn(l, cell.y0, cell.yTop()), rock = cell.y0 <= layer.ceiling();
        if (!reefs && !rock) return;
        ChunkCache c = rock ? chunk(layer, cell.x0 >> 4, cell.z0 >> 4) : null;
        for (int dx = 0; dx < cell.w; dx++)
            for (int dz = 0; dz < cell.w; dz++) {
                int x = cell.x0 + dx, z = cell.z0 + dz;
                boolean reef = reefs && HangingWatersSource.column(l, x, z).depth > 0;
                DeepLayer.Column col = rock ? column(c, layer, x, z) : null;
                if (col != null && col.n == 0 && col.stack == null) col = null;
                if (!reef && col == null) continue;
                for (int dy = 0; dy < cell.h; dy++) {
                    int y = cell.y0 + dy, k = cell.index(dx, dy, dz);
                    if (reef && HangingWatersSource.rock(l, x, y, z)) a[k] = Math.max(a[k], 1);
                    else if (col != null && y <= layer.ceiling()) a[k] = Math.max(a[k], layer.density(col, y));
                }
            }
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
