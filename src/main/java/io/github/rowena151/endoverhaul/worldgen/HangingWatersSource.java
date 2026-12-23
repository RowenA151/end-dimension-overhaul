package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.HangingWatersConfig;
import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.terrain.CellCache;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.terrain.HangingWaters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Aquifer;

/**
 * The world's {@link HangingWaters}: one per lattice, fed what they keep off (Tearspouts, Deep Breaches, the Bone Shoals,
 * the Inverted Shelf's hanging range), and the End's fluid picker that puts them in the world. Thread safe: concurrent caches, and each
 * worker thread keeps its own last few chunks of columns. Never touches a level.
 */
public final class HangingWatersSource {
    private HangingWatersSource() {}

    private record Entry(ClusterLattice lattice, HangingWaters waters) {}

    /** Forgets what is cached ({@link io.github.rowena151.endoverhaul.worldgen.WorldGenCaches}). */
    public static void clearCaches() {
        ALL.clear();
        last = null;
    }

    private static final ConcurrentHashMap<ClusterLattice, Entry> ALL = new ConcurrentHashMap<>();
    private static volatile Entry last;

    public static HangingWaters waters(ClusterLattice l) {
        Entry e = last;
        if (e != null && e.lattice == l) return e.waters;
        if (ALL.size() > 8) ALL.clear();
        e = ALL.computeIfAbsent(l, HangingWatersSource::make);
        last = e;
        return e.waters;
    }

    private static Entry make(ClusterLattice l) {
        CellCache<Boolean> shelf = new CellCache<>(1 << 16, (i, j) -> EndBiomes.invertedDepth(l, i * GRID, j * GRID) > 0);
        CellCache<Around> around = new CellCache<>(4096, (cx, cz) -> new Around(l, shelf, cx, cz));
        return new Entry(l, new HangingWaters(l.seed(), HangingWatersConfig.waters(), new HangingWaters.Probe() {
            @Override
            public double clear(int x, int z) {
                return around.get(x >> 4, z >> 4).clear(x, z);
            }

            @Override
            public boolean open(int x, int z) {
                DeepLayer.Column c = new DeepLayer.Column();
                DeepLayerDensity.layer(l).column(x, z, c);
                return c.n == 0 && c.stack == null;
            }
        }));
    }

    /** The Inverted Shelf is asked for on a grid this wide, blocks. */
    private static final int GRID = 8;

    /** What the waters keep off round one chunk: circles (spouts, breaches) and, at the chunk's own grid points, how far the Inverted Shelf is. Immutable once made. */
    private static final class Around {
        private static final int REACH = (int) HangingWaters.CLEAR;
        /** Grid steps looked for the shelf: as far as CLEAR and the step a sample may be off by. */
        private static final int STEPS = REACH / GRID + 1, SIDE = 3 + 2 * STEPS;
        private final List<double[]> circles = new ArrayList<>();
        private final double[] shelf = new double[9];
        /** A dragon's fall near enough to keep off, or null. */
        private final io.github.rowena151.endoverhaul.terrain.Dragonfall.Site fall;

