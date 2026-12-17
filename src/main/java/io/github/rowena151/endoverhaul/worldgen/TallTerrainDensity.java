package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.TerrainShapeConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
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
public final class TallTerrainDensity implements DensityFunction.SimpleFunction {
    public static final TallTerrainDensity INSTANCE = new TallTerrainDensity();
    public static final MapCodec<TallTerrainDensity> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<TallTerrainDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private TallTerrainDensity() {}

    /** A worker thread's last chunk of columns. */
    private static final class ChunkCache {
        ClusterLattice lattice;
        int cx = Integer.MIN_VALUE, cz = Integer.MIN_VALUE;
        final float[] f = new float[25], radius = new float[25];
        final boolean[] fValid = new boolean[25];
        final double[] mask = new double[4];
        boolean maskValid;
        final boolean[] valid = new boolean[256];
        final TallTerrain.Column[] tall = new TallTerrain.Column[256];
        final Ribbons.Column[] ribbon = new Ribbons.Column[256];
        final double[] lo = new double[256], hi = new double[256];
        List<Object> features;
        double featLo, featHi;
        TallTerrain tt;

        ChunkCache() {
            for (int i = 0; i < 256; i++) {
                tall[i] = new TallTerrain.Column();
                ribbon[i] = new Ribbons.Column();
            }
        }

        void reset(ClusterLattice l, int cx, int cz, TallTerrain.Settings ts) {
            if (lattice != l || tt == null || tt.settings() != ts) tt = TallTerrain.of(l.seed(), ts);
            lattice = l;
            this.cx = cx;
            this.cz = cz;
            java.util.Arrays.fill(fValid, false);
            java.util.Arrays.fill(valid, false);
            maskValid = false;
            features = null;
        }
    }

    private static final ThreadLocal<ChunkCache> CACHE = ThreadLocal.withInitial(ChunkCache::new);

