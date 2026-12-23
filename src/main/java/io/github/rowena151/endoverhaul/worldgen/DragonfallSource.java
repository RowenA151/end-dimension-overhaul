package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.terrain.DragonBones;
import io.github.rowena151.endoverhaul.terrain.Dragonfall;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * The world's Bone Shoals: one {@link Dragonfall} for each lattice, the skeletons worked out so far, and the shattered ground as a step of
 * the End's terrain ({@code endoverhaul:dragonfall}). Thread safe: concurrent caches of immutable results, and each worker thread
 * keeps its own last chunk of columns. Never touches a level.
 */
public final class DragonfallSource implements DensityFunction.SimpleFunction, CellFold {
    public static final DragonfallSource INSTANCE = new DragonfallSource();
    public static final MapCodec<DragonfallSource> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<DragonfallSource> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private DragonfallSource() {}

    private record Entry(ClusterLattice lattice, Dragonfall falls, ConcurrentHashMap<Dragonfall.Site, DragonBones> bones) {}

    /** Forgets what is cached ({@link io.github.rowena151.endoverhaul.worldgen.WorldGenCaches}). */
    public static void clearCaches() {
        ALL.clear();
        last = null;
    }

    private static final ConcurrentHashMap<ClusterLattice, Entry> ALL = new ConcurrentHashMap<>();
    private static volatile Entry last;
    /** Skeletons kept at a time (about a megabyte each). */
    private static final int BONES = 12;
    /** Blocks an island's rim, a Great Spout or a Deep Breach stay away from a fall. */
    private static final int CLEAR = 8;

    private static Entry entry(ClusterLattice l) {
        Entry e = last;
        if (e != null && e.lattice == l) return e;
        if (ALL.size() > 8) ALL.clear();
        e = ALL.computeIfAbsent(l, k -> new Entry(k, new Dragonfall(k.seed(), BoneShoalsConfig.fall(), (x, z) -> open(k, x, z)), new ConcurrentHashMap<>()));
        last = e;
        return e;
    }

    public static Dragonfall falls(ClusterLattice l) {
        return entry(l).falls;
    }

    /** Whether nothing else stands or hangs at (x, z): no island over it, no breach, no Great Spout, no Inverted Shelf. Never asks for a shoal (they ask this). */
    private static boolean open(ClusterLattice l, int x, int z) {
        if (ClusterIslandsDensity.height(l, x, z) > 0) return false;
        if (EndBiomes.invertedDepth(l, x, z) > 0 || DeepLayerDensity.breachNear(l, x, z, CLEAR)) return false;
        DeepLayer layer = DeepLayerDensity.layer(l);
        int g = layer.settings().greatCell(), far = CLEAR + 8;
        for (int i = Math.floorDiv(x - far, g); i <= Math.floorDiv(x + far, g); i++)
            for (int j = Math.floorDiv(z - far, g); j <= Math.floorDiv(z + far, g); j++) {
                int[] p = layer.great(i, j);
                if (p.length > 0 && Math.abs(p[0] - x) <= far && Math.abs(p[1] - z) <= far) return false;
            }
        return true;
    }

    /** The fall whose reach, grown by {@code grow} blocks, holds column (x, z), or null. */
    @Nullable
    public static Dragonfall.Site at(ClusterLattice l, int x, int z, double grow) {
        return UnderConfig.deepLayer().enabled() ? falls(l).at(x, z, grow) : null;
    }

    /** Whether column (x, z) lies in the Bone Shoals. */
    public static boolean in(ClusterLattice l, int x, int z) {
        return at(l, x, z, 16) != null;
    }

    /** The skeleton of {@code site}. */
    public static DragonBones bones(ClusterLattice l, Dragonfall.Site site) {
        Entry e = entry(l);
        DragonBones b = e.bones.get(site);
        if (b != null) return b;
        if (e.bones.size() >= BONES) e.bones.clear();
        return e.bones.computeIfAbsent(site, k -> DragonBones.of(k, e.falls.settings(), BoneShoalsConfig.marrowShare()));
    }

    /** Whether ground or bone of a fall stands at (x, y, z). */
    public static boolean filled(ClusterLattice l, int x, int y, int z) {
        if (y > DragonBones.TOP || y < DragonBones.BOTTOM) return false;
        Dragonfall.Site site = at(l, x, z, DragonBones.OVERHANG);
        if (site == null) return false;
        return Dragonfall.density(column(falls(l), site, x, z), y) > 0 || bones(l, site).at(x, y, z) != DragonBones.NONE;
    }

    static void clear() {
        last = null;
        ALL.clear();
    }

    // ---- the ground, as density ----

    private static final class ChunkCache {
        Dragonfall falls;
        int cx = Integer.MIN_VALUE, cz = Integer.MIN_VALUE;
        final boolean[] valid = new boolean[256];
        final Dragonfall.Column[] cols = new Dragonfall.Column[256];

        ChunkCache() {
            for (int i = 0; i < 256; i++) cols[i] = new Dragonfall.Column();
        }
    }

    private static final ThreadLocal<ChunkCache> CACHE = ThreadLocal.withInitial(ChunkCache::new);

    /** The ground of {@code site} at column (x, z): this thread's own object, good until a column of another chunk is asked for. */
    public static Dragonfall.Column column(Dragonfall falls, Dragonfall.Site site, int x, int z) {
        ChunkCache c = CACHE.get();
        if (c.falls != falls || c.cx != x >> 4 || c.cz != z >> 4) {
            c.falls = falls;
            c.cx = x >> 4;
            c.cz = z >> 4;
            Arrays.fill(c.valid, false);
        }
        int i = (x & 15) << 4 | z & 15;
        if (!c.valid[i]) {
            falls.column(site, x, z, c.cols[i]);
            c.valid[i] = true;
        }
        return c.cols[i];
    }

    @Override
    public double compute(FunctionContext ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return -1;
        Dragonfall falls = falls(l);
        int y = ctx.blockY();
        if (y > falls.ceiling() || y < falls.settings().bottomMin() - 1) return -1;
        Dragonfall.Site site = at(l, ctx.blockX(), ctx.blockZ(), 0);
        return site == null ? -1 : Dragonfall.density(column(falls, site, ctx.blockX(), ctx.blockZ()), y);
    }

    @Override
    public boolean foldsMax() {
        return true;
    }

    @Override
    public void fold(double[] a, Cell cell) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return;
        Dragonfall falls = falls(l);
        if (cell.y0 > falls.ceiling() || cell.yTop() < falls.settings().bottomMin() - 1) return;
        // the cell's corners decide which fall it can touch: none reaches half as far as a cell is wide without one of them near
        Dragonfall.Site site = at(l, cell.x0 + cell.w / 2, cell.z0 + cell.w / 2, cell.w);
        if (site == null) return;
        for (int dx = 0; dx < cell.w; dx++)
            for (int dz = 0; dz < cell.w; dz++) {
                int x = cell.x0 + dx, z = cell.z0 + dz;
                if (site.outside(x + 0.5, z + 0.5) > 0) continue;
                Dragonfall.Column c = column(falls, site, x, z);
                if (!c.rock()) continue;
                for (int dy = 0; dy < cell.h; dy++) {
                    int k = cell.index(dx, dy, dz);
                    a[k] = Math.max(a[k], Dragonfall.density(c, cell.y0 + dy));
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
