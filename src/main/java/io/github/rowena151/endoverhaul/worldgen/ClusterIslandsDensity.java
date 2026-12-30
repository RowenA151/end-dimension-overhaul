package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Replaces vanilla's {@code minecraft:end_islands}: the End's 2D island field, driven by the cluster lattice.
 * Each cluster puts its Eyrie at 8 × its stronghold and a satellite island at 8 × each satellite; small debris
 * islands are dense inside a domain and sparse in the Wastes; each wild dragon's nest gets a small island of its own. There is no island at (0, 0).
 *
 * <p>Output uses vanilla's scale ((height - 8) / 128, height clamped to [-100, 80]) so the vanilla End noise
 * router, surface and biome thresholds work unchanged. Thread safe; reads only the immutable lattice and noise.
 */
public final class ClusterIslandsDensity implements DensityFunction.SimpleFunction {
    public static final ClusterIslandsDensity INSTANCE = new ClusterIslandsDensity(false);
    /** With the shores' wear and the ground's roll ({@link WornShoreDensity}), as {@link #height(ClusterLattice, int, int)}: for maths that asks where the rock really is. */
    public static final ClusterIslandsDensity WORN = new ClusterIslandsDensity(true);
    public static final MapCodec<ClusterIslandsDensity> MAP_CODEC = com.mojang.serialization.Codec.BOOL.optionalFieldOf("worn", false).xmap(w -> w ? WORN : INSTANCE, d -> d.worn);
    public static final KeyDispatchDataCodec<ClusterIslandsDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private static final double VOID = (-100.0 - 8.0) / 128.0;
    private static final ConcurrentHashMap<Long, SimplexNoise> NOISE = new ConcurrentHashMap<>();


    private final boolean worn;

    private ClusterIslandsDensity(boolean worn) {
        this.worn = worn;
    }

    static SimplexNoise noise(long seed) {
        LastNoise last = lastNoise;
        if (last != null && last.seed == seed) return last.noise;
        SimplexNoise n = makeNoise(seed);
        lastNoise = new LastNoise(seed, n);
        return n;
    }

    /** The last seed's noise (perf pass 2026-12-21: one volatile read per column instead of a boxed map look-up). */
    private record LastNoise(long seed, SimplexNoise noise) {}

    private static volatile LastNoise lastNoise;

    private static SimplexNoise makeNoise(long seed) {
        return NOISE.computeIfAbsent(seed, s -> {
            RandomSource r = new LegacyRandomSource(s ^ 0x3E5A1C0D9B7F2468L);
            return new SimplexNoise(r);
        });
    }

    @Override
    public double compute(FunctionContext ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return VOID;
        return ((worn ? height(l, ctx.blockX(), ctx.blockZ()) : raw(l, ctx.blockX(), ctx.blockZ(), null, true)) - 8.0) / 128.0;
    }

    /** Island height value at End block (x, z), in vanilla's units: positive is land, 80 is a full plateau. The worn, rolling land as it lies. */
    public static float height(ClusterLattice lattice, int x, int z) {
        return height(lattice, x, z, new double[1]);
    }

    /** The height the terrain's 8-block grid is made from, before its shores are worn and its ground rolls block by block. */
    static float raw(ClusterLattice lattice, int x, int z, double[] radius, boolean causeways) {
        return height(lattice, x, z, EndOverhaulConfig.eyrieRadius(), EndOverhaulConfig.satelliteIslandRadius(),
                EndOverhaulConfig.domainDebrisChance(), EndOverhaulConfig.wastesDebrisChance(),
                EndOverhaulConfig.smallDebrisShare(), EndOverhaulConfig.steppingStoneSpacing(), EndOverhaulConfig.wildIslandRadius(), radius, causeways);
    }

    /**
     * {@link #height(ClusterLattice, int, int)} without the First's causeways and the stone roads ({@link CausewayStones}): for ground checks
     * that must not take a small causeway stone for land (a Rift extra gate's far end).
     */
    public static float heightWithoutCauseways(ClusterLattice lattice, int x, int z) {
        double[] radius = new double[1];
        return WornShoreDensity.worn(lattice, x, z, raw(lattice, x, z, radius, false), radius[0]);
    }

