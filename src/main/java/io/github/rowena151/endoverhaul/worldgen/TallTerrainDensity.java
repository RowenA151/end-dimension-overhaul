package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.TerrainShapeConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import io.github.rowena151.endoverhaul.config.InvertedShelfConfig;
import io.github.rowena151.endoverhaul.terrain.InvertedShelf;
import io.github.rowena151.endoverhaul.terrain.Ribbons;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

/**
 * The End's vertical terrain and Ribbons as part of its noise (V1-J): the noise router takes the max of the islands
 * and this, so a lifted cliff, a deep keel, a stacked island, an arch or a ribbon is one piece of rock with the rest
 * (and the height structures and features read already includes it). The shapes are {@link TallTerrain} and
 * {@link Ribbons}; this class feeds them the island height ({@link ClusterIslandsDensity#height}, sampled on the
 * quart grid and blended), the clearance mask and the cells' stacked islands and arches.
 *
 * <p>Thread safe: the lattice is immutable, the settings are STARTUP config, the per-cell and per-corner caches are
 * concurrent and each worker thread keeps its own last chunk of columns (noise fills a chunk cell by cell, so nearly
 * every lookup hits it). Never touches a level.
 */
public final class TallTerrainDensity implements DensityFunction.SimpleFunction, CellFold {
    public static final TallTerrainDensity INSTANCE = new TallTerrainDensity();
    public static final MapCodec<TallTerrainDensity> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<TallTerrainDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private TallTerrainDensity() {}

    /** A worker thread's last chunk of columns. */
    private static final class ChunkCache {
        ClusterLattice lattice;
        int generation;
        int cx = Integer.MIN_VALUE, cz = Integer.MIN_VALUE;
        final float[] f = new float[25], radius = new float[25];
        final boolean[] fValid = new boolean[25];
        final double[] mask = new double[4], clear = new double[4];
        boolean maskValid;
        final boolean[] valid = new boolean[256];
        final TallTerrain.Column[] tall = new TallTerrain.Column[256];
        final Ribbons.Column[] ribbon = new Ribbons.Column[256];
        final InvertedShelf.Column[] hang = new InvertedShelf.Column[256];
        final double[] inverted = new double[4];
        final double[] lo = new double[256], hi = new double[256];
        List<Object> features;
        double featLo, featHi;
        TallTerrain tt;
        Ribbons rb;
        final RibbonField field = new RibbonField();
        InvertedShelf iv;

        ChunkCache() {
            for (int i = 0; i < 256; i++) {
                tall[i] = new TallTerrain.Column();
                ribbon[i] = new Ribbons.Column();
                hang[i] = new InvertedShelf.Column();
            }
        }

        void reset(ClusterLattice l, int cx, int cz, TallTerrain.Settings ts, Ribbons.Settings rs) {
            if (lattice != l || tt == null || tt.settings() != ts) tt = TallTerrain.of(l.seed(), ts);
            if (lattice != l || rb == null || rb.settings() != rs) rb = Ribbons.of(l.seed(), rs);
            InvertedShelf.Settings is = InvertedShelfConfig.shape();
            if (lattice != l || iv == null || iv.settings() != is) iv = InvertedShelf.of(l.seed(), is);
            lattice = l;
            field.set(l, ts);
            generation = TallTerrainDensity.generation;
            this.cx = cx;
            this.cz = cz;
            java.util.Arrays.fill(fValid, false);
            java.util.Arrays.fill(valid, false);
            maskValid = false;
            features = null;
        }
    }

    private static final ThreadLocal<ChunkCache> CACHE = ThreadLocal.withInitial(ChunkCache::new);
    /**
     * Bumped by {@link #clearCaches}: worker threads outlive a world, and the lattice is shared by seed, so the next
     * world with the same seed (but perhaps no Inverted Shelf in its biome source) must not reuse a thread's last chunk.
     */
    private static volatile int generation;

    /** This thread's columns of chunk (cx, cz), its stacked islands and arches worked out; null when the vertical terrain is all switched off. */
    private static ChunkCache chunk(ClusterLattice l, int cx, int cz) {
        TallTerrain.Settings ts = TerrainShapeConfig.tallTerrain();
        Ribbons.Settings rs = TerrainShapeConfig.ribbons();
        if (!ts.enabled() && !rs.enabled() && !InvertedShelfConfig.shape().enabled()) return null;
        ChunkCache c = CACHE.get();
        if (c.lattice != l || c.generation != generation || c.cx != cx || c.cz != cz) c.reset(l, cx, cz, ts, rs);
        if (c.features == null) features(c, l, ts);
        return c;
    }

    /** The place of column (x, z) in {@code c}, worked out if it wasn't yet. */
    private static int column(ChunkCache c, ClusterLattice l, int x, int z) {
        int i = ((x & 15) << 4) | (z & 15);
        if (!c.valid[i]) fill(c, l, TerrainShapeConfig.tallTerrain(), TerrainShapeConfig.ribbons(), x, z, i);
        return i;
    }

    @Override
    public double compute(FunctionContext ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return -1;
        int x = ctx.blockX(), z = ctx.blockZ();
        ChunkCache c = chunk(l, x >> 4, z >> 4);
        return c == null ? -1 : at(c, column(c, l, x, z), x, ctx.blockY(), z);
    }

    @Override
    public boolean foldsMax() {
        return true;
    }

    @Override
    public void fold(double[] a, Cell cell) {
        ClusterLattice l = EndLattice.activeOrNull();
        ChunkCache c = l == null ? null : chunk(l, cell.x0 >> 4, cell.z0 >> 4);
        if (c == null) return;
        boolean feat = !c.features.isEmpty() && cell.yTop() >= c.featLo && cell.y0 <= c.featHi;
        for (int dx = 0; dx < cell.w; dx++)
            for (int dz = 0; dz < cell.w; dz++) {
                int x = cell.x0 + dx, z = cell.z0 + dz, i = column(c, l, x, z);
                if (!feat && (cell.yTop() < c.lo[i] - 1 || cell.y0 > c.hi[i] + 1)) continue;
                for (int dy = 0; dy < cell.h; dy++) {
                    int k = cell.index(dx, dy, dz);
                    a[k] = Math.max(a[k], at(c, i, x, cell.y0 + dy, z));
                }
            }
    }