    @Override
    public double compute(FunctionContext ctx) {
        if (!EndLattice.hasActive()) return -1;
        int x = ctx.blockX(), y = ctx.blockY(), z = ctx.blockZ();
        TallTerrain.Settings ts = TerrainShapeConfig.tallTerrain();
        Ribbons.Settings rs = TerrainShapeConfig.ribbons();
        if (!ts.enabled() && !rs.enabled()) return -1;
        ClusterLattice l = EndLattice.active();
        ChunkCache c = CACHE.get();
        int cx = x >> 4, cz = z >> 4;
        if (c.lattice != l || c.cx != cx || c.cz != cz) c.reset(l, cx, cz, ts);
        int i = ((x & 15) << 4) | (z & 15);
        if (!c.valid[i]) fill(c, l, ts, rs, x, z, i);
        if (c.features == null) features(c, l, ts);
        boolean inCol = y >= c.lo[i] - 1 && y <= c.hi[i] + 1;
        boolean inFeat = !c.features.isEmpty() && y >= c.featLo && y <= c.featHi;
        if (!inCol && !inFeat) return -1;
        double v = -1;
        TallTerrain tt = c.tt;
        if (inCol) {
            v = Math.max(v, tt.density(c.tall[i], y));
            if (c.ribbon[i].layers > 0) v = Math.max(v, c.ribbon[i].density(y));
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
        if (ts.enabled()) {
            double f = islandHeight(c, l, x, z);
            double m = f > ts.keelF() - 8 ? mask(c, l, ts, x, z) : 0;
            c.tt.column(x, z, f, islandRadius(c, l, x, z), m, tc);
            lo = tc.minY();
            hi = tc.maxY();
        } else tc.rise = 0;
        rc.clear();
        if (rs.enabled()) {
            Ribbons r = Ribbons.of(l.seed(), rs);
            if (r.mayHold(x, z)) {
                double e = l.settings().endScale();
                r.column(x, z, EndZones.pastAnyEdge(l, x / e, z / e), rc);
                if (rc.layers > 0) {
                    lo = Math.min(lo, rc.minY());
                    hi = Math.max(hi, rc.maxY());
                }
            }
        }
        c.lo[i] = lo;
        c.hi[i] = hi;
        c.valid[i] = true;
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
                tt.column(x, z, Math.max(f, ts.cliffF()), r[0], cornerMask(l, ts, x, z), col);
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
        double[] r = {0};
        double f = ClusterIslandsDensity.height(l, x, z, r);
        if (!ts.enabled() || f < ts.cliffF() - ts.overhang() - 4) return Double.POSITIVE_INFINITY;
        int x0 = x & ~15, z0 = z & ~15;
        double fx = (x & 15) / 16.0, fz = (z & 15) / 16.0;
        double m = (cornerMask(l, ts, x0, z0) * (1 - fz) + cornerMask(l, ts, x0, z0 + 16) * fz) * (1 - fx)
                + (cornerMask(l, ts, x0 + 16, z0) * (1 - fz) + cornerMask(l, ts, x0 + 16, z0 + 16) * fz) * fx;
        TallTerrain.Column col = new TallTerrain.Column();
        TallTerrain.of(l.seed(), ts).column(x, z, f, r[0], m, col);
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
        if (!c.maskValid) {
            for (int k = 0; k < 4; k++) c.mask[k] = cornerMask(l, ts, (c.cx + (k >> 1)) << 4, (c.cz + (k & 1)) << 4);
            c.maskValid = true;
        }
        double fx = (x & 15) / 16.0, fz = (z & 15) / 16.0;
        return (c.mask[0] * (1 - fz) + c.mask[1] * fz) * (1 - fx) + (c.mask[2] * (1 - fz) + c.mask[3] * fz) * fx;
    }

    private record CornerKey(long seed, int x, int z) {}

    private static final ConcurrentHashMap<CornerKey, Double> CORNERS = new ConcurrentHashMap<>();

    private static double cornerMask(ClusterLattice l, TallTerrain.Settings ts, int x, int z) {
        if (CORNERS.size() > 65536) CORNERS.clear();
        return CORNERS.computeIfAbsent(new CornerKey(l.seed(), x, z), k -> maskAt(l, ts, k.x(), k.z()));
    }

    /** The full clearance mask at End (x, z): the lattice's ({@link TallTerrain#mask}) times the structures'. */
    public static double maskAt(ClusterLattice l, TallTerrain.Settings ts, double x, double z) {
        double m = TallTerrain.mask(l, x, z, ts, EndOverhaulConfig.eyrieRadius(), EndOverhaulConfig.satelliteIslandRadius(),
                EndOverhaulConfig.wildIslandRadius());
        if (m <= 0) return 0;
        int clear = TerrainShapeConfig.structureClearance();
        double d = structureDistance(l, (int) x, (int) z, clear + (int) ts.clearRamp());
        double t = Math.max(0, Math.min(1, (d - clear) / Math.max(1, ts.clearRamp())));
        return m * t * t * (3 - 2 * t);
    }

    /** The structure sets whose ground stays as it was: spacing, separation, salt, spread (their JSON). */
    private record Sites(int spacing, int separation, int salt, RandomSpreadType spread) {}

    private static final Sites[] SITES = {
            new Sites(20, 11, 10387313, RandomSpreadType.TRIANGULAR), // minecraft:end_cities
            new Sites(16, 6, 31415927, RandomSpreadType.LINEAR), // endoverhaul:first_village
            new Sites(20, 8, 52817361, RandomSpreadType.LINEAR), // endoverhaul:ender_relay
    };
    private static final int KEEPER_SALT = 61803399; // endoverhaul:keeper_dungeon

    /**
     * Distance from End (x, z) to the nearest spot within {@code reach} where a city, First village, relay or Keeper
     * dungeon could start on land, or a Lattice Gate stands; infinity when there is none.
     */
    public static double structureDistance(ClusterLattice l, int x, int z, int reach) {
        long seed = l.seed();
        double best = Double.POSITIVE_INFINITY;
        int keeper = Math.max(8, EndOverhaulConfig.keeperDungeonSpacing() / 16);
        Sites[] all = {SITES[0], SITES[1], SITES[2], new Sites(keeper, keeper / 2, KEEPER_SALT, RandomSpreadType.TRIANGULAR)};
        int c0x = (x - reach) >> 4, c1x = (x + reach) >> 4, c0z = (z - reach) >> 4, c1z = (z + reach) >> 4;
        for (Sites s : all)
            for (int i = Math.floorDiv(c0x, s.spacing()); i <= Math.floorDiv(c1x, s.spacing()); i++)
                for (int j = Math.floorDiv(c0z, s.spacing()); j <= Math.floorDiv(c1z, s.spacing()); j++) {
                    WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
                    r.setLargeFeatureWithSalt(seed, i, j, s.salt());
                    int span = s.spacing() - s.separation();
                    int sx = i * s.spacing() + s.spread().evaluate(r, span), sz = j * s.spacing() + s.spread().evaluate(r, span);
                    if (sx < c0x - 1 || sx > c1x + 1 || sz < c0z - 1 || sz > c1z + 1) continue;
                    int bx = (sx << 4) + 8, bz = (sz << 4) + 8;
                    if (ClusterIslandsDensity.height(l, bx, bz) <= 0) continue;
                    best = Math.min(best, Math.hypot(x - bx, z - bz) - 16);
                }
        for (var g : EndLattice.gates(seed).near(x, z, reach)) best = Math.min(best, g.distance(x, z));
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
        if (ts.enabled() && (TerrainShapeConfig.stackedIslandChance() > 0 || TerrainShapeConfig.archChance() > 0)) {
            int cell = TerrainShapeConfig.featureCell();
            int x0 = cx << 4, z0 = cz << 4;
            // a feature never reaches more than 48 blocks from its cell's interior
            for (int ci = Math.floorDiv(x0 - 48, cell); ci <= Math.floorDiv(x0 + 15 + 48, cell); ci++)
                for (int cj = Math.floorDiv(z0 - 48, cell); cj <= Math.floorDiv(z0 + 15 + 48, cell); cj++) {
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

    /** Whether End block (x, y, z) is rock of one of {@code features} ({@link #featuresIn}). */
    public static boolean inFeature(ClusterLattice l, List<Object> features, int x, int y, int z) {
        TallTerrain tt = TallTerrain.of(l.seed(), TerrainShapeConfig.tallTerrain());
        for (Object o : features) {
            if (o instanceof TallTerrain.Floater fl && tt.density(fl, x, y, z) > 0) return true;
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
        long h = mix(mix(l.seed() ^ 0x4F1BBCDCBFA53E0BL) + ci * 0x9E3779B97F4A7C15L + cj * 0xC2B2AE3D27D4EB4FL);
        double roll = unit(h);
        double pFloat = TerrainShapeConfig.stackedIslandChance(), pArch = TerrainShapeConfig.archChance();
        boolean floater = roll < pFloat, arch = !floater && roll < pFloat + pArch;
        if (!floater && !arch) return null;
        // thick land in the cell's interior, well clear of anything the mask keeps as it was
        int edge = 56, step = 16;
        List<int[]> spots = new ArrayList<>();
        int x0 = ci * cell, z0 = cj * cell;
        for (int x = x0 + edge; x <= x0 + cell - edge; x += step)
            for (int z = z0 + edge; z <= z0 + cell - edge; z += step)
                if (ClusterIslandsDensity.height(l, x, z) >= (floater ? 64 : 72)) spots.add(new int[] {x, z});
        if (spots.isEmpty()) return null;
        int[] at = spots.get((int) (unit(mix(h + 1)) * spots.size()));
        if (maskAt(l, ts, at[0], at[1]) < 0.85) return null;
        TallTerrain tt = TallTerrain.of(l.seed(), ts);
        if (floater) {
            double r = TerrainShapeConfig.stackedIslandMinRadius()
                    + (TerrainShapeConfig.stackedIslandMaxRadius() - TerrainShapeConfig.stackedIslandMinRadius()) * unit(mix(h + 2));
            double ang = unit(mix(h + 3)) * Math.PI * 2, off = r * 0.6 * unit(mix(h + 4));
            double fx = at[0] + Math.cos(ang) * off, fz = at[1] + Math.sin(ang) * off;
            double ground = groundTop(l, ts, tt, (int) fx, (int) fz);
            double gap = TerrainShapeConfig.stackedIslandMinGap() + (TerrainShapeConfig.stackedIslandMaxGap() - TerrainShapeConfig.stackedIslandMinGap()) * unit(mix(h + 5));
            double y = ground + gap + r * 0.95;
            if (y > 120) {
                r -= (y - 120) / 0.95;
                y = 120;
            }
            if (r < 7) return null;
            return new TallTerrain.Floater(fx, fz, y, r, mix(h + 6));
        }
        double ang = unit(mix(h + 3)) * Math.PI;
        double half = TerrainShapeConfig.archMinHalfSpan() + (TerrainShapeConfig.archMaxHalfSpan() - TerrainShapeConfig.archMinHalfSpan()) * unit(mix(h + 2));
        int ax = (int) Math.round(at[0] + Math.cos(ang) * half), az = (int) Math.round(at[1] + Math.sin(ang) * half);
        int bx = (int) Math.round(at[0] - Math.cos(ang) * half), bz = (int) Math.round(at[1] - Math.sin(ang) * half);
        if (ClusterIslandsDensity.height(l, ax, az) < 52 || ClusterIslandsDensity.height(l, bx, bz) < 52) return null;
        if (maskAt(l, ts, ax, az) < 0.85 || maskAt(l, ts, bx, bz) < 0.85) return null;
        double ta = groundTop(l, ts, tt, ax, az), tb = groundTop(l, ts, tt, bx, bz), tm = groundTop(l, ts, tt, at[0], at[1]);
        if (Math.abs(ta - tb) > 5) return null;
        double base = Math.min(ta, tb) - 1;
        double rise = Math.min(half * 1.15, Math.max(half * 0.7, TerrainShapeConfig.archMinRise()
                + (TerrainShapeConfig.archMaxRise() - TerrainShapeConfig.archMinRise()) * unit(mix(h + 5))));
        double thick = 4 + 2.5 * unit(mix(h + 6)), width = 4 + 3 * unit(mix(h + 7));
        rise = Math.min(rise, 121 - thick - base);
        if (rise < 10 || base + rise - thick / 2 < tm + 6) return null; // the span must stand clear of the ground under it
        return new TallTerrain.Arch(at[0], at[1], ang, half, base, rise, thick, width);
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