    /** With the default small-debris share and stepping-stone spacing. */
    public static float height(ClusterLattice lattice, int x, int z, double eyrieR, double satR, double domainChance,
            double wastesChance) {
        return height(lattice, x, z, eyrieR, satR, domainChance, wastesChance, 0.6, 64);
    }

    /** {@link #height(ClusterLattice, int, int)} with explicit terrain numbers, for tests and previews. */
    public static float height(ClusterLattice lattice, int x, int z, double eyrieR, double satR, double domainChance,
            double wastesChance, double smallShare, double stoneSpacing) {
        return height(lattice, x, z, eyrieR, satR, domainChance, wastesChance, smallShare, stoneSpacing, satR * 0.6);
    }

    /** As above, with {@code wildR} the radius of the island under each wild dragon's nest. */
    public static float height(ClusterLattice lattice, int x, int z, double eyrieR, double satR, double domainChance,
            double wastesChance, double smallShare, double stoneSpacing, double wildR) {
        return height(lattice, x, z, eyrieR, satR, domainChance, wastesChance, smallShare, stoneSpacing, wildR, null, false);
    }

    /**
     * {@link #height(ClusterLattice, int, int)}, also putting into {@code radius[0]} the radius in blocks of the island
     * that gives (x, z) its height (V1-J: only islands big enough grow tall); 0 when no island reaches it.
     */
    public static float height(ClusterLattice lattice, int x, int z, double[] radius) {
        radius[0] = 0;
        return WornShoreDensity.worn(lattice, x, z, raw(lattice, x, z, radius, true), radius[0]);
    }