    /** The density at (x, y, z), a block of column {@code i} of {@code c}. */
    private static double at(ChunkCache c, int i, int x, int y, int z) {
        boolean inCol = y >= c.lo[i] - 1 && y <= c.hi[i] + 1;
        boolean inFeat = !c.features.isEmpty() && y >= c.featLo && y <= c.featHi;
        if (!inCol && !inFeat) return -1;
        double v = -1;
        TallTerrain tt = c.tt;
        if (inCol) {
            v = Math.max(v, tt.density(c.tall[i], y));
            if (c.ribbon[i].layers > 0) v = Math.max(v, c.ribbon[i].density(y));
            if (c.hang[i].any() || c.hang[i].shelves > 0) v = Math.max(v, InvertedShelf.density(c.hang[i], y));
        }
        if (inFeat) {
            for (Object o : c.features) {
                if (v >= 1) break;
                if (o instanceof TallTerrain.Floater fl) {
                    if (y < fl.minY() || y > fl.maxY() || Math.abs(x - fl.x()) > fl.reach() || Math.abs(z - fl.z()) > fl.reach()) continue;
                    v = Math.max(v, tt.density(fl, x, y, z));
                } else if (o instanceof TallTerrain.Arch a) {
                    if (y < a.minY() || y > a.maxY() || Math.abs(x - a.x()) > a.reach() || Math.abs(z - a.z()) > a.reach()) continue;
                    v = Math.max(v, tt.density(a, x, y, z));
                }
            }
        }
        return v;
    }

    private static void fill(ChunkCache c, ClusterLattice l, TallTerrain.Settings ts, Ribbons.Settings rs, int x, int z, int i) {
        TallTerrain.Column tc = c.tall[i];
        Ribbons.Column rc = c.ribbon[i];
        double lo = Double.POSITIVE_INFINITY, hi = Double.NEGATIVE_INFINITY;
        double f = Double.NaN;
        if (ts.enabled()) {
            f = islandHeight(c, l, x, z);
            double m = f > ts.keelF() - 8 ? mask(c, l, ts, x, z) : 0;
            c.tt.column(x, z, f, islandRadius(c, l, x, z), m, tc);
            lo = tc.minY();
            hi = tc.maxY();
        } else tc.rise = 0;
        rc.clear();
        if (rs.enabled() && c.rb.mayHold(x, z)) {
            double e = l.settings().endScale();
            double past = l.pastAnyEdge(x / e, z / e);
            if (c.rb.region(x, z, past) > 0) {
                c.rb.column(x, z, past, clear(c, l, ts, x, z), c.field, rc);
                if (rc.layers > 0) {
                    if (Double.isNaN(f)) f = islandHeight(c, l, x, z);
                    mergeIntoIsland(rc, ts, tc, f, rs.islandMerge());
                    lo = Math.min(lo, rc.minY());
                    hi = Math.max(hi, rc.maxY());
                }
            }
        }
        // the Inverted Shelf's hanging range (1.0.0): under big islands in its patches, faded in from a patch's edge
        InvertedShelf.Column ic = c.hang[i];
        ic.clear();
        if (c.iv.settings().enabled()) {
            double st = invertedStrength(c, l, ts, x, z);
            if (st > 0) {
                if (Double.isNaN(f)) f = islandHeight(c, l, x, z);
                if (hang(c.iv, x, z, f, f > c.iv.settings().rimF() ? islandRadius(c, l, x, z) : 0, st, mask(c, l, ts, x, z), ic)) {
                    fadeKeel(tc, ic.strength);
                    lo = Math.min(Double.isFinite(tc.minY()) ? tc.minY() : Double.POSITIVE_INFINITY, ic.minY());
                    hi = Math.max(Double.isFinite(tc.maxY()) ? tc.maxY() : Double.NEGATIVE_INFINITY, ic.maxY());
                    if (rc.layers > 0) {
                        lo = Math.min(lo, rc.minY());
                        hi = Math.max(hi, rc.maxY());
                    }
                }
            }
        }
        c.lo[i] = lo;
        c.hi[i] = hi;
        c.valid[i] = true;
    }

    /**
     * The range replaces the V1-J keel's jags where it hangs fully, so its terraces read flat; toward a patch's edge,
     * where the range fades, the keel comes back in step (its depth times {@code 1 - strength}), so no cliff stands where
     * the range ends. The keel's top (inside the island) stays.
     */
    static void fadeKeel(TallTerrain.Column tc, double strength) {
        if (!(tc.keelTop > tc.keelBottom)) return;
        double keep = 1 - Math.max(0, Math.min(1, strength));
        if (keep <= 1e-3) {
            tc.keelTop = -1e9;
            tc.keelBottom = 1e9;
            return;
        }
        double vb = tc.keelTop - KEEL_REACH_UP; // the vanilla bottom the keel hangs from
        tc.keelBottom = Math.min(vb, vb - (vb - tc.keelBottom) * keep);
    }

    /** Blocks a V1-J keel's top reaches into its island past the vanilla bottom ({@link TallTerrain#column}). */
    private static final double KEEL_REACH_UP = 3;

    /** The Inverted Shelf's strength (0..1, before the clearance mask), blended from the chunk's four corners. */
    private static double invertedStrength(ChunkCache c, ClusterLattice l, TallTerrain.Settings ts, int x, int z) {
        corners(c, l, ts);
        double fx = (x & 15) / 16.0, fz = (z & 15) / 16.0;
        return (c.inverted[0] * (1 - fz) + c.inverted[1] * fz) * (1 - fx) + (c.inverted[2] * (1 - fz) + c.inverted[3] * fz) * fx;
    }

    /** Whether the Inverted Shelf's range may hang anywhere in End chunk (cx, cz): any of its corners in a patch. From the seed alone. */
    public static boolean hangingIn(ClusterLattice l, int cx, int cz) {
        if (!InvertedShelfConfig.shape().enabled()) return false;
        TallTerrain.Settings ts = TerrainShapeConfig.tallTerrain();
        for (int k = 0; k < 4; k++)
            if (corner(l, ts, (cx + (k >> 1)) << 4, (cz + (k & 1)) << 4).inverted() > 0) return true;
        return false;
    }

    /**
     * The one builder of a column's hanging rock, shared by world gen ({@link #fill}) and {@link #hangingColumn}: island
     * height {@code f} and radius blended from the quart grid, the patch strength {@code st} and clearance mask {@code m}
     * blended from the chunk's corners. Returns whether any rock hangs there.
     */
    private static boolean hang(InvertedShelf iv, int x, int z, double f, double radius, double st, double m, InvertedShelf.Column out) {
        out.clear();
        if (!iv.settings().enabled() || !(st > 0) || !(f > iv.settings().rimF())) return false;
        iv.column(x, z, f, radius, st * m, out);
        return out.any() || out.shelves > 0;
    }

