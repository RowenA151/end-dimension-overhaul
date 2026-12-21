package io.github.rowena151.endoverhaul.terrain;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The deep layer (plan "Deep layer", Dec 21): floating Void Slate slabs between the islands' keels and the void-tear sea,
 * as pure shape maths. One slab may stand in each {@code cell}-block grid cell; a slab is a lens (flat top, thick in the
 * middle, thin at a wobbly rim). Some wide slabs have a Tearspout through a round hole, and one rare Great Spout per
 * {@code greatCell} region rises from the sea beside a big island's rim, the way back up.
 *
 * <p>Pure and thread safe: no Minecraft types, no level. What it needs of the world comes through a {@link Probe} that
 * reads only the immutable lattice (island height, the cover share for a spot). Per-cell results are cached in a
 * concurrent map, cleared when it grows large.
 */
public final class DeepLayer {
    /**
     * The layer's numbers (config section {@code deepLayer}).
     *
     * @param cell        grid that may hold one slab per cell, blocks
     * @param widthMin    narrowest slab, blocks across
     * @param topMin      lowest slab top, y
     * @param bottomMin   no slab reaches below this y
     * @param underTop    highest slab top under an island (its keel hangs above), y
     * @param islandF     island height value past which a spot counts as under an island (a keel may hang there)
     * @param spoutMinWidth slabs at least this wide may carry a Tearspout
     * @param greatCell   region that may hold one Great Spout, blocks
     * @param greatSearch blocks from a region's centre searched for an island rim to stand a Great Spout beside
     * @param rimWobble   how ragged a slab's rim is (share of its radius)
     */
    public record Settings(boolean enabled, int cell, int widthMin, int widthMax, double thickMin, double thickMax, double topMin, double topMax,
            double bottomMin, double underTop, double islandF, double spoutChance, int spoutMinWidth, int spoutRadius, int crownMin, int crownMax,
            int greatCell, double greatChance, int greatSearch, double rimWobble) {
        public static final Settings DEFAULT = new Settings(true, 64, 20, 60, 3, 8, -30, -15, -40, -36, 24, 0.35, 30, 2, 3, 4, 640, 0.5, 192, 0.18);
    }

    /** What the layer reads of the world: pure functions of the seed and position. */
    public interface Probe {
        /** The island height value at End block (x, z) (0 or less: open void). */
        double islandHeight(int x, int z);

        /** The share of cells holding a slab around End block (x, z). */
        double cover(int x, int z);
    }

    /** One slab: centre, radius, top y, thickness, rim phases; a spout's centre (or none). */
    public record Slab(double x, double z, double r, double top, double thick, double ph1, double ph2, boolean spout, int sx, int sz, int crown) {
        public boolean hasSpout() {
            return spout;
        }
    }

    private static final Slab NONE = new Slab(0, 0, 0, 0, 0, 0, 0, false, 0, 0, 0);
    private static final int[] NO_SPOT = new int[0];
    private static final long SLAB_SALT = 0x2D5B1E9C7A43F861L, GREAT_SALT = 0x51F0C3A9E7B2D615L;

    private final long seed;
    private final Settings s;
    private final Probe probe;
    private final ConcurrentHashMap<Long, Slab> slabs = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, int[]> greats = new ConcurrentHashMap<>();

    public DeepLayer(long seed, Settings s, Probe probe) {
        this.seed = seed;
        this.s = s;
        this.probe = probe;
    }