        Around(ClusterLattice l, CellCache<Boolean> inverted, int cx, int cz) {
            int x0 = cx << 4, z0 = cz << 4;
            DeepLayer layer = DeepLayerDensity.layer(l);
            DeepLayer.Settings s = layer.settings();
            // a shoal's spout may stand anywhere in it: look as far as a shoal and its clearance reach
            for (int i = Math.floorDiv(x0 - s.cell() - REACH, s.cell()); i <= Math.floorDiv(x0 + 16 + s.cell() + REACH, s.cell()); i++)
                for (int j = Math.floorDiv(z0 - s.cell() - REACH, s.cell()); j <= Math.floorDiv(z0 + 16 + s.cell() + REACH, s.cell()); j++) {
                    DeepLayer.Slab sl = layer.slab(i, j);
                    if (sl != null && sl.hasSpout()) add(x0, z0, sl.sx() + 0.5, sl.sz() + 0.5, s.spoutRadius() + 2);
                }
            int g = s.greatCell();
            for (int i = Math.floorDiv(x0 - REACH - 8, g); i <= Math.floorDiv(x0 + 24 + REACH, g); i++)
                for (int j = Math.floorDiv(z0 - REACH - 8, g); j <= Math.floorDiv(z0 + 24 + REACH, g); j++) {
                    int[] p = layer.great(i, j);
                    if (p.length > 0) add(x0, z0, p[0] + 0.5, p[1] + 0.5, s.spoutRadius() + 3);
                }
            CaveSites sites = CaveBiomeDensity.sites(l);
            int k = CaveBiomeDensity.breachIndex(l);
            if (k >= 0) {
                CaveSites.Kind kind = sites.kinds().get(k);
                double keep = kind.reach() + 4;
                int c = kind.cell(), far = (int) keep + REACH + io.github.rowena151.endoverhaul.under.DrownedReliquary.reach();
                for (int i = Math.floorDiv(x0 - far, c); i <= Math.floorDiv(x0 + 16 + far, c); i++)
                    for (int j = Math.floorDiv(z0 - far, c); j <= Math.floorDiv(z0 + 16 + far, c); j++) {
                        CaveSites.Site site = sites.site(k, i, j);
                        if (site == null || site.kind().breach() == null) continue;
                        add(x0, z0, site.x() + 0.5, site.z() + 0.5, keep);
                        for (double[] q : io.github.rowena151.endoverhaul.under.DrownedReliquary.circles(site)) add(x0, z0, q[0], q[1], q[2]);
                    }
            }
            fall = DragonfallSource.at(l, x0 + 8, z0 + 8, REACH + 16);
            boolean[] in = new boolean[SIDE * SIDE];
            boolean any = false;
            for (int i = 0; i < in.length; i++) any |= in[i] = inverted.get(cx * 2 - STEPS + i % SIDE, cz * 2 - STEPS + i / SIDE);
            for (int i = 0; i < 9; i++) shelf[i] = any ? fromShelf(in, STEPS + i % 3, STEPS + i / 3) : HangingWaters.CLEAR + GRID;
        }

        private void add(int x0, int z0, double x, double z, double r) {
            double dx = Math.max(0, Math.max(x0 - x, x - x0 - 16)), dz = Math.max(0, Math.max(z0 - z, z - z0 - 16));
            if (dx * dx + dz * dz < (r + REACH) * (r + REACH)) circles.add(new double[] {x, z, r});
        }

        /** Blocks to the Inverted Shelf from grid point (gx, gz) of {@code in}, less one step (more than CLEAR: none near). */
        private static double fromShelf(boolean[] in, int gx, int gz) {
            double best = HangingWaters.CLEAR + GRID;
            for (int j = -STEPS; j <= STEPS; j++)
                for (int i = -STEPS; i <= STEPS; i++)
                    if (in[(gz + j) * SIDE + gx + i]) best = Math.min(best, Math.sqrt(i * i + j * j) * GRID - GRID);
            return best;
        }

        double clear(int x, int z) {
            double best = HangingWaters.CLEAR;
            for (int i = 0; i < circles.size(); i++) {
                double[] c = circles.get(i);
                best = Math.min(best, Math.hypot(x + 0.5 - c[0], z + 0.5 - c[1]) - c[2]);
            }
            if (fall != null) best = Math.min(best, fall.outside(x + 0.5, z + 0.5) - 1);
            double u = ((x & 15) + 0.5) / 8, v = ((z & 15) + 0.5) / 8;
            int i = u < 1 ? 0 : 1, j = v < 1 ? 0 : 1;
            u -= i;
            v -= j;
            int at = j * 3 + i;
            double s = (shelf[at] * (1 - u) + shelf[at + 1] * u) * (1 - v) + (shelf[at + 3] * (1 - u) + shelf[at + 4] * u) * v;
            return Math.min(best, s);
        }
    }