    /**
     * The Inverted Shelf's hanging rock in End column (x, z) as world gen makes it, from scratch (the smoke test, the Void
     * Slate and the tour read it): the same quart-grid island height and corner blends as {@link #fill}, through the same
     * builder. {@code out} is cleared first; returns the (blended) island height there.
     */
    public static double hangingColumn(ClusterLattice l, int x, int z, InvertedShelf.Column out) {
        out.clear();
        InvertedShelf.Settings is = InvertedShelfConfig.shape();
        double[] rad = {0};
        double f = quartHeight(l, x, z, rad);
        if (!is.enabled() || !(f > is.rimF())) return f;
        TallTerrain.Settings ts = TerrainShapeConfig.tallTerrain();
        int x0 = x & ~15, z0 = z & ~15;
        double fx = (x & 15) / 16.0, fz = (z & 15) / 16.0;
        Corner a = corner(l, ts, x0, z0), b = corner(l, ts, x0, z0 + 16), d = corner(l, ts, x0 + 16, z0), e = corner(l, ts, x0 + 16, z0 + 16);
        double st = (a.inverted() * (1 - fz) + b.inverted() * fz) * (1 - fx) + (d.inverted() * (1 - fz) + e.inverted() * fz) * fx;
        double m = (a.mask() * (1 - fz) + b.mask() * fz) * (1 - fx) + (d.mask() * (1 - fz) + e.mask() * fz) * fx;
        hang(InvertedShelf.of(l.seed(), is), x, z, f, rad[0], st, m, out);
        return f;
    }

    /** Fills {@code out} with the vertical terrain of End column (x, z) as world gen makes it, from scratch, with the same blends as {@link #fill}; returns the island height there. */
    public static double column(ClusterLattice l, TallTerrain.Settings ts, int x, int z, TallTerrain.Column out) {
        double[] rad = {0};
        double f = quartHeight(l, x, z, rad);
        int x0 = x & ~15, z0 = z & ~15;
        double fx = (x & 15) / 16.0, fz = (z & 15) / 16.0;
        double m = f > ts.keelF() - 8 ? (corner(l, ts, x0, z0).mask() * (1 - fz) + corner(l, ts, x0, z0 + 16).mask() * fz) * (1 - fx)
                + (corner(l, ts, x0 + 16, z0).mask() * (1 - fz) + corner(l, ts, x0 + 16, z0 + 16).mask() * fz) * fx : 0;
        TallTerrain.of(l.seed(), ts).column(x, z, f, rad[0], m, out);
        return f;
    }

    /**
     * The bottom of the V1-J keel left under End column (x, z) where the Inverted Shelf's range of strength
     * {@code strength} hangs ({@link InvertedShelf.Column#strength}), as world gen leaves it ({@link #fadeKeel}), or
     * +infinity where none hangs. From scratch, with the same blends as {@link #fill}.
     */
    public static double fadedKeelBottom(ClusterLattice l, int x, int z, double strength) {
        TallTerrain.Settings ts = TerrainShapeConfig.tallTerrain();
        if (!ts.enabled()) return Double.POSITIVE_INFINITY;
        TallTerrain.Column tc = new TallTerrain.Column();
        column(l, ts, x, z, tc);
        fadeKeel(tc, strength);
        return tc.keelTop > tc.keelBottom ? tc.keelBottom : Double.POSITIVE_INFINITY;
    }

    /**
     * The island height at End (x, z) blended from the four quart-grid corners round it, exactly as {@link #islandHeight}
     * does from a chunk's cache (float-rounded like it), with the blended radius in {@code rad[0]}. From scratch.
     */
    public static double quartHeight(ClusterLattice l, int x, int z, double[] rad) {
        int x0 = x & ~3, z0 = z & ~3;
        double fx = (x & 3) / 4.0, fz = (z & 3) / 4.0;
        double[] r = {0};
        double a = (float) ClusterIslandsDensity.height(l, x0, z0, r);
        double ra = (float) r[0];
        double b = (float) ClusterIslandsDensity.height(l, x0 + 4, z0, r);
        double rb = (float) r[0];
        double d = (float) ClusterIslandsDensity.height(l, x0, z0 + 4, r);
        double rd = (float) r[0];
        double e = (float) ClusterIslandsDensity.height(l, x0 + 4, z0 + 4, r);
        double re = (float) r[0];
        rad[0] = (ra * (1 - fx) + rb * fx) * (1 - fz) + (rd * (1 - fx) + re * fx) * fz;
        return (a * (1 - fx) + b * fx) * (1 - fz) + (d * (1 - fx) + e * fx) * fz;
    }

    /**
     * A ribbon running just over an island's top would hover a block or two over the ground: one whose underside
     * comes within {@code merge} blocks of the top (and whose crown is not under it) reaches down into the island
     * instead, so it joins the ground as a low ridge.
     */
    /** Half width (blocks) of the middle of a narrow ribbon that reaches into an island it skims: three columns across. */
    private static final double MERGE_CORE = 1.5;

    static void mergeIntoIsland(Ribbons.Column rc, TallTerrain.Settings ts, TallTerrain.Column tc, double f, double merge) {
        if (!(f > 0) || merge <= 0) return;
        double top = TallTerrain.vanillaTop(Math.min(80, f));
        if (ts.enabled() && tc.rise > 0 && f >= ts.cliffF()) top = Math.max(top, tc.tiered && f >= ts.tierF() ? tc.top2 : tc.top1);
        // (a loose chunk off a strip's edge stays as it is: it is a floating bit by design, and reaching down would make
        // it a pillar; so do the strip's last two blocks in from the broad line of its edge, or a column of its crumble
        // stands on the island like a stilt). Whether a strip reaches down is read off its centre line (its crown and
        // keel there), the same right across it: read off each column's own underside it picked out a one-block fin
        // along the keel's deepest line wherever that line only just dipped in reach. A narrow strip reaches down
        // with its middle three columns at least, never a single one.
        for (int k = 0; k < rc.layers; k++)
            if (!rc.loose[k] && rc.body[k] >= Math.min(2, rc.bodyHalf[k] - MERGE_CORE) && rc.midTop[k] >= top - 2 && rc.midBottom[k] < top + merge)
                rc.bottom[k] = Math.min(rc.bottom[k], top - 4);
    }