    public Settings settings() {
        return s;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    private static long key(int a, int b) {
        return ((long) a << 32) ^ (b & 0xFFFFFFFFL);
    }

    /** The slab of grid cell (cx, cz), or null when the cell holds none. */
    public Slab slab(int cx, int cz) {
        if (slabs.size() > 65536) slabs.clear();
        Slab sl = slabs.computeIfAbsent(key(cx, cz), k -> make(cx, cz));
        return sl == NONE ? null : sl;
    }

    private Slab make(int cx, int cz) {
        SplittableRandom r = new SplittableRandom(mix(seed ^ SLAB_SALT ^ mix(key(cx, cz))));
        double x = (cx + r.nextDouble()) * s.cell(), z = (cz + r.nextDouble()) * s.cell();
        double roll = r.nextDouble();
        double width = s.widthMin() + r.nextDouble() * Math.max(0, s.widthMax() - s.widthMin());
        double top = s.topMin() + r.nextDouble() * Math.max(0, s.topMax() - s.topMin());
        double thick = s.thickMin() + r.nextDouble() * Math.max(0, s.thickMax() - s.thickMin());
        double ph1 = r.nextDouble() * Math.PI * 2, ph2 = r.nextDouble() * Math.PI * 2;
        boolean spoutRoll = r.nextDouble() < s.spoutChance();
        int crown = s.crownMin() + r.nextInt(Math.max(1, s.crownMax() - s.crownMin() + 1));
        if (roll >= probe.cover((int) x, (int) z)) return NONE;
        double rad = width / 2;
        // Under an island (its keel may hang to keelFloor) the slab sits lower, keeping clear of the rock above.
        if (under(x, z, rad)) top = Math.min(top, s.underTop());
        thick = Math.min(thick, top - s.bottomMin());
        if (thick < 2) return NONE;
        boolean spout = spoutRoll && width >= s.spoutMinWidth();
        int sx = snap(x), sz = snap(z);
        return new Slab(x, z, rad, top, thick, ph1, ph2, spout, sx, sz, crown);
    }

    /** A spout centre kept 3 blocks inside its chunk, so the column (radius 2) never crosses a chunk edge. */
    static int snap(double v) {
        int b = (int) Math.floor(v);
        int local = Math.max(3, Math.min(12, b & 15));
        return (b & ~15) + local;
    }

    private boolean under(double x, double z, double rad) {
        if (probe.islandHeight((int) x, (int) z) > s.islandF()) return true;
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            if (probe.islandHeight((int) (x + Math.cos(a) * rad), (int) (z + Math.sin(a) * rad)) > s.islandF()) return true;
        }
        return false;
    }

    /** A column's slab rock: {@code out[0]} bottom y, {@code out[1]} top y (bottom above top: none). Holes for spouts are cut. */
    public void column(int x, int z, double[] out) {
        out[0] = 1e9;
        out[1] = -1e9;
        if (!s.enabled()) return;
        double rMax = s.widthMax() / 2.0 * (1 + s.rimWobble());
        int c0x = (int) Math.floor((x - rMax) / s.cell()), c1x = (int) Math.floor((x + rMax) / s.cell());
        int c0z = (int) Math.floor((z - rMax) / s.cell()), c1z = (int) Math.floor((z + rMax) / s.cell());
        double px = x + 0.5, pz = z + 0.5, hr = s.spoutRadius() + 0.5;
        // a spout's hole goes through every slab there, so an overlapping neighbour never plugs it
        for (int cx = c0x; cx <= c1x; cx++)
            for (int cz = c0z; cz <= c1z; cz++) {
                Slab sl = slab(cx, cz);
                if (sl == null || !sl.spout()) continue;
                double hx = px - (sl.sx() + 0.5), hz = pz - (sl.sz() + 0.5);
                if (hx * hx + hz * hz <= hr * hr) return;
            }
        for (int cx = c0x; cx <= c1x; cx++)
            for (int cz = c0z; cz <= c1z; cz++) {
                Slab sl = slab(cx, cz);
                if (sl == null) continue;
                double dx = px - sl.x(), dz = pz - sl.z(), d2 = dx * dx + dz * dz, outer = sl.r() * (1 + s.rimWobble());
                if (d2 >= outer * outer) continue;
                double t = Math.atan2(dz, dx);
                double rr = sl.r() * (1 + s.rimWobble() * (0.6 * Math.sin(3 * t + sl.ph1()) + 0.4 * Math.sin(5 * t + sl.ph2())));
                double d = Math.sqrt(d2) / rr;
                if (d >= 1) continue;
                double top = sl.top() - 1.5 * d * d;
                double bottom = Math.max(s.bottomMin(), sl.top() - Math.max(1, sl.thick() * Math.sqrt(1 - d * d)));
                if (top - bottom < 0.5) continue;
                out[0] = Math.min(out[0], bottom);
                out[1] = Math.max(out[1], top);
            }
        int[] g = great(Math.floorDiv(x, s.greatCell()), Math.floorDiv(z, s.greatCell()));
        if (g.length > 0) {
            double hx = px - (g[0] + 0.5), hz = pz - (g[1] + 0.5);
            if (hx * hx + hz * hz <= hr * hr) {
                out[0] = 1e9;
                out[1] = -1e9;
            }
        }
    }