    private static float height(ClusterLattice lattice, int x, int z, double eyrieR, double satR, double domainChance,
            double wastesChance, double smallShare, double stoneSpacing, double wildR, double[] radius, boolean causeways) {
        double scale = lattice.settings().endScale();
        double owX = x / scale, owZ = z / scale;
        Cluster c = lattice.nearestCluster(owX, owZ);
        SimplexNoise n = noise(lattice.seed());

        double edge = 1 + 0.22 * n.getValue(x / 96.0, z / 96.0) + 0.08 * n.getValue(x / 23.0, z / 23.0);
        float f = -100f;
        double dx = x - c.centerX() * scale, dz = z - c.centerZ() * scale;
        double dEyrie = Math.sqrt(dx * dx + dz * dz);
        f = Math.max(f, island(dEyrie / edge, eyrieR));
        if (radius != null && f > -100f) radius[0] = eyrieR;

        for (Satellite s : c.satellites()) {
            double sx = x - s.x() * scale, sz = z - s.z() * scale;
            double d = Math.sqrt(sx * sx + sz * sz);
            if (d < satR * 2) f = biggest(f, island(d / edge, satR), satR, radius);
        }
        // A wild dragon's nest stands on an island of its own, out in the Wastes past the domain's edge.
        for (io.github.rowena151.endoverhaul.lattice.Domain w : c.wild()) {
            double wx = x - w.centerX() * scale, wz = z - w.centerZ() * scale;
            double d = Math.sqrt(wx * wx + wz * wz);
            if (d < wildR * 2) f = biggest(f, island(d / edge, wildR), wildR, radius);
        }
        if (f >= 80f) return f;

        // Stepping stones: a loose chain of small islands from the Eyrie out to each satellite, so the land between
        // them reads as an archipelago rather than open void.
        double ex = c.centerX() * scale, ez = c.centerZ() * scale;
        if (stoneSpacing > 0)
            for (Satellite s : c.satellites()) {
                f = biggest(f, steppingStones(lattice.seed(), x, z, ex, ez, s.x() * scale, s.z() * scale, eyrieR, satR, edge, stoneSpacing), STONE_R, radius);
                if (f >= 80f) return f;
            }

        boolean inDomain = c.inDomain(owX, owZ);
        // The builders' stone roads, from each arrival room to its dungeon: in a domain and out of it.
        if (causeways) {
            var roads = CausewayStones.roads(lattice);
            if (roads != null) {
                f = roads.height(x, z, edge, f, radius);
                if (f >= 80f) return f;
            }
        }
        // The First's causeways (w6 A): chains of small stones from well to well, only out in the Wastes.
        if (causeways && !inDomain) {
            io.github.rowena151.endoverhaul.lattice.WellCauseways cw = CausewayStones.of(lattice);
            if (cw != null) {
                f = cw.height(x, z, edge, f, radius);
                if (f >= 80f) return f;
            }
            f = wellIsland(lattice, x, z, edge, f, radius);
        }

        // Debris: vanilla's small-island shapes, scattered by a per-cell chance that is higher in a domain.
        double threshold = inDomain ? domainChance : wastesChance;
        double clearR = eyrieR + 96;
        int ux = Math.floorDiv(x, 8), uz = Math.floorDiv(z, 8);
        int i = Math.floorDiv(ux, 2), j = Math.floorDiv(uz, 2);
        int k = Math.floorMod(ux, 2), l = Math.floorMod(uz, 2);
        // +-15 cells: wide enough that even the biggest debris island, stretched by a ragged edge, has fallen to
        // -100 before the window ends (vanilla's +-12 assumed perfectly round islands)
        double dell = OpenLandConfig.reliefDepth(), widest = 8 * 100.0 / OpenLandConfig.reliefMinRadius(); // worked out where a big island wants it
        double dellFrom = OpenLandConfig.reliefFrom(), dellOver = OpenLandConfig.reliefOver();
        boolean dug = dell <= 0;
        double far = farthest(f, edge);
        DebrisTile[] tiles = debris(lattice.seed(), Math.max(domainChance, wastesChance)).round(i, j);
        for (int a = -15; a <= 15; a++) {
            long ci = i + a;
            int tx = Math.floorDiv(i + a, DebrisTile.SIDE) - Math.floorDiv(i - 15, DebrisTile.SIDE), row = Math.floorMod(i + a, DebrisTile.SIDE);
            for (int tz = 0; tz < 3; tz++) {
                DebrisTile tile = tiles[tx * 3 + tz];
                for (int n0 = tile.from[row]; n0 < tile.from[row + 1]; n0++) {
                    int b = tile.cj[n0] - j;
                    if (b < -15 || b > 15 || tile.chance[n0] >= threshold) continue;
                    long cj = tile.cj[n0];
                    float px = k - a * 2, pz = l - b * 2;
                    double away = px * px + pz * pz;
                    if (away * 81 > far) continue; // too far for the biggest there is (size 9)
                    double cx = ci * 16.0 - c.centerX() * scale, cz = cj * 16.0 - c.centerZ() * scale;
                    if (cx * cx + cz * cz < clearR * clearR) continue;
                    // the big share keeps vanilla's size spread (9-21: radius 38-89 blocks); the small share is radius 16-38
                    double roll = tile.roll[n0], big = 1 - smallShare;
                    float size = (float) (roll < big ? 9.0 + 12.0 * roll / big : 21.0 + 28.0 * (roll - big) / smallShare);
                    if (away * size * size > far) continue;
                    float h = Mth.clamp(100.0F - Mth.sqrt(px * px + pz * pz) / (float) edge * size, -100.0F, 80.0F); // ragged, not round
                    if (h > dellFrom && h > f && size <= widest && dell > 0) {
                        if (!dug) {
                            double s = OpenLandConfig.reliefScale();
                            dell *= Mth.clamp(0.5 + 0.5 * (0.8 * n.getValue(x / s + 71, z / s - 233) + 0.2 * n.getValue(x / s * 2.3 - 19, z / s * 2.3 + 83)), 0, 1);
                            dug = true;
                        }
                        h -= (float) (dell * Math.min(1, (h - dellFrom) / dellOver)); // from nothing at the shore
                    }
                    if (h > f) {
                        f = h;
                        far = farthest(f, edge);
                        if (radius != null) radius[0] = 8 * 100.0 / size; // vanilla's profile, in its 8-block units
                    }
                }
            }
        }
        return f;
    }