    /** How clear End column (x, z) is of structures and wells, 0..1: under 1 the ribbons are thinned there. */
    public static double ribbonClearance(ClusterLattice l, int x, int z) {
        RibbonField field = new RibbonField();
        field.set(l, TerrainShapeConfig.tallTerrain());
        return field.clear(x, z);
    }

    /**
     * The ribbons over End column (x, z) as world gen makes them (thinned round structures, reaching into islands they
     * skim), from scratch: what the smoke test and the Void Slate read. {@code out} is cleared first.
     */
    public static void ribbonColumn(ClusterLattice l, int x, int z, Ribbons.Column out) {
        out.clear();
        Ribbons.Settings rs = TerrainShapeConfig.ribbons();
        if (!rs.enabled()) return;
        Ribbons r = Ribbons.of(l.seed(), rs);
        if (!r.mayHold(x, z)) return;
        double e = l.settings().endScale();
        double past = l.pastAnyEdge(x / e, z / e);
        if (r.region(x, z, past) <= 0) return;
        TallTerrain.Settings ts = TerrainShapeConfig.tallTerrain();
        int x0 = x & ~15, z0 = z & ~15;
        double fx = (x & 15) / 16.0, fz = (z & 15) / 16.0;
        RibbonField field = new RibbonField();
        field.set(l, ts);
        r.column(x, z, past, field.clear(x, z), field, out);
        if (out.layers == 0) return;
        double[] rad = {0};
        double f = ClusterIslandsDensity.height(l, x, z, rad);
        TallTerrain.Column tc = new TallTerrain.Column();
        if (ts.enabled() && f > 0) {
            double m = (corner(l, ts, x0, z0).mask() * (1 - fz) + corner(l, ts, x0, z0 + 16).mask() * fz) * (1 - fx)
                    + (corner(l, ts, x0 + 16, z0).mask() * (1 - fz) + corner(l, ts, x0 + 16, z0 + 16).mask() * fz) * fx;
            TallTerrain.of(l.seed(), ts).column(x, z, f, rad[0], m, tc);
        }
        mergeIntoIsland(out, ts, tc, f, rs.islandMerge());
    }

    /**
     * Every End column's past and clearance exactly as {@link #fill} works them out for it (the clearance blended from
     * its chunk's four cached corners), for a ribbon column's connectivity chain to read its neighbours by. A worker
     * thread keeps one in its chunk cache.
     */
    static final class RibbonField implements Ribbons.Field {
        private ClusterLattice l;
        private TallTerrain.Settings ts;

        void set(ClusterLattice l, TallTerrain.Settings ts) {
            this.l = l;
            this.ts = ts;
        }

        @Override
        public double past(int x, int z) {
            double e = l.settings().endScale();
            return l.pastAnyEdge(x / e, z / e);
        }

        @Override
        public double clear(int x, int z) {
            int x0 = x & ~15, z0 = z & ~15;
            double fx = (x & 15) / 16.0, fz = (z & 15) / 16.0;
            return (corner(l, ts, x0, z0).clear() * (1 - fz) + corner(l, ts, x0, z0 + 16).clear() * fz) * (1 - fx)
                    + (corner(l, ts, x0 + 16, z0).clear() * (1 - fz) + corner(l, ts, x0 + 16, z0 + 16).clear() * fz) * fx;
        }
    }

    /** The island height at (x, z), blended from the four quart-grid corners round it (each sampled once a chunk). */
    private static double islandHeight(ChunkCache c, ClusterLattice l, int x, int z) {
        int qx = (x & 15) >> 2, qz = (z & 15) >> 2;
        double fx = (x & 3) / 4.0, fz = (z & 3) / 4.0;
        double a = corner(c, l, qx, qz), b = corner(c, l, qx + 1, qz), d = corner(c, l, qx, qz + 1), e = corner(c, l, qx + 1, qz + 1);
        return (a * (1 - fx) + b * fx) * (1 - fz) + (d * (1 - fx) + e * fx) * fz;
    }

    /** The radius of the island (x, z) belongs to, blended from the quart-grid corners round it. */
    private static double islandRadius(ChunkCache c, ClusterLattice l, int x, int z) {
        int qx = (x & 15) >> 2, qz = (z & 15) >> 2;
        double fx = (x & 3) / 4.0, fz = (z & 3) / 4.0;
        corner(c, l, qx, qz);
        corner(c, l, qx + 1, qz);
        corner(c, l, qx, qz + 1);
        corner(c, l, qx + 1, qz + 1);
        double a = c.radius[qx * 5 + qz], b = c.radius[(qx + 1) * 5 + qz], d = c.radius[qx * 5 + qz + 1], e = c.radius[(qx + 1) * 5 + qz + 1];
        return (a * (1 - fx) + b * fx) * (1 - fz) + (d * (1 - fx) + e * fx) * fz;
    }

    /**
     * Whether any island in or right round End chunk (cx, cz) is lifted (V1-J), from the seed alone: the rough
     * Wastes leave such chunks' shapes as they are. Samples the chunk grid's corners round it.
     */
    public static boolean liftedIn(ClusterLattice l, int cx, int cz) {
        TallTerrain.Settings ts = TerrainShapeConfig.tallTerrain();
        if (!ts.enabled() || ts.liftMax() <= 0) return false;
        TallTerrain tt = TallTerrain.of(l.seed(), ts);
        TallTerrain.Column col = new TallTerrain.Column();
        double[] r = {0};
        for (int i = -1; i <= 2; i++)
            for (int j = -1; j <= 2; j++) {
                int x = (cx + i) << 4, z = (cz + j) << 4; // the chunk grid, whose masks the terrain has cached
                double f = ClusterIslandsDensity.height(l, x, z, r);
                if (f < ts.cliffF() - ts.overhang() - 4) continue;
                tt.column(x, z, Math.max(f, ts.cliffF()), r[0], corner(l, ts, x, z).mask(), col);
                if (col.rise > 0) return true;
            }
        return false;
    }

    /**
     * The lowest y of the lifted rock in End column (x, z) (V1-J), or +infinity where the column is not lifted: the
     * Void Slate leaves a lifted island's cliffs End Stone. From scratch (no chunk cache); call it only in chunks
     * {@link #liftedIn} says are lifted.
     */
    public static double liftFloor(ClusterLattice l, int x, int z) {
        TallTerrain.Settings ts = TerrainShapeConfig.tallTerrain();
        return liftFloor(l, ts, TallTerrain.of(l.seed(), ts), new TallTerrain.Column(), x, z);
    }