    /** The density of the layer at a block given its column ({@link #column}): positive is rock. */
    public static double density(double[] col, int y) {
        if (col[1] < col[0]) return -1;
        double v = Math.min(col[1] - y, y + 1 - col[0]);
        return Math.max(-1, Math.min(1, v));
    }

    /**
     * The Great Spout of region (gx, gz) as {x, z} (a spot in open void beside a big island's rim, kept 3 blocks inside
     * its chunk), or an empty array when the region has none.
     */
    public int[] great(int gx, int gz) {
        if (s.greatChance() <= 0) return NO_SPOT;
        if (greats.size() > 16384) greats.clear();
        return greats.computeIfAbsent(key(gx, gz), k -> findGreat(gx, gz));
    }

    private int[] findGreat(int gx, int gz) {
        SplittableRandom r = new SplittableRandom(mix(seed ^ GREAT_SALT ^ mix(key(gx, gz))));
        if (r.nextDouble() >= s.greatChance()) return NO_SPOT;
        int cx = gx * s.greatCell() + s.greatCell() / 2, cz = gz * s.greatCell() + s.greatCell() / 2;
        int step = 16, n = s.greatSearch() / step;
        double a0 = r.nextDouble() * Math.PI * 2;
        for (int ring = 0; ring <= n; ring++) {
            int count = Math.max(1, ring * 6);
            for (int k = 0; k < count; k++) {
                double a = a0 + k * Math.PI * 2 / count;
                int x = snap(cx + Math.cos(a) * ring * step), z = snap(cz + Math.sin(a) * ring * step);
                if (Math.floorDiv(x, s.greatCell()) != gx || Math.floorDiv(z, s.greatCell()) != gz) continue;
                if (probe.islandHeight(x, z) > 0) continue;
                for (int d = 0; d < 8; d++) {
                    double b = d * Math.PI / 4;
                    if (probe.islandHeight((int) (x + Math.cos(b) * 10), (int) (z + Math.sin(b) * 10)) > s.islandF()) return new int[] {x, z};
                }
            }
        }
        return NO_SPOT;
    }

    /** The slabs with a spout whose centre lies in chunk (chunkX, chunkZ). */
    public List<Slab> spoutsIn(int chunkX, int chunkZ) {
        List<Slab> out = new ArrayList<>();
        int x0 = chunkX << 4, z0 = chunkZ << 4;
        int c0x = Math.floorDiv(x0 - s.cell(), s.cell()), c1x = Math.floorDiv(x0 + 16 + s.cell(), s.cell());
        int c0z = Math.floorDiv(z0 - s.cell(), s.cell()), c1z = Math.floorDiv(z0 + 16 + s.cell(), s.cell());
        for (int cx = c0x; cx <= c1x; cx++)
            for (int cz = c0z; cz <= c1z; cz++) {
                Slab sl = slab(cx, cz);
                if (sl != null && sl.spout() && (sl.sx() >> 4) == chunkX && (sl.sz() >> 4) == chunkZ) out.add(sl);
            }
        return out;
    }

    /** The Great Spout whose centre lies in chunk (chunkX, chunkZ) as {x, z}, or an empty array. */
    public int[] greatIn(int chunkX, int chunkZ) {
        int[] g = great(Math.floorDiv(chunkX << 4, s.greatCell()), Math.floorDiv(chunkZ << 4, s.greatCell()));
        return g.length > 0 && (g[0] >> 4) == chunkX && (g[1] >> 4) == chunkZ ? g : NO_SPOT;
    }
}