    /** The most (distance x size) squared can be for a debris island to still rise over {@code f}, with a hair to spare for rounding: most fall to this before a root or a noise is worked out for them. */
    private static double farthest(float f, double edge) {
        double d = (100.001 - f) * edge;
        return d * d * 1.0001;
    }

    /**
     * The island under each standing First well (Dec 23): full nearly to its ragged edge, not a cone, so there is land to
     * walk on round the well. It counts as a small one, whatever its size, so nothing tall is raised on it.
     */
    private static float wellIsland(ClusterLattice lattice, int x, int z, double edge, float f, double[] radius) {
        double r = io.github.rowena151.endoverhaul.config.MarginConfig.wellIslandRadius();
        if (r <= 0) return f;
        double bays = io.github.rowena151.endoverhaul.config.MarginConfig.wellIslandBays(), reach = r * 1.26 * (1.3 + bays); // the raggedest edge
        double d = FirstSites.nearest(lattice, x, z, reach);
        if (d > reach) return f;
        edge += bays * noise(lattice.seed()).getValue(x / 38.0 + 57, z / 38.0 - 141); // bays and capes
        d /= r * edge;
        if (d >= 1.26) return f; // where the slope reaches -100; cut off at the shore, the land's 8-block grid made it square
        return biggest(f, (float) Math.min(io.github.rowena151.endoverhaul.config.MarginConfig.wellIslandPeak(), 100 * (1 - d * d * d)), 12, radius);
    }

    /** The higher of two heights, noting the radius of the island when the new one wins. */
    private static float biggest(float f, float h, double r, double[] radius) {
        if (h <= f) return f;
        if (radius != null) radius[0] = r;
        return h;
    }

    /** Largest stepping-stone radius before the ragged edge stretches it. */
    private static final double STONE_R = 27;

    /**
     * Height from the stepping stones on the link from the Eyrie at (ex, ez) to a satellite at (sx, sz): one small
     * island (radius 7-27) about every {@code step} blocks, pushed off the line by up to 1.4 steps, one in five missing.
     */
    static float steppingStones(long seed, int x, int z, double ex, double ez, double sx, double sz, double eyrieR, double satR,
            double edge, double step) {
        final double STEP = step, STRAY = step * 1.4;
        final double reach = 2.6 * STONE_R + 0.25 * STEP; // past this from its line point a stone is at -100
        double lx = sx - ex, lz = sz - ez, len = Math.sqrt(lx * lx + lz * lz);
        if (len < eyrieR + satR + STEP) return -100f;
        double ux = lx / len, uz = lz / len;
        double px = x - ex, pz = z - ez;
        double along = px * ux + pz * uz, side = -px * uz + pz * ux;
        if (along < eyrieR + 24 - reach || along > len - satR - 24 + reach || Math.abs(side) > STRAY + reach) return -100f;
        long link = (long) Math.floor(sx) * 0x632BE59BD9B4E019L ^ (long) Math.floor(sz);
        float f = -100f;
        long k0 = Math.round(along / STEP);
        long w = (long) Math.ceil(reach / STEP);
        for (long k = k0 - w; k <= k0 + w; k++) {
            double t = k * STEP;
            if (t < eyrieR + 24 || t > len - satR - 24) continue;
            if (chance(seed ^ link, k, 0) < 0.2) continue; // a gap in the chain
            double off = (chance(seed ^ link, k, 1) * 2 - 1) * STRAY;
            double slide = (chance(seed ^ link, k, 2) - 0.5) * STEP * 0.5;
            double r = 7 + (STONE_R - 7) * chance(seed ^ link, k, 3) * chance(seed ^ link, k, 4);
            double da = along - (t + slide), ds = side - off;
            f = Math.max(f, island(Math.sqrt(da * da + ds * ds) / edge, r));
        }
        return f;
    }