    /** As {@link #liftFloor(ClusterLattice, int, int)}, with the terrain and a scratch column the caller keeps (one per chunk). */
    public static double liftFloor(ClusterLattice l, TallTerrain.Settings ts, TallTerrain tt, TallTerrain.Column col, int x, int z) {
        double[] r = {0};
        double f = ClusterIslandsDensity.height(l, x, z, r);
        if (!ts.enabled() || f < ts.cliffF() - ts.overhang() - 4) return Double.POSITIVE_INFINITY;
        int x0 = x & ~15, z0 = z & ~15;
        double fx = (x & 15) / 16.0, fz = (z & 15) / 16.0;
        double m = (corner(l, ts, x0, z0).mask() * (1 - fz) + corner(l, ts, x0, z0 + 16).mask() * fz) * (1 - fx)
                + (corner(l, ts, x0 + 16, z0).mask() * (1 - fz) + corner(l, ts, x0 + 16, z0 + 16).mask() * fz) * fx;
        tt.column(x, z, f, r[0], m, col);
        return col.rise > 0 ? col.base : Double.POSITIVE_INFINITY;
    }

    /** The radius of the island End (x, z) belongs to (0 over the void), from scratch. */
    static double radiusAt(ClusterLattice l, int x, int z) {
        double[] r = {0};
        ClusterIslandsDensity.height(l, x, z, r);
        return r[0];
    }

    private static double corner(ChunkCache c, ClusterLattice l, int qx, int qz) {
        int k = qx * 5 + qz;
        if (!c.fValid[k]) {
            double[] r = {0};
            c.f[k] = ClusterIslandsDensity.height(l, (c.cx << 4) + qx * 4, (c.cz << 4) + qz * 4, r);
            c.radius[k] = (float) r[0];
            c.fValid[k] = true;
        }
        return c.f[k];
    }

    /** The clearance mask, blended from the chunk's four corners. */
    private static double mask(ChunkCache c, ClusterLattice l, TallTerrain.Settings ts, int x, int z) {
        corners(c, l, ts);
        double fx = (x & 15) / 16.0, fz = (z & 15) / 16.0;
        return (c.mask[0] * (1 - fz) + c.mask[1] * fz) * (1 - fx) + (c.mask[2] * (1 - fz) + c.mask[3] * fz) * fx;
    }

    /** The structures' clearance alone (what thins the ribbons), blended from the chunk's four corners. */
    private static double clear(ChunkCache c, ClusterLattice l, TallTerrain.Settings ts, int x, int z) {
        corners(c, l, ts);
        double fx = (x & 15) / 16.0, fz = (z & 15) / 16.0;
        return (c.clear[0] * (1 - fz) + c.clear[1] * fz) * (1 - fx) + (c.clear[2] * (1 - fz) + c.clear[3] * fz) * fx;
    }

    private static void corners(ChunkCache c, ClusterLattice l, TallTerrain.Settings ts) {
        if (c.maskValid) return;
        for (int k = 0; k < 4; k++) {
            Corner q = corner(l, ts, (c.cx + (k >> 1)) << 4, (c.cz + (k & 1)) << 4);
            c.mask[k] = q.mask();
            c.clear[k] = q.clear();
            c.inverted[k] = q.inverted();
        }
        c.maskValid = true;
    }

    /** Keyed on the Inverted Shelf's placement too: it differs between worlds whose biome sources do or don't place it. */
    private record CornerKey(long seed, int x, int z, io.github.rowena151.endoverhaul.lattice.EndZones.Inverted inv) {}

    /** A chunk corner's full mask (lattice times structures) and the structures' clearance alone. */
    private record Corner(double mask, double clear, double inverted) {}

    private static final ConcurrentHashMap<CornerKey, Corner> CORNERS = new ConcurrentHashMap<>();

    private static Corner corner(ClusterLattice l, TallTerrain.Settings ts, int x, int z) {
        if (CORNERS.size() > 65536) CORNERS.clear();
        return CORNERS.computeIfAbsent(new CornerKey(l.seed(), x, z, EndBiomes.inverted()), k -> {
            double clear = clearAt(l, ts, k.x(), k.z());
            double m = clear <= 0 ? 0 : latticeMask(l, ts, k.x(), k.z());
            InvertedShelf.Settings is = InvertedShelfConfig.shape();
            double inv = is.enabled() ? smooth(io.github.rowena151.endoverhaul.lattice.EndZones.invertedDepth(l, k.x(), k.z(), EndOverhaulConfig.biomeRules(),
                    FirstSites.of(l), k.inv()) / Math.max(1e-6, is.edgeRamp())) : 0;
            return new Corner(m * clear, clear, inv);
        });
    }