    private static final class ChunkCache {
        HangingWaters waters;
        int cx = Integer.MIN_VALUE, cz = Integer.MIN_VALUE;
        final boolean[] valid = new boolean[256];
        final HangingWaters.Column[] cols = new HangingWaters.Column[256];

        ChunkCache() {
            for (int i = 0; i < 256; i++) cols[i] = new HangingWaters.Column();
        }
    }

    /** Four chunks a thread, by the parity of their position: a chunk and the neighbours it looks into never push each other out. */
    private static final ThreadLocal<ChunkCache[]> CACHE = ThreadLocal.withInitial(() -> new ChunkCache[] {new ChunkCache(), new ChunkCache(), new ChunkCache(), new ChunkCache()});

    /** Column (x, z) of the waters. The object is this thread's own and reused: good until a column two or more chunks away is asked for. */
    public static HangingWaters.Column column(ClusterLattice l, int x, int z) {
        HangingWaters w = waters(l);
        int cx = x >> 4, cz = z >> 4;
        ChunkCache c = CACHE.get()[(cx & 1) << 1 | cz & 1];
        if (c.waters != w || c.cx != cx || c.cz != cz) {
            c.waters = w;
            c.cx = cx;
            c.cz = cz;
            Arrays.fill(c.valid, false);
        }
        int i = ((x & 15) << 4) | (z & 15);
        if (!c.valid[i]) {
            w.column(x, z, c.cols[i]);
            c.valid[i] = true;
        }
        return c.cols[i];
    }

    /** Whether column (x, z) has any of the waters in it. */
    public static boolean wet(ClusterLattice l, int x, int z) {
        return column(l, x, z).wet();
    }

    /** Whether water may stand or fall at (x, y, z). */
    public static boolean held(ClusterLattice l, int x, int y, int z) {
        HangingWaters w = waters(l);
        return w.settings().enabled() && y < w.ceiling() && y >= w.settings().seaLevel() && column(l, x, z).held(y);
    }

    /** Whether (x, y, z) lies in a standing body, reefs and all (no fall). */
    public static boolean body(ClusterLattice l, int x, int y, int z) {
        HangingWaters w = waters(l);
        return w.settings().enabled() && y < w.ceiling() && y >= w.settings().bottomMin() && column(l, x, z).body(y);
    }

    /** Whether (x, y, z) is a reef's rock. */
    public static boolean rock(ClusterLattice l, int x, int y, int z) {
        HangingWaters w = waters(l);
        if (!w.settings().enabled() || y >= w.ceiling() || y < w.settings().bottomMin()) return false;
        HangingWaters.Column c = column(l, x, z);
        return c.depth > 0 && w.rock(c, x, y, z);
    }

    /** Whether a reef's rock may lie anywhere from {@code y0} to {@code y1}. */
    static boolean reefsIn(ClusterLattice l, int y0, int y1) {
        HangingWaters w = waters(l);
        return w.settings().enabled() && y0 < w.ceiling() && y1 >= w.settings().bottomMin();
    }

    /** The End's fluid picker: the tear sea, and the Hanging Waters' standing bodies over it (their falls are set by the deep layer's feature). */
    public static Aquifer.FluidPicker picker(Aquifer.FluidStatus sea) {
        Aquifer.FluidStatus water = new Aquifer.FluidStatus(0, Blocks.WATER.defaultBlockState());
        return (x, y, z) -> {
            ClusterLattice l = EndLattice.activeOrNull();
            if (l == null || y < VoidTearsBlock.SEA_LEVEL || y >= HangingWaters.TOP_MAX) return sea;
            HangingWaters w = waters(l);
            return w.settings().enabled() && y < w.ceiling() && column(l, x, z).body(y) ? water : sea;
        };
    }

    /** Forgets every lattice (a new world's settings). */
    public static void clear() {
        last = null;
        ALL.clear();
    }
}