    /**
     * The debris cells of one 16 x 16 square of them whose chance is under a cut, by row (ci), then cj: about one cell in
     * thirty holds an island, and looking for them among the 961 round every column asked for was the most expensive
     * thing the End's planners did (perf pass 2026-12-22).
     */
    private static final class DebrisTile {
        static final int SIDE = 16;
        /** Where each row's cells start in the arrays (and the last one's end). */
        final int[] from = new int[SIDE + 1];
        final int[] cj;
        final double[] chance, roll;

        DebrisTile(long seed, double cut, int ti, int tj) {
            int[] at = new int[SIDE * SIDE];
            double[] ch = new double[SIDE * SIDE], ro = new double[SIDE * SIDE];
            int n = 0;
            for (int r = 0; r < SIDE; r++) {
                from[r] = n;
                for (int q = 0; q < SIDE; q++) {
                    int ci = ti * SIDE + r, c = tj * SIDE + q;
                    double v = chance(seed, ci, c);
                    if (v >= cut) continue;
                    at[n] = c;
                    ch[n] = v;
                    ro[n++] = chance(seed + 1, ci, c);
                }
            }
            from[SIDE] = n;
            cj = java.util.Arrays.copyOf(at, n);
            chance = java.util.Arrays.copyOf(ch, n);
            roll = java.util.Arrays.copyOf(ro, n);
        }
    }

    /** The debris of a seed, every cell whose chance is under {@code cut}. */
    private static final class Debris {
        final long seed;
        final double cut;
        final io.github.rowena151.endoverhaul.terrain.CellCache<DebrisTile> tiles;
        private final ThreadLocal<Round> last = ThreadLocal.withInitial(Round::new);

        /** The last 3 x 3 tiles a thread asked for: a chunk's columns nearly all want the same. */
        private static final class Round {
            int ti, tj;
            DebrisTile[] tiles;
        }

        Debris(long seed, double cut) {
            this.seed = seed;
            this.cut = cut;
            tiles = new io.github.rowena151.endoverhaul.terrain.CellCache<>(32768, (ti, tj) -> new DebrisTile(seed, cut, ti, tj));
        }

        /** The 3 x 3 tiles that hold the cells within 15 of (i, j), by row, then column. */
        DebrisTile[] round(int i, int j) {
            int ti = Math.floorDiv(i - 15, DebrisTile.SIDE), tj = Math.floorDiv(j - 15, DebrisTile.SIDE);
            Round r = last.get();
            if (r.tiles == null || r.ti != ti || r.tj != tj) {
                DebrisTile[] t = new DebrisTile[9];
                for (int k = 0; k < 9; k++) t[k] = tiles.get(ti + k / 3, tj + k % 3);
                r.tiles = t;
                r.ti = ti;
                r.tj = tj;
            }
            return r.tiles;
        }
    }

    private record DebrisKey(long seed, double cut) {}

    private static final ConcurrentHashMap<DebrisKey, Debris> DEBRIS = new ConcurrentHashMap<>();
    private static volatile Debris lastDebris;

    private static Debris debris(long seed, double cut) {
        Debris d = lastDebris;
        if (d != null && d.seed == seed && d.cut == cut) return d;
        if (DEBRIS.size() > 8) DEBRIS.clear();
        lastDebris = d = DEBRIS.computeIfAbsent(new DebrisKey(seed, cut), k -> new Debris(seed, cut));
        return d;
    }

    /** A uniform value in [0, 1) per 16-block debris cell. */
    private static double chance(long seed, long ci, long cj) {
        long h = seed ^ 0x7F4A7C15D1B54A33L;
        h = mix(h + ci * 0x9E3779B97F4A7C15L);
        h = mix(h + cj * 0xC2B2AE3D27D4EB4FL);
        return (h >>> 11) * 0x1.0p-53;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** Vanilla main-island profile stretched to radius {@code r}: 80 plateau, zero at r, -100 beyond. */
    private static float island(double d, double r) {
        return (float) Mth.clamp(100.0 - d * 100.0 / r, -100.0, 80.0);
    }

    @Override
    public double minValue() {
        return VOID;
    }

    @Override
    public double maxValue() {
        return (80.0 - 8.0) / 128.0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