    /** Forgets the cached chunk corners, feature cells and every thread's last chunk (on server start and stop: the next world may differ in seed-independent ways, as its biome source). */
    public static synchronized void clearCaches() {
        generation++;
        CORNERS.clear();
        CELLS.clear();
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** {@link TallTerrain#mask}, and 0 along the stone roads: they run level, so no lifted island stands across one. */
    private static double latticeMask(ClusterLattice l, TallTerrain.Settings ts, double x, double z) {
        double m = TallTerrain.mask(l, x, z, ts, EndOverhaulConfig.eyrieRadius(), EndOverhaulConfig.satelliteIslandRadius(), EndOverhaulConfig.wildIslandRadius());
        return m <= 0 ? 0 : m * CausewayStones.roadClear(l, x, z, Math.max(1, ts.clearRamp()));
    }

    /** The full clearance mask at End (x, z): the lattice's ({@link TallTerrain#mask}) times the structures' ({@link #clearAt}). */
    public static double maskAt(ClusterLattice l, TallTerrain.Settings ts, double x, double z) {
        double m = latticeMask(l, ts, x, z);
        if (m <= 0) return 0;
        return m * clearAt(l, ts, (int) x, (int) z);
    }

    /**
     * Where the structures let the vertical terrain and the Ribbons change End (x, z), 0..1: 0 within the clearance of
     * a spot where a city, relay, Keeper dungeon or rift outpost could stand, of a First
     * well, or of a Big Spire's rock; 1 well clear of them all.
     */
    public static double clearAt(ClusterLattice l, TallTerrain.Settings ts, int x, int z) {
        TallTerrain.Features fs = TerrainShapeConfig.features();
        double ramp = Math.max(1, ts.clearRamp());
        double t = smooth((structureDistance(l, x, z, fs.structureClearance() + (int) ramp) - fs.structureClearance()) / ramp);
        if (t <= 0) return 0;
        int wr = Math.max(1, fs.wellRamp());
        t *= smooth((wellDistance(l, x, z, fs.wellClearance() + wr) - fs.wellClearance()) / wr);
        if (t <= 0) return 0;
        int sr = Math.max(1, fs.spireRamp());
        t *= smooth((spireDistance(l, x, z) - fs.spireClearance()) / sr);
        return t;
    }

    /** Blocks a structure's start chunk centre is taken to reach (a city's or relay's footprint, about). */
    private static final int START_REACH = 16;
    /** Blocks a rift outpost's far half (a waystone, shrine or crypt) is taken to reach. */
    private static final int OUTPOST_REACH = 8;

    /**
     * Distance from End (x, z) to the nearest spot within {@code reach} where a city or relay could start on land, a
     * Keeper dungeon's planned footprint, a Ragwing's nest, or a rift outpost's far half; infinity when there is none.
     * From the seed alone.
     */
    public static double structureDistance(ClusterLattice l, int x, int z, int reach) {
        return structureDistance(l, x, z, reach, true, Integer.MIN_VALUE, Integer.MIN_VALUE);
    }

    /** As {@link #structureDistance}, but for the rift outposts' far halves: what a trial dungeon under one of those must keep clear of. */
    public static double builtDistance(ClusterLattice l, int x, int z, int reach) {
        return structureDistance(l, x, z, reach, false, Integer.MIN_VALUE, Integer.MIN_VALUE);
    }

    /** The same, less the city that starts in chunk (cityX, cityZ): for what lies under that city itself. */
    public static double builtDistance(ClusterLattice l, int x, int z, int reach, int cityX, int cityZ) {
        return structureDistance(l, x, z, reach, false, cityX, cityZ);
    }

    /** The middles of the chunks an End City may start in, within {@code reach} of (x, z) on land ({x, z} each). From the seed alone. */
    public static java.util.List<int[]> cityStarts(ClusterLattice l, int x, int z, int reach) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
        StructureSpots.Spread s = StructureSpots.cities();
        if (s == null) return out;
        for (int i = Math.floorDiv((x - reach) >> 4, s.spacing()); i <= Math.floorDiv((x + reach) >> 4, s.spacing()); i++)
            for (int j = Math.floorDiv((z - reach) >> 4, s.spacing()); j <= Math.floorDiv((z + reach) >> 4, s.spacing()); j++) {
                int[] at = s.start(r, l.seed(), i, j);
                if (at == null) continue;
                int bx = (at[0] << 4) + 8, bz = (at[1] << 4) + 8;
                if (Math.hypot(x - bx, z - bz) <= reach && ClusterIslandsDensity.height(l, bx, bz) > 0) out.add(new int[] {bx, bz});
            }
        return out;
    }

    private static double structureDistance(ClusterLattice l, int x, int z, int reach, boolean outposts, int skipX, int skipZ) {
        long seed = l.seed();
        double best = Double.POSITIVE_INFINITY;
        int c0x = (x - reach) >> 4, c1x = (x + reach) >> 4, c0z = (z - reach) >> 4, c1z = (z + reach) >> 4;
        WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
        for (StructureSpots.Spread s : StructureSpots.citiesAndRelays())
            for (int i = Math.floorDiv(c0x, s.spacing()); i <= Math.floorDiv(c1x, s.spacing()); i++)
                for (int j = Math.floorDiv(c0z, s.spacing()); j <= Math.floorDiv(c1z, s.spacing()); j++) {
                    int[] at = s.start(r, seed, i, j);
                    if (at == null || at[0] < c0x - 1 || at[0] > c1x + 1 || at[1] < c0z - 1 || at[1] > c1z + 1) continue;
                    if (s == StructureSpots.cities() && at[0] == skipX && at[1] == skipZ) continue;
                    int bx = (at[0] << 4) + 8, bz = (at[1] << 4) + 8;
                    if (ClusterIslandsDensity.height(l, bx, bz) <= 0) continue;
                    best = Math.min(best, Math.hypot(x - bx, z - bz) - START_REACH);
                }
        best = Math.min(best, keeperDistance(l, x, z, reach));
        // the Ragwings' nests, laid on the land once their dragons come, and
        // rift outposts: the far halves of the satellites' extra gates (seed-only plans)
        double e = l.settings().endScale();
        int nest = EndOverhaulConfig.wildNestRadius() + io.github.rowena151.endoverhaul.dragon.RagwingNest.SPREAD;
        for (Cluster cl : l.clustersAround(x / e, z / e, 1)) {
            for (var w : cl.wild()) {
                double d = Math.hypot(x - w.centerX() * e, z - w.centerZ() * e) - nest;
                if (d <= reach) best = Math.min(best, d);
            }
            if (outposts && EndOverhaulConfig.riftExtras())
                for (Satellite sat : cl.satellites())
                    for (RiftExtras.Extra ex : RiftExtraGates.plan(l, sat)) {
                        if (ex.kind().setOnUse()) continue;
                        double d = Math.hypot(x - ex.farX(), z - ex.farZ()) - OUTPOST_REACH;
                        if (d <= reach) best = Math.min(best, d);
                    }
        }
        return best;
    }

    /** Distance from (x, z) to the nearest Keeper dungeon's footprint, the one its start will most likely take (it searches up to four chunks out), looking {@code reach} blocks round; infinite if none. From the seed alone. */
    public static double keeperDistance(ClusterLattice l, int x, int z, int reach) {
        double best = Double.POSITIVE_INFINITY;
        int c0x = (x - reach) >> 4, c1x = (x + reach) >> 4, c0z = (z - reach) >> 4, c1z = (z + reach) >> 4;
        WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
        int keeper = Math.max(8, EndOverhaulConfig.keeperDungeonSpacing() / 16);
        var ks = new StructureSpots.Spread(keeper, keeper / 2, StructureSpots.keeperSalt(), RandomSpreadType.TRIANGULAR);
        int kr = KeeperDungeonSites.SEARCH + 3; // chunks: the search, and the footprint's 40 blocks
        for (int i = Math.floorDiv(c0x - kr, keeper); i <= Math.floorDiv(c1x + kr, keeper); i++)
            for (int j = Math.floorDiv(c0z - kr, keeper); j <= Math.floorDiv(c1z + kr, keeper); j++) {
                int[] at = ks.start(r, l.seed(), i, j);
                if (at[0] < c0x - kr || at[0] > c1x + kr || at[1] < c0z - kr || at[1] > c1z + kr) continue;
                for (KeeperDungeonSites.Site site : KeeperDungeonSites.planned(l, at[0], at[1])) best = Math.min(best, site.distance(x, z));
            }
        return best;
    }

    /** Distance from End (x, z) to the nearest First well's grounds (its Heart less the cairns' ring) within {@code reach}. */
    public static double wellDistance(ClusterLattice l, int x, int z, int reach) {
        int grounds = EndOverhaulConfig.wellFeatureClearance();
        double best = Double.POSITIVE_INFINITY;
        for (var w : EndLattice.wells(l.seed()).near(x, z, reach + grounds)) best = Math.min(best, w.distance(x, z) - grounds);
        return best;
    }

    /** Distance from End (x, z) to the rock of the nearest Big Spire in the cells round it; infinity when none. */
    public static double spireDistance(ClusterLattice l, int x, int z) {
        if (!EndOverhaulConfig.bigSpires()) return Double.POSITIVE_INFINITY;
        int cell = EndOverhaulConfig.bigSpireCell();
        double best = Double.POSITIVE_INFINITY;
        for (int a = -1; a <= 1; a++)
            for (int b = -1; b <= 1; b++) {
                SpireShape sp = BigSpireDensity.spireFor(l, x + a * cell, z + b * cell);
                if (sp != null) best = Math.min(best, Math.hypot(x - sp.x(), z - sp.z()) - sp.reach());
            }
        return best;
    }

    // ---- stacked islands and arches, one at most a cell ----

    private record CellKey(long seed, int ci, int cj) {}

    private static final ConcurrentHashMap<CellKey, Optional<Object>> CELLS = new ConcurrentHashMap<>();

    private static void features(ChunkCache c, ClusterLattice l, TallTerrain.Settings ts) {
        double[] range = new double[2];
        c.features = collect(l, ts, c.cx, c.cz, range);
        c.featLo = range[0];
        c.featHi = range[1];
    }

    /** The stacked islands and arches reaching End chunk (cx, cz); {@code range} gets their lowest and highest y. */
    private static List<Object> collect(ClusterLattice l, TallTerrain.Settings ts, int cx, int cz, double[] range) {
        List<Object> out = new ArrayList<>(2);
        double lo = Double.POSITIVE_INFINITY, hi = Double.NEGATIVE_INFINITY;
        TallTerrain.Features fs = TerrainShapeConfig.features();
        if (ts.enabled() && (fs.stackChance() > 0 || fs.archChance() > 0)) {
            int cell = fs.cell();
            int x0 = cx << 4, z0 = cz << 4;
            // a feature's rock never reaches farther than this from its cell's spot (which lies inside the cell)
            int far = (int) fs.maxReach();
            for (int ci = Math.floorDiv(x0 - far, cell); ci <= Math.floorDiv(x0 + 15 + far, cell); ci++)
                for (int cj = Math.floorDiv(z0 - far, cell); cj <= Math.floorDiv(z0 + 15 + far, cell); cj++) {
                    Object o = cell(l, ts, ci, cj, cell);
                    if (o == null) continue;
                    double fx, fz, reach, a, b;
                    if (o instanceof TallTerrain.Floater fl) {
                        fx = fl.x(); fz = fl.z(); reach = fl.reach(); a = fl.minY(); b = fl.maxY();
                    } else {
                        TallTerrain.Arch ar = (TallTerrain.Arch) o;
                        fx = ar.x(); fz = ar.z(); reach = ar.reach(); a = ar.minY(); b = ar.maxY();
                    }
                    if (fx + reach < x0 || fx - reach > x0 + 16 || fz + reach < z0 || fz - reach > z0 + 16) continue;
                    out.add(o);
                    lo = Math.min(lo, a);
                    hi = Math.max(hi, b);
                }
        }
        range[0] = lo;
        range[1] = hi;
        return out;
    }

    /** The stacked islands and arches that reach End chunk (cx, cz) (V1-J): the Void Slate leaves their rock End Stone. */
    public static List<Object> featuresIn(ClusterLattice l, int cx, int cz) {
        return collect(l, TerrainShapeConfig.tallTerrain(), cx, cz, new double[2]);
    }

    /** Whether End block (x, y, z) is rock of one of {@code features} ({@link #featuresIn}); {@code tt} the world's terrain. */
    public static boolean inFeature(TallTerrain tt, List<Object> features, int x, int y, int z) {
        for (int i = 0, n = features.size(); i < n; i++) {
            Object o = features.get(i);
            if (o instanceof TallTerrain.Floater fl && y >= fl.minY() && y <= fl.maxY() && tt.density(fl, x, y, z) > 0) return true;
            if (o instanceof TallTerrain.Arch a && y >= a.minY() && y <= a.maxY() && tt.density(a, x, y, z) > 0) return true;
        }
        return false;
    }

    /** The stacked island or arch of a cell, or null. */
    public static Object cell(ClusterLattice l, TallTerrain.Settings ts, int ci, int cj, int cell) {
        if (CELLS.size() > 16384) CELLS.clear();
        return CELLS.computeIfAbsent(new CellKey(l.seed(), ci, cj), k -> Optional.ofNullable(findFeature(l, ts, ci, cj, cell))).orElse(null);
    }

    private static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static Object findFeature(ClusterLattice l, TallTerrain.Settings ts, int ci, int cj, int cell) {
        TallTerrain.Features fs = TerrainShapeConfig.features();
        long h = mix(mix(l.seed() ^ 0x4F1BBCDCBFA53E0BL) + ci * 0x9E3779B97F4A7C15L + cj * 0xC2B2AE3D27D4EB4FL);
        double roll = unit(h);
        double pFloat = fs.stackChance(), pArch = fs.archChance();
        // Waymark Arches (Dec 21): commoner and taller where the cell's middle is End Wastes, and they point to a well
        boolean waymark = TerrainShapeConfig.waymarkChance() > 0
                && EndBiomes.zone(l, ci * cell + cell / 2.0, cj * cell + cell / 2.0) == io.github.rowena151.endoverhaul.lattice.EndZones.Zone.WASTES;
        if (waymark) pArch = Math.max(pArch, TerrainShapeConfig.waymarkChance());
        boolean floater = roll < pFloat, arch = !floater && roll < pFloat + pArch;
        if (!floater && !arch) return null;
        // thick land in the cell's interior, well clear of anything the mask keeps as it was
        int edge = fs.edge(), step = Math.max(1, fs.step());
        // a Waymark Arch stands on smaller islands than other arches, so the Wastes' islands carry them
        double land = floater ? fs.stackLand() : waymark ? Math.min(fs.archLand(), TerrainShapeConfig.waymarkLand()) : fs.archLand();
        double footLand = waymark ? Math.min(fs.archFootLand(), TerrainShapeConfig.waymarkFootLand()) : fs.archFootLand();
        int x0 = ci * cell, z0 = cj * cell;
        int n = 0;
        for (int x = x0 + edge; x <= x0 + cell - edge; x += step)
            for (int z = z0 + edge; z <= z0 + cell - edge; z += step)
                if (ClusterIslandsDensity.height(l, x, z) >= land) n++;
        if (n == 0) return null;
        // a Waymark Arch tries a few spots in its cell (the Wastes' islands are small, so one spot's feet often miss);
        // every other feature keeps its single seeded try
        int tries = floater || !waymark ? 1 : Math.max(1, TerrainShapeConfig.waymarkTries());
        for (int t = 0; t < tries; t++) {
            Object f = attempt(l, ts, fs, t == 0 ? h : mix(h + 0x632BE59BD9B4E019L * t), floater, waymark, land, footLand, x0, z0, cell, edge, step, n);
            if (f != null) return f;
        }
        return null;
    }

    /** One seeded try at a cell's feature ({@link #findFeature}); {@code n} the cell's spots with {@code land} under them. */
    private static Object attempt(ClusterLattice l, TallTerrain.Settings ts, TallTerrain.Features fs, long h, boolean floater, boolean waymark,
            double land, double footLand, int x0, int z0, int cell, int edge, int step, int n) {
        int pick = (int) (unit(mix(h + 1)) * n), atX = 0, atZ = 0;
        search:
        for (int x = x0 + edge; x <= x0 + cell - edge; x += step)
            for (int z = z0 + edge; z <= z0 + cell - edge; z += step)
                if (ClusterIslandsDensity.height(l, x, z) >= land && pick-- == 0) {
                    atX = x;
                    atZ = z;
                    break search;
                }
        if (maskAt(l, ts, atX, atZ) < fs.minMask()) return null;
        // never over, under or against a Big Spire (its rock stays clear by the spire clearance)
        if (spireDistance(l, atX, atZ) < fs.maxReach() + fs.spireClearance()) return null;
        TallTerrain tt = TallTerrain.of(l.seed(), ts);
        if (floater) {
            double r = fs.stackMinR() + (Math.max(fs.stackMinR(), fs.stackMaxR()) - fs.stackMinR()) * unit(mix(h + 2));
            double ang = unit(mix(h + 3)) * Math.PI * 2, off = r * 0.6 * unit(mix(h + 4));
            double fx = atX + Math.cos(ang) * off, fz = atZ + Math.sin(ang) * off;
            double ground = groundTop(l, ts, tt, (int) fx, (int) fz);
            double gap = fs.stackMinGap() + (Math.max(fs.stackMinGap(), fs.stackMaxGap()) - fs.stackMinGap()) * unit(mix(h + 5));
            double y = ground + gap + r * 0.95;
            if (y > fs.stackCap()) {
                r -= (y - fs.stackCap()) / 0.95;
                y = fs.stackCap();
            }
            if (r < fs.stackMinFit()) return null;
            return new TallTerrain.Floater(fx, fz, y, r, mix(h + 6));
        }
        double ang = unit(mix(h + 3)) * Math.PI;
        int minHalf = fs.archMinHalf(), minRise = fs.archMinRise(), maxRise = Math.max(fs.archMinRise(), fs.archMaxRise());
        double wellX = Double.NaN, wellZ = Double.NaN;
        if (waymark) {
            minRise = TerrainShapeConfig.waymarkRiseMin();
            maxRise = Math.max(minRise, TerrainShapeConfig.waymarkRiseMax());
            minHalf = Math.max(minHalf, (int) Math.ceil(minRise / 1.15)); // a span wide enough for the rise
            var well = FirstSites.nearestSite(l, atX, atZ, TerrainShapeConfig.waymarkWellRange());
            if (well.isPresent()) {
                wellX = well.get().x() + 0.5;
                wellZ = well.get().z() + 0.5;
                // the opening (across the span) faces the well
                ang = Math.atan2(wellZ - atZ, wellX - atX) + Math.PI / 2;
            }
        }
        double half = minHalf + (Math.max(minHalf, fs.archMaxHalf()) - minHalf) * unit(mix(h + 2));
        int ax = (int) Math.round(atX + Math.cos(ang) * half), az = (int) Math.round(atZ + Math.sin(ang) * half);
        int bx = (int) Math.round(atX - Math.cos(ang) * half), bz = (int) Math.round(atZ - Math.sin(ang) * half);
        if (ClusterIslandsDensity.height(l, ax, az) < footLand || ClusterIslandsDensity.height(l, bx, bz) < footLand) return null;
        if (maskAt(l, ts, ax, az) < fs.minMask() || maskAt(l, ts, bx, bz) < fs.minMask()) return null;
        double ta = groundTop(l, ts, tt, ax, az), tb = groundTop(l, ts, tt, bx, bz), tm = groundTop(l, ts, tt, atX, atZ);
        if (Math.abs(ta - tb) > 5) return null;
        double base = Math.min(ta, tb) - 1;
        double rise = Math.min(half * 1.15, Math.max(half * 0.7, minRise + (maxRise - minRise) * unit(mix(h + 5))));
        double thick = fs.archThick() + fs.archThickVar() * unit(mix(h + 6)), width = fs.archWidth() + fs.archWidthVar() * unit(mix(h + 7));
        rise = Math.min(rise, fs.archCap() - thick - base);
        if (rise < 10 || base + rise - thick / 2 < tm + 6) return null; // the span must stand clear of the ground under it
        return new TallTerrain.Arch(atX, atZ, ang, half, base, rise, thick, width, waymark, wellX, wellZ);
    }

    /** The top of the land at (x, z) as the terrain will make it: the vanilla top, or a lifted island's top. */
    private static double groundTop(ClusterLattice l, TallTerrain.Settings ts, TallTerrain tt, int x, int z) {
        double f = ClusterIslandsDensity.height(l, x, z);
        TallTerrain.Column c = new TallTerrain.Column();
        tt.column(x, z, f, radiusAt(l, x, z), maskAt(l, ts, x, z), c);
        double top = TallTerrain.vanillaTop(Math.min(80, f));
        if (c.rise > 0 && f >= ts.cliffF()) top = Math.max(top, c.tiered && f >= ts.tierF() ? c.top2 : c.top1);
        return top;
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
