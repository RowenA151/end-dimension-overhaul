package io.github.rowena151.endoverhaul.terrain;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The deep layer (plan "Deep layer", Dec 21; reshaped Dec 21 after Rowen's "too flat and basic") as pure shape maths:
 * the rock between the islands' keels and the void-tear sea.
 *
 * <ul>
 * <li><b>Shoals</b>: one may stand in each {@code cell}-block grid cell. A shoal is two to four overlapping lobes, each
 * with its own top, so the top steps in terraces and rolls with a low noise; under it hangs an inverted mountain (a
 * keel under every lobe, deepest under its middle) with drip spikes reaching for the sea. A few are great shoals,
 * {@code greatShoalScale} times the size.</li>
 * <li><b>Sea stacks</b>: Void Slate columns rising out of the tear sea, tapering, with bulging ledges and a broken top.
 * Under a shoal most become <b>tethers</b> that flare into its keel, as if the shoal grew on them. Two free ones near each
 * other may still be joined by an <b>arch</b>.</li>
 * <li><b>Shards</b>: small spinning-top rocks floating higher, between the shoals and the islands' keels.</li>
 * <li><b>Spans</b>: a slim, sagging bridge of rock from one shoal's rim to a near one's. Most are broken in the middle,
 * with a few pieces still hanging in the gap: a way across on foot for whoever jumps.</li>
 * <li><b>Hollows</b>: a shoal deep enough may hold a chamber in its middle, with a cleft that runs down into it from the
 * shoal's top, open to the sky at first and then a tunnel.</li>
 * <li><b>Spouts</b>: some wide shoals have a Tearspout through a round hole; one rare Great Spout per {@code greatCell}
 * region rises from the sea beside a big island's rim, the way back up. Nothing stands in a spout's column.</li>
 * </ul>
 *
 * <p>Pure and thread safe: no Minecraft types, no level. What it needs of the world comes through a {@link Probe} that
 * reads only the immutable lattice (island height, the cover share for a spot). Per-cell results are cached in
 * concurrent maps, cleared when they grow large; the noises are immutable.
 */
public final class DeepLayer {
    /**
     * The layer's base numbers (config section {@code deepLayer}).
     *
     * @param cell        grid that may hold one shoal per cell, blocks
     * @param widthMin    narrowest shoal body, blocks across (its lobes reach further)
     * @param topMin      lowest shoal top, y
     * @param bottomMin   no shoal reaches below this y (its keel's drips stop here)
     * @param underTop    highest shoal top under an island (its keel hangs above), y
     * @param islandF     island height value past which a spot counts as under an island (a keel may hang there)
     * @param spoutMinWidth shoals at least this wide may carry a Tearspout
     * @param greatCell   region that may hold one Great Spout, blocks
     * @param greatSearch blocks from a region's centre searched for an island rim to stand a Great Spout beside
     * @param rimWobble   how ragged a lobe's rim is (share of its radius)
     */
    public record Settings(boolean enabled, int cell, int widthMin, int widthMax, double thickMin, double thickMax, double topMin, double topMax,
            double bottomMin, double underTop, double islandF, double spoutChance, int spoutMinWidth, int spoutRadius, int crownMin, int crownMax,
            int greatCell, double greatChance, int greatSearch, double rimWobble) {
        public static final Settings DEFAULT = new Settings(true, 64, 20, 60, 3, 7, -30, -14, -50, -36, 24, 0.35, 30, 2, 3, 4, 640, 0.5, 192, 0.18);
    }

    /**
     * The layer's forms (config section {@code deepLayer.forms}).
     *
     * @param lobesMin        fewest lobes a shoal has (the body counts as one)
     * @param lobesMax        most lobes
     * @param lobeSpread      how far a lobe's centre may stand from the body's, share of the body's radius
     * @param lobeStep        greatest height a lobe's top steps down from the body's (up by half of it), blocks
     * @param topNoise        how much a shoal's top rolls, blocks either way
     * @param topNoiseScale   size of the top's rolls, blocks
     * @param tiltMax         steepest a shoal's top leans, blocks up per block across
     * @param keelMin         least depth of the inverted mountain under a shoal's middle, blocks below its body
     * @param keelMax         greatest such depth
     * @param dripLength      longest drip spike under a keel, blocks
     * @param dripShare       share of a keel's underside carrying drip spikes (0: none)
     * @param greatShoalChance chance a shoal is a great shoal
     * @param greatShoalScale how much bigger a great shoal is (width, thickness and keel)
     * @param stackCell       grid that may hold one sea stack per cell, blocks
     * @param stackChance     chance a stack cell holds one
     * @param stackRadiusMin  least radius of a stack at the sea
     * @param stackRadiusMax  greatest radius
     * @param stackTopMin     lowest top of a free stack, y
     * @param stackTopMax     highest top of a free stack, y
     * @param tetherChance    chance a stack under a shoal rises into it as a tether
     * @param shardChance     chance a shoal cell also holds a shard
     * @param shardRadiusMin  smallest shard radius
     * @param shardRadiusMax  greatest shard radius
     * @param shardTopMin     lowest shard top, y
     * @param shardTopMax     highest shard top, y
     * @param seaLevel        the tear sea's surface, y (stacks rise from it)
     * @param stackGap        how far a free stack under a shoal stops short of its underside, blocks
     * @param tetherBody      least depth of shoal over a stack for it to become a tether, blocks
     * @param tetherRoot      how far a tether climbs into its shoal's underside, blocks
     * @param tetherFlare     how wide a tether flares into its shoal, as a share of its radius
     * @param stackUnderClear how far a stack under an island stays below the shoals' cap there, blocks
     * @param shardClear      how far a shard floats clear above any shoal under it, blocks
     * @param spanChance      chance two shoals near enough to each other are joined by a span
     * @param spanGapMin      least gap between two shoals' rims for a span, blocks
     * @param spanGapMax      greatest such gap
     * @param spanSlope       steepest a span may climb from one rim to the other, blocks up per block across
     * @param spanWidth       half the width of a span at its roots, blocks (it is about half that in the middle)
     * @param spanThick       depth of a span at its roots, blocks
     * @param spanSag         how far a span sags in the middle, share of its length
     * @param spanBroken      chance a span is broken in the middle
     * @param spanBreakMax    widest break, share of the span's length
     * @param hollowChance    chance a shoal deep enough for one holds a hollow
     * @param hollowHeightMin least height of a hollow's chamber, blocks (a shoal with less room holds none)
     * @param hollowHeightMax greatest such height
     * @param hollowSlope     how steeply the cleft climbs out of the chamber, blocks up per block across
     * @param archChance      chance two free sea stacks near enough to each other are joined by an arch
     * @param archMost        farthest such a pair may stand apart, blocks
     * @param archRise        how high an arch climbs over its stacks' tops, share of its length
     * @param ceilingSoftness depth over which a shoal's top eases into its cap (0: cut flat), blocks
     */
    public record Forms(int lobesMin, int lobesMax, double lobeSpread, double lobeStep, double topNoise, double topNoiseScale, double tiltMax, double keelMin, double keelMax,
            double dripLength, double dripShare, double greatShoalChance, double greatShoalScale, int stackCell, double stackChance, double stackRadiusMin,
            double stackRadiusMax, double stackTopMin, double stackTopMax, double tetherChance, double shardChance, double shardRadiusMin,
            double shardRadiusMax, double shardTopMin, double shardTopMax, int seaLevel, double stackGap, double tetherBody, double tetherRoot,
            double tetherFlare, double stackUnderClear, double shardClear, double spanChance, double spanGapMin, double spanGapMax,
            double spanSlope, double spanWidth, double spanThick, double spanSag, double spanBroken, double spanBreakMax, double hollowChance,
            double hollowHeightMin, double hollowHeightMax, double hollowSlope,
            double archChance, double archMost, double archRise, double ceilingSoftness) {
        public static final Forms DEFAULT = new Forms(3, 5, 1.0, 4, 2.2, 14, 0.2, 5, 15, 7, 0.14, 0.12, 1.6, 48, 0.32, 3.5, 7.5, -46, -26, 0.7, 0.4, 3, 8,
                -24, -14, -56, 5, 6, 2, 1.6, 4, 6, 0.9, 6, 60, 0.4, 3.4, 5, 0.04, 0.75, 0.4, 0.9, 4, 9, 0.7, 0.45, 52, 0.16, 5);
    }

    /** What the layer reads of the world: pure functions of the seed and position. */
    public interface Probe {
        /** The island height value at End block (x, z) (0 or less: open void). */
        double islandHeight(int x, int z);

        /** The share of cells holding a shoal around End block (x, z). */
        double cover(int x, int z);

        /** The highest a shoal's top may stand under an island within {@code r} of End block (x, z); {@code fallback} is the deepest keel's. */
        default double underTop(int x, int z, double r, double fallback) {
            return fallback;
        }

        /** Whether rock within {@code r} of End block (x, z) would crowd something else down there (a Deep Breach's Throat and landing). */
        default boolean keepOut(int x, int z, double r) {
            return false;
        }

        /** Whether a Deep Breach or its Reliquary comes within {@code r} of End block (x, z): no great spout rises there. */
        default boolean breach(int x, int z, double r) {
            return false;
        }
    }

    /**
     * One shoal: its body's centre, radius, top y, thickness and keel depth, rim phases, its lobes (centre offsets, radii
     * and top steps; lobe 0 is the body), the highest its top may stand, a spout's centre (or none).
     */
    public record Slab(double x, double z, double r, double top, double thick, double keel, double ph1, double ph2, double[] lx, double[] lz, double[] lr,
            double[] lt, double tx, double tz, double ceiling, boolean great, boolean spout, int sx, int sz, int crown) {
        public boolean hasSpout() {
            return spout;
        }

        public int lobes() {
            return lx.length;
        }
    }

    /** A small floating rock: centre, radius, top, body thickness, the point under it, a rim phase. */
    public record Shard(double x, double z, double r, double top, double thick, double point, double ph) {}

    /** A sea stack: its axis, radius at the sea, top y, whether it is a tether into a shoal, two phases. */
    public record Stack(double x, double z, double r, double top, boolean tether, double ph1, double ph2) {}

    /**
     * A bridge of rock between two shoals: where it starts (inside the first rim) and its direction, its length, its top at
     * both ends, the sag in the middle, how far it bows sideways, where it is broken (from, to; blocks along it, equal:
     * whole), and a salt for its raggedness.
     */
    public record Span(double x, double z, double dx, double dz, double len, double top0, double top1, double sag, double bow, double from, double to, long salt) {
        public boolean broken() {
            return to > from;
        }

        /** The height of its way {@code s} blocks along it. */
        public double top(double s) {
            double u = way(s);
            return top0 + (top1 - top0) * u - 4 * sag * u * (1 - u);
        }

        /** How steeply its way climbs there, blocks up per block along. */
        double slope(double s) {
            double u = way(s);
            return u <= 0 || u >= 1 ? 0 : (top1 - top0 + 4 * sag * (2 * u - 1)) / (len - 2 * LANDING);
        }

        /** The steepest its way climbs across the break: the slope runs evenly from one end to the other, so at one of them. */
        double steepest() {
            double in = LANDING + 1e-3;
            return Math.max(Math.abs(slope(Math.max(in, Math.min(len - in, from)))), Math.abs(slope(Math.max(in, Math.min(len - in, to)))));
        }

        /** The share of the climb done there: it lies level on both rims, so it meets their coasts without a step. */
        private double way(double s) {
            return Math.max(0, Math.min(1, (s - LANDING) / Math.max(1, len - 2 * LANDING)));
        }

        /** How far its middle line stands off the straight line there. */
        public double side(double s) {
            return bow * Math.sin(Math.PI * Math.max(0, Math.min(1, s / len)));
        }

        /** The block column of its middle line there, as {x, z}. */
        public double[] at(double s) {
            double a = side(s);
            return new double[] {x + dx * s - dz * a, z + dz * s + dx * a};
        }

        /** How many pieces still hang in the break: near enough to each other to jump. */
        public int pieces() {
            if (!broken()) return 0;
            // on a slope they hang closer, so no jump climbs more than one block
            double steep = steepest(), step = steep > 0 ? Math.min(PIECE_STEP, PIECE_RISE / steep) : PIECE_STEP;
            return Math.max(0, (int) Math.ceil((to - from) / step) - 1);
        }

        /** Piece {@code i} as {along, across (from the straight line), top, radius}. */
        public double[] piece(int i) {
            double s = from + (to - from) * (i + 1) / (pieces() + 1);
            long h = mix(salt + 31L * (i + 1));
            double a = (h & 0xFFFF) / 65535.0, b = (h >>> 16 & 0xFFFF) / 65535.0, c = (h >>> 32 & 0xFFFF) / 65535.0;
            return new double[] {s, side(s) + (a - 0.5) * 1.6, top(s) + (b - 0.5) * 0.3, 1.6 + 0.6 * c};
        }
    }

    /** A chamber in a shoal: its middle, radius, floor y and height; and the way (dx, dz) its cleft climbs out, {@code out} blocks from the middle to the top. */
    public record Hollow(double x, double z, double r, double floor, double height, double dx, double dz, double out) {}

    /** Pieces in a break hang at most this far apart, middle to middle, blocks. */
    private static final double PIECE_STEP = 4.5;
    /** The most the way climbs from one piece to the next, blocks. */
    private static final double PIECE_RISE = 0.8;
    /** A span only breaks where its way is no steeper than this. */
    private static final double BREAK_SLOPE = 0.25;

    /**
     * One column of the layer: up to {@link #SPANS} rock spans (shoals and shards; {@code lo} bottom y, {@code hi} top y),
     * and the nearest stack with this column's wobbled distance from its axis.
     */
    public static final class Column {
        public static final int SPANS = 4;
        public final double[] lo = new double[SPANS], hi = new double[SPANS];
        public int n;
        public Stack stack;
        public double stackD, stackTop;
        /** Whether the stack may flare here (a tether flares only into rock over this column). */
        public boolean flare;

        public void clear() {
            n = 0;
            stack = null;
            flare = false;
        }

        /** Adds a span, joining it to one it touches (or, with no slot left, to the nearest). */
        void add(double a, double b) {
            if (b - a < 0.5) return;
            for (int i = 0; i < n; i++)
                if (a <= hi[i] + 1 && b >= lo[i] - 1) {
                    lo[i] = Math.min(lo[i], a);
                    hi[i] = Math.max(hi[i], b);
                    merge(i);
                    return;
                }
            if (n < SPANS) {
                lo[n] = a;
                hi[n] = b;
                n++;
                return;
            }
            int best = 0;
            double bd = Double.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                double d = Math.max(a - hi[i], lo[i] - b);
                if (d < bd) {
                    bd = d;
                    best = i;
                }
            }
            lo[best] = Math.min(lo[best], a);
            hi[best] = Math.max(hi[best], b);
            merge(best);
        }

        private void merge(int i) {
            for (int j = 0; j < n; j++) {
                if (j == i || lo[i] > hi[j] + 1 || hi[i] < lo[j] - 1) continue;
                lo[i] = Math.min(lo[i], lo[j]);
                hi[i] = Math.max(hi[i], hi[j]);
                lo[j] = lo[n - 1];
                hi[j] = hi[n - 1];
                n--;
                if (i == n) i = j;
                j = -1;
            }
        }

        /** The lowest bottom and highest top of all spans: {@code out[0]}, {@code out[1]} (bottom above top: none). */
        public void hull(double[] out) {
            out[0] = 1e9;
            out[1] = -1e9;
            for (int i = 0; i < n; i++) {
                out[0] = Math.min(out[0], lo[i]);
                out[1] = Math.max(out[1], hi[i]);
            }
        }

        /** The top of the highest span, or NaN. */
        public double top() {
            double t = Double.NaN;
            for (int i = 0; i < n; i++) if (Double.isNaN(t) || hi[i] > t) t = hi[i];
            return t;
        }
    }

    private static final Slab NONE = new Slab(0, 0, 0, 0, 0, 0, 0, 0, new double[0], new double[0], new double[0], new double[0], 0, 0, 0, false, false, 0, 0, 0);
    private static final Shard NO_SHARD = new Shard(0, 0, 0, 0, 0, 0, 0);
    private static final Stack NO_STACK = new Stack(0, 0, 0, 0, false, 0, 0);
    private static final Hollow NO_HOLLOW = new Hollow(0, 0, 0, 0, 0, 0, 0, 0);
    private static final Span[] NO_SPANS = new Span[0];
    private static final int[] NO_SPOT = new int[0];
    private static final long SLAB_SALT = 0x2D5B1E9C7A43F861L, GREAT_SALT = 0x51F0C3A9E7B2D615L, SHARD_SALT = 0x6A09E667F3BCC909L,
            STACK_SALT = 0x3C6EF372FE94F82BL, SPAN_SALT = 0x1B873593CC9E2D51L, HOLLOW_SALT = 0x4CF5AD432745937FL, ARCH_SALT = 0x7FEDCB1A2C4D5E63L;

    private final long seed;
    private final Settings s;
    private final Forms f;
    private final Probe probe;
    private final Simplex topNoise, keelNoise, dripNoise;
    private final double reach;
    private final CellCache<Slab> slabs = new CellCache<>(65536, this::make);
    private final CellCache<Shard> shards = new CellCache<>(65536, this::makeShard);
    private final CellCache<Stack> stacks = new CellCache<>(65536, this::makeStack);
    /** The spans a cell's shoal starts, and the spans that pass over a cell. */
    private final CellCache<Span[]> spans = new CellCache<>(65536, this::makeSpans), over = new CellCache<>(65536, this::spansOver);
    private final CellCache<Hollow> hollows = new CellCache<>(65536, this::makeHollow);
    /** The arches a stack cell's sea stack starts. */
    private final CellCache<Span[]> arches = new CellCache<>(65536, this::makeArches);
    private final CellCache<int[]> greats = new CellCache<>(16384, this::findGreat);

    public DeepLayer(long seed, Settings s, Probe probe) {
        this(seed, s, Forms.DEFAULT, probe);
    }

    public DeepLayer(long seed, Settings s, Forms f, Probe probe) {
        this.seed = seed;
        this.s = s;
        this.f = f;
        this.probe = probe;
        this.topNoise = new Simplex(seed ^ 0x1F83D9ABFB41BD6BL);
        this.keelNoise = new Simplex(seed ^ 0x5BE0CD19137E2179L);
        this.dripNoise = new Simplex(seed ^ 0x2B3C4D5E6F708192L);
        double body = s.widthMax() / 2.0 * Math.max(1, f.greatShoalScale());
        this.reach = body * Math.max(1 + s.rimWobble(), f.lobeSpread() + 0.85 * (1 + s.rimWobble())) + 1;
    }

    public Settings settings() {
        return s;
    }

    public Forms forms() {
        return f;
    }

    /** The highest y any rock of the layer reaches. */
    public double ceiling() {
        double arch = f.archChance() > 0 ? f.stackTopMax() - 3 + f.archRise() * f.archMost() : f.stackTopMax();
        return Math.max(Math.max(s.topMax(), f.shardTopMax()), Math.max(f.stackTopMax(), arch)) + 1;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    private static long key(int a, int b) {
        return ((long) a << 32) ^ (b & 0xFFFFFFFFL);
    }

    // ---- shoals ----

    /** The shoal of grid cell (cx, cz), or null when the cell holds none. */
    public Slab slab(int cx, int cz) {
        Slab sl = slabs.get(cx, cz);
        return sl == NONE ? null : sl;
    }

    private Slab make(int cx, int cz) {
        SplittableRandom r = new SplittableRandom(mix(seed ^ SLAB_SALT ^ mix(key(cx, cz))));
        double x = (cx + r.nextDouble()) * s.cell(), z = (cz + r.nextDouble()) * s.cell();
        double roll = r.nextDouble();
        double width = s.widthMin() + r.nextDouble() * Math.max(0, s.widthMax() - s.widthMin());
        double top = s.topMin() + r.nextDouble() * Math.max(0, s.topMax() - s.topMin());
        double thick = s.thickMin() + r.nextDouble() * Math.max(0, s.thickMax() - s.thickMin());
        double keel = f.keelMin() + r.nextDouble() * Math.max(0, f.keelMax() - f.keelMin());
        double ph1 = r.nextDouble() * Math.PI * 2, ph2 = r.nextDouble() * Math.PI * 2;
        boolean spoutRoll = r.nextDouble() < s.spoutChance();
        int crown = s.crownMin() + r.nextInt(Math.max(1, s.crownMax() - s.crownMin() + 1));
        boolean great = r.nextDouble() < f.greatShoalChance();
        double tilt = f.tiltMax() * Math.pow(r.nextDouble(), 0.7), ta = r.nextDouble() * Math.PI * 2;
        int lobes = f.lobesMin() + r.nextInt(Math.max(1, f.lobesMax() - f.lobesMin() + 1));
        double[] lx = new double[Math.max(1, lobes)], lz = new double[lx.length], lr = new double[lx.length], lt = new double[lx.length];
        double a0 = r.nextDouble() * Math.PI * 2;
        // lobes string out along an axis, both ways, so a shoal is long and ragged rather than round
        for (int i = 1; i < lx.length; i++) {
            double a = a0 + ((i & 1) == 0 ? Math.PI : 0) + (r.nextDouble() - 0.5) * 1.3;
            double d = (0.4 + 0.6 * r.nextDouble()) * f.lobeSpread() * (i > 2 ? 0.75 : 1);
            lx[i] = Math.cos(a) * d;
            lz[i] = Math.sin(a) * d;
            lr[i] = 0.5 + 0.35 * r.nextDouble();
            lt[i] = -f.lobeStep() + r.nextDouble() * f.lobeStep() * 1.5;
        }
        lr[0] = 1;
        if (roll >= probe.cover((int) x, (int) z)) return NONE;
        if (probe.keepOut((int) x, (int) z, width / 2 * (great ? f.greatShoalScale() : 1) * (f.lobeSpread() + 0.85) * (1 + s.rimWobble()))) return NONE;
        if (great) {
            width *= f.greatShoalScale();
            thick *= f.greatShoalScale();
            keel *= f.greatShoalScale();
        }
        double rad = width / 2;
        double ceiling = s.topMax();
        // Under an island (its keel may hang to keelFloor) the shoal sits lower, keeping clear of the rock above.
        if (under(x, z, rad * (f.lobeSpread() + 0.85))) {
            ceiling = Math.min(s.topMax(), probe.underTop((int) x, (int) z, rad * (f.lobeSpread() + 0.85), s.underTop()));
            top = Math.min(top, ceiling);
        }
        if (top - s.bottomMin() < 3) return NONE;
        thick = Math.min(thick, top - s.bottomMin());
        for (int i = 0; i < lx.length; i++) {
            lx[i] *= rad;
            lz[i] *= rad;
            lr[i] *= rad;
        }
        boolean spout = spoutRoll && width >= s.spoutMinWidth();
        int sx = snap(x), sz = snap(z);
        // a lean never lifts the far side far past the cap, where it would only be eased flat
        double reachOut = rad * (f.lobeSpread() + 0.85), room = Math.max(2, ceiling - top + f.ceilingSoftness());
        if (tilt * reachOut > room) tilt = room / reachOut;
        return new Slab(x, z, rad, top, thick, keel, ph1, ph2, lx, lz, lr, lt, Math.cos(ta) * tilt, Math.sin(ta) * tilt, ceiling, great, spout, sx, sz, crown);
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
            if (probe.islandHeight((int) (x + Math.cos(a) * rad * 0.5), (int) (z + Math.sin(a) * rad * 0.5)) > s.islandF()) return true;
        }
        return false;
    }

    /** Adds shoal {@code sl}'s rock at block column (px, pz) (block centre) to {@code col}, less the hollow {@code h} in it (null: none). */
    private void shoal(Slab sl, Hollow h, double px, double pz, Column col) {
        double[] v = new double[2];
        if (!rock(sl, px, pz, v)) return;
        double from = Double.NaN, to = 0;
        if (h != null) {
            double ox = px - h.x(), oz = pz - h.z(), d = Math.hypot(ox, oz), q = ox * h.dx() + oz * h.dz(), w = Math.abs(oz * h.dx() - ox * h.dz());
            double rough = keelNoise.noise(px / 6.0 + 200, pz / 6.0 - 200);
            double e = d / (h.r() * (1 + (HOLLOW_ROUGH - 1) * rough));
            if (e < 1) {
                from = h.floor() + 1.5 * e * e * e + 0.5 * rough;
                to = Math.min(v[1] - ROOF, h.floor() + h.height() * Math.sqrt(1 - e * e));
            }
            if (q > 0 && q < h.out() + 3 && w < CLEFT * (1 + 0.25 * rough)) {
                double way = cleft(h, q);
                // the ramp reaches into the chamber: no ledge at its wall
                from = Double.isNaN(from) ? way : Math.max(from, way);
                // over the chamber's middle the roof stays whole; past it, with too little rock left over the cleft, it lies open to the sky
                if (d >= h.r() * CLEFT_FROM) {
                    to = Math.max(to == 0 ? -1e9 : to, way + CLEFT_HIGH);
                    if (to > v[1] - ROOF) to = v[1] + 1;
                }
            }
        }
        if (Double.isNaN(from)) {
            col.add(v[0], v[1]);
            return;
        }
        from = Math.max(from, v[0] + FLOOR);
        if (to - from < 2 && to < v[1] || from >= v[1]) {
            col.add(v[0], v[1]);
            return;
        }
        col.add(v[0], from);
        if (to < v[1]) col.add(to, v[1]);
    }

    /** Least rock left over and under a hollow, half the width of its cleft and the headroom in it, blocks. */
    private static final double ROOF = 2.5, FLOOR = 2.5, CLEFT = 2.4, CLEFT_HIGH = 4.5;

    /** How far a hollow's wall may bulge past its radius, and the least share of its shoal's radius it may have. */
    private static final double HOLLOW_ROUGH = 1.16, HOLLOW_LEAST = 0.2;

    /** Where a cleft begins to climb, share of its chamber's radius. */
    private static final double CLEFT_FROM = 0.6;

    /** The height of the cleft's floor {@code q} blocks from the hollow's middle. */
    private double cleft(Hollow h, double q) {
        return h.floor() + Math.max(0, q - h.r() * CLEFT_FROM) * f.hollowSlope();
    }

    /** The hollow in the shoal of grid cell (cx, cz), or null. */
    public Hollow hollow(int cx, int cz) {
        Hollow h = hollows.get(cx, cz);
        return h == NO_HOLLOW ? null : h;
    }

    private Hollow makeHollow(int cx, int cz) {
        Slab sl = slab(cx, cz);
        if (sl == null || sl.spout()) return NO_HOLLOW;
        SplittableRandom r = new SplittableRandom(mix(seed ^ HOLLOW_SALT ^ mix(key(cx, cz))));
        if (r.nextDouble() >= f.hollowChance()) return NO_HOLLOW;
        double a0 = r.nextDouble() * Math.PI * 2, wide = 0.36 + 0.1 * r.nextDouble();
        double[] v = new double[2];
        // the roomiest the rock round it allows: its wall never opens on the void under a neighbouring drip
        Hollow best = NO_HOLLOW;
        for (double share = wide; share >= HOLLOW_LEAST; share -= 0.04) {
            Hollow h = hollowOf(sl, sl.r() * share, a0);
            if (h != null && h.height() * h.r() > best.height() * best.r()) best = h;
        }
        return best;
    }

    /** A hollow of radius {@code rad} in the middle of a shoal, its cleft looked for from bearing {@code a0} on; null where the rock is too thin. */
    private Hollow hollowOf(Slab sl, double rad, double a0) {
        double[] v = new double[2];
        double low = -1e9, high = 1e9, far = rad * HOLLOW_ROUGH + 2;
        for (int x = (int) Math.floor(sl.x() - far); x <= sl.x() + far; x++)
            for (int z = (int) Math.floor(sl.z() - far); z <= sl.z() + far; z++) {
                double d = Math.hypot(x + 0.5 - sl.x(), z + 0.5 - sl.z());
                if (d > far) continue;
                if (!rock(sl, x + 0.5, z + 0.5, v)) return null;
                low = Math.max(low, v[0]);
                if (d < rad * 0.4) high = Math.min(high, v[1]);
            }
        if (high == 1e9) return null; // too small a shoal for any
        double height = Math.min(f.hollowHeightMax(), high - low - ROOF - FLOOR);
        if (height < f.hollowHeightMin()) return null;
        // as high in the rock as its roof lets it, so the cleft is short
        double floor = Math.ceil(Math.max(high - ROOF - height - 0.5, low + FLOOR - 0.5));
        ways:
        for (int k = 0; k < 12; k++) {
            double a = a0 + k * Math.PI / 6, dx = Math.cos(a), dz = Math.sin(a);
            Hollow h = new Hollow(sl.x(), sl.z(), rad, floor, height, dx, dz, 0);
            for (double q = rad * CLEFT_FROM; q < sl.r() * 2; q++) {
                double way = cleft(h, q);
                // its whole width lies in rock with a floor under it until it comes out on top
                boolean out = true;
                for (int side = -1; side <= 1; side++) {
                    if (!rock(sl, h.x() + dx * q - dz * side * 3, h.z() + dz * q + dx * side * 3, v) || v[0] > way - FLOOR) continue ways;
                    out &= v[1] <= way + 0.5;
                }
                if (out) return new Hollow(sl.x(), sl.z(), rad, floor, height, dx, dz, q);
            }
        }
        return null;
    }

    /** How far inside a hollow or its cleft the open block (x, y, z) lies: 1 in the middle, 0 at the chamber's wall or outside. */
    public double inHollow(int x, double y, int z) {
        int c0x = (int) Math.floor((x - reach) / s.cell()), c1x = (int) Math.floor((x + reach) / s.cell());
        int c0z = (int) Math.floor((z - reach) / s.cell()), c1z = (int) Math.floor((z + reach) / s.cell());
        double best = 0;
        for (int cx = c0x; cx <= c1x; cx++)
            for (int cz = c0z; cz <= c1z; cz++) {
                Hollow h = hollow(cx, cz);
                if (h == null || y < h.floor() - 2) continue;
                double ox = x + 0.5 - h.x(), oz = z + 0.5 - h.z(), q = ox * h.dx() + oz * h.dz(), w = Math.abs(oz * h.dx() - ox * h.dz());
                if (y < h.floor() + h.height()) best = Math.max(best, 1 - Math.hypot(ox, oz) / h.r());
                if (q > 0 && q < h.out() + 1 && w < CLEFT && Math.abs(y - cleft(h, q)) < 2) best = Math.max(best, 0.6);
            }
        return best;
    }

    /** The rock of shoal {@code sl}, whole, at block column (px, pz) (block centre): {@code v[0]} its bottom, {@code v[1]} its top; false where it has none. */
    private boolean rock(Slab sl, double px, double pz, double[] v) {
        double top = Double.NEGATIVE_INFINITY, dmin = 2;
        for (int i = 0; i < sl.lobes(); i++) {
            double dx = px - (sl.x() + sl.lx()[i]), dz = pz - (sl.z() + sl.lz()[i]);
            double d2 = dx * dx + dz * dz, outer = sl.lr()[i] * (1 + s.rimWobble());
            if (d2 >= outer * outer) continue;
            double t = Math.atan2(dz, dx);
            // a ragged coast: a slow wave round the lobe plus a noise along it
            double rr = sl.lr()[i] * (1 + s.rimWobble() * (0.45 * Math.sin(3 * t + sl.ph1() + i) + 0.25 * Math.sin(5 * t + sl.ph2() - i)
                    + 0.9 * keelNoise.noise(px / 9.0 + 400, pz / 9.0 - 400)));
            double d = Math.sqrt(d2) / rr;
            if (d >= 1) continue;
            // each lobe's top slumps toward its rim; a step lobe stands lower (or a little higher) than the body
            double lt = sl.top() + sl.lt()[i] - 2.0 * d * d * d;
            top = Math.max(top, lt);
            // depth under the body: lobes count as part-way out from the body's middle
            double body = i == 0 ? d : Math.min(1, 0.35 + 0.65 * d);
            dmin = Math.min(dmin, body);
        }
        if (top == Double.NEGATIVE_INFINITY) return false;
        // the whole shoal leans a little (an old shelf that broke and tipped), and its top rolls
        top += sl.tx() * (px - sl.x()) + sl.tz() * (pz - sl.z());
        top += f.topNoise() * topNoise.noise(px / f.topNoiseScale(), pz / f.topNoiseScale());
        // a top lifted toward its cap eases into it rather than being cut flat there
        double soft = f.ceilingSoftness(), knee0 = sl.ceiling() - soft;
        if (soft > 0 && top > knee0) top = knee0 + soft * Math.tanh((top - knee0) / soft);
        top = Math.min(top, sl.ceiling());
        double e = 1 - dmin;
        // the body (a lens), then the inverted mountain under it, ragged by a low noise
        double kn = 0.55 + 0.45 * Math.abs(keelNoise.noise(px / 11.0, pz / 11.0)) + 0.3 * keelNoise.noise(px / 4.5 + 31, pz / 4.5 - 17);
        double depth = Math.max(1, sl.thick() * Math.sqrt(Math.max(0, 1 - dmin * dmin))) + sl.keel() * Math.pow(e, 1.6) * Math.max(0.2, kn);
        // drip spikes: thin ridged noise, only well inside the rim
        if (f.dripShare() > 0 && e > 0.15) {
            double rn = 1 - Math.abs(dripNoise.noise(px / 3.1, pz / 3.1));
            double cut = 1 - f.dripShare();
            if (rn > cut) depth += f.dripLength() * Math.sqrt(e) * (rn - cut) / f.dripShare();
        }
        // a soft floor: a keel that would reach under bottomMin is squeezed, not cut, so its underside keeps its shape
        double room = top - s.bottomMin(), knee = 0.6 * room;
        if (depth > knee && room > 0) depth = knee + (room - knee) * Math.tanh((depth - knee) / Math.max(1e-6, room - knee));
        v[0] = Math.max(s.bottomMin(), top - depth);
        v[1] = top;
        return top - v[0] >= 0.5;
    }

    // ---- spans ----

    /** How far off a span looks for its second shoal, cells. */
    private static final int SPAN_CELLS = 2;

    /** The spans that the shoal of cell (cx, cz) starts (each pair of shoals is asked for once). */
    public Span[] spansFrom(int cx, int cz) {
        return spans.get(cx, cz);
    }

    private Span[] makeSpans(int cx, int cz) {
        Slab a = slab(cx, cz);
        if (a == null || f.spanChance() <= 0) return NO_SPANS;
        List<Span> out = new ArrayList<>();
        for (int i = 0; i <= SPAN_CELLS; i++)
            for (int j = i == 0 ? 1 : -SPAN_CELLS; j <= SPAN_CELLS; j++) {
                Slab b = slab(cx + i, cz + j);
                Span sp = b == null ? null : makeSpan(a, b, mix(seed ^ SPAN_SALT ^ mix(key(cx, cz)) + mix(key(i, j))));
                if (sp != null) out.add(sp);
            }
        return out.isEmpty() ? NO_SPANS : out.toArray(NO_SPANS);
    }

    private Span makeSpan(Slab a, Slab b, long salt) {
        SplittableRandom r = new SplittableRandom(salt);
        if (r.nextDouble() >= f.spanChance()) return null;
        double breakRoll = r.nextDouble(), breakAt = 0.18 * r.nextDouble(), breakWide = r.nextDouble(), bow = (r.nextDouble() - 0.5) * 0.24;
        double dx = b.x() - a.x(), dz = b.z() - a.z(), dist = Math.hypot(dx, dz);
        if (dist < 1) return null;
        dx /= dist;
        dz /= dist;
        double[] ra = root(a, a.x(), a.z(), dx, dz, dist), rb = root(b, b.x(), b.z(), -dx, -dz, dist);
        if (ra == null || rb == null) return null;
        double len = dist - ra[0] - rb[0], gap = len - 2 * ROOT;
        if (gap < f.spanGapMin() || gap > f.spanGapMax() || Math.abs(ra[1] - rb[1]) > f.spanSlope() * gap) return null;
        double sx = a.x() + dx * ra[0], sz = a.z() + dz * ra[0], mx = sx + dx * len / 2, mz = sz + dz * len / 2, w = f.spanWidth() + 2;
        double high = Math.max(ra[1], rb[1]), out = len / 2 + w;
        if (probe.keepOut((int) mx, (int) mz, out)) return null;
        if (under(mx, mz, out) && high > probe.underTop((int) mx, (int) mz, out, s.underTop())) return null;
        double side = Math.abs(bow) * len;
        for (double t = 0; t <= len; t += 6) if (nearSpout(sx + dx * t, sz + dz * t, side + w + s.spoutRadius() + 2)) return null;
        double low = s.bottomMin() + f.spanThick();
        double sag = Math.max(0, Math.min(f.spanSag() * len, Math.min(ra[1], rb[1]) - low));
        double from = len / 2, to = from;
        if (breakRoll < f.spanBroken()) {
            double wide = Math.min(gap * 0.7, Math.max(5, len * f.spanBreakMax() * (0.4 + 0.6 * breakWide)));
            // toward the lower rim, where the sag lies flattest
            from = Math.max(ROOT + 1, len * (ra[1] > rb[1] ? 0.5 + breakAt : 0.5 - breakAt) - wide / 2);
            to = Math.min(len - ROOT - 1, from + wide);
            from = Math.max(ROOT + 1, to - wide);
            Span way = new Span(sx, sz, dx, dz, len, ra[1], rb[1], sag, bow * len, from, to, salt);
            if (way.steepest() <= BREAK_SLOPE) return way;
            from = to = len / 2;
        }
        return new Span(sx, sz, dx, dz, len, ra[1], rb[1], sag, bow * len, from, to, salt);
    }

    /** How far inside a shoal's rim a span roots, blocks. */
    private static final double ROOT = 4;
    /** How far a span lies level at both ends, blocks: over its root and just past the rim. */
    private static final double LANDING = ROOT + 1.5;

    /** Where a span roots in shoal {@code sl} on the way (dx, dz) from its middle: {blocks from the middle, top y at the rim}, or null. */
    private double[] root(Slab sl, double x, double z, double dx, double dz, double dist) {
        double[] v = new double[2];
        for (double t = Math.min(dist, reach); t > ROOT; t--) {
            if (!rock(sl, x + dx * t, z + dz * t, v)) continue;
            double in = t - ROOT, rim = v[1];
            // a sliver of coast with nothing behind it holds nothing, and a cliff at the rim lets nobody up
            if (!rock(sl, x + dx * in, z + dz * in, v) || v[1] - v[0] < 2) continue;
            if (Math.abs(v[1] - rim) > 2.5) return null;
            return new double[] {in, rim};
        }
        return null;
    }

    private Span[] spansOver(int cx, int cz) {
        List<Span> out = new ArrayList<>();
        double x0 = cx * (double) s.cell(), z0 = cz * (double) s.cell(), x1 = x0 + s.cell(), z1 = z0 + s.cell();
        for (int i = -SPAN_CELLS - 1; i <= 1; i++)
            for (int j = -SPAN_CELLS - 1; j <= SPAN_CELLS + 1; j++)
                for (Span sp : spansFrom(cx + i, cz + j)) {
                    double ex = sp.x() + sp.dx() * sp.len(), ez = sp.z() + sp.dz() * sp.len(), m = Math.abs(sp.bow()) + 2 * f.spanWidth() + 2;
                    if (Math.max(sp.x(), ex) + m >= x0 && Math.min(sp.x(), ex) - m <= x1 && Math.max(sp.z(), ez) + m >= z0 && Math.min(sp.z(), ez) - m <= z1) out.add(sp);
                }
        return out.isEmpty() ? NO_SPANS : out.toArray(NO_SPANS);
    }

    /** Adds a span's (or, rounded off inside its stacks, an arch's) rock at block column (px, pz) (block centre) to {@code col}. */
    private void span(Span sp, double px, double pz, boolean arch, Column col) {
        double ox = px - sp.x(), oz = pz - sp.z(), along = ox * sp.dx() + oz * sp.dz(), across = oz * sp.dx() - ox * sp.dz();
        double rootR = f.spanWidth();
        if (along < 0 || along > sp.len() || Math.abs(across) > Math.abs(sp.bow()) + 1.5 * rootR + 1) return;
        if (along > sp.from() && along < sp.to()) {
            for (int i = 0, n = sp.pieces(); i < n; i++) {
                double[] q = sp.piece(i);
                double d = Math.hypot(along - q[0], across - q[1]) / (q[3] * (1 + 0.15 * keelNoise.noise(px / 2.5, pz / 2.5)));
                if (d < 1) col.add(Math.max(s.bottomMin(), q[2] - 1.4 - 3 * Math.pow(1 - d, 1.5)), q[2]);
            }
            return;
        }
        // broad where it leaves a shoal, slim in the middle, and torn to a point at a break
        double mid = Math.sin(Math.PI * along / sp.len()), wide = rootR * (1 - 0.45 * mid) * (1 + 0.3 * keelNoise.noise(px / 5.0 - 90, pz / 5.0 + 90));
        double left = 1, end0 = Math.min(along, sp.len() - along) / rootR;
        if (arch && end0 < 1) wide *= Math.sqrt(Math.max(0.01, end0 * (2 - end0)));
        if (sp.broken()) {
            double end = along <= sp.from() ? sp.from() - along : along - sp.to();
            left = Math.min(1, (end + 1.5) / 6);
            wide *= Math.sqrt(Math.max(0, left));
        }
        double d = Math.abs(across - sp.side(along)) / wide;
        if (d >= 1) return;
        double top = sp.top(along) + 0.5 * left * mid * topNoise.noise(px / 7.0, pz / 7.0) - 0.8 * d * d;
        double depth = f.spanThick() * (1 - 0.5 * mid) * (0.4 + 0.6 * left) * Math.sqrt(1 - d * d) * (1 + 0.35 * dripNoise.noise(px / 4.0, pz / 4.0));
        col.add(Math.max(s.bottomMin(), top - Math.max(1.2, depth)), top);
    }

    /** Whether a span or an arch passes within {@code r} blocks (less than a stack cell) of (x, z). */
    public boolean spanWithin(double x, double z, double r) {
        if (!Double.isNaN(spanNear(x, z, r))) return true;
        int cell = f.stackCell(), x0 = (int) Math.floor(x / cell), z0 = (int) Math.floor(z / cell);
        for (int cx = x0 - 2; cx <= x0 + 1; cx++)
            for (int cz = z0 - 2; cz <= z0 + 2; cz++)
                for (Span sp : arches.get(cx, cz)) if (passes(sp, x, z, r)) return true;
        return false;
    }

    private boolean passes(Span sp, double x, double z, double r) {
        double ox = x - sp.x(), oz = z - sp.z(), along = ox * sp.dx() + oz * sp.dz(), across = oz * sp.dx() - ox * sp.dz();
        return along >= -r && along <= sp.len() + r && Math.abs(across - sp.side(along)) <= r + 1.3 * f.spanWidth();
    }

    /** The lowest top of the spans passing within {@code r} blocks of (x, z), or NaN. */
    private double spanNear(double x, double z, double r) {
        double low = Double.NaN;
        int c0x = (int) Math.floor((x - r) / s.cell()), c1x = (int) Math.floor((x + r) / s.cell());
        int c0z = (int) Math.floor((z - r) / s.cell()), c1z = (int) Math.floor((z + r) / s.cell());
        for (int cx = c0x; cx <= c1x; cx++)
            for (int cz = c0z; cz <= c1z; cz++)
                for (Span sp : over.get(cx, cz)) {
                    if (!passes(sp, x, z, r)) continue;
                    double t = sp.top((x - sp.x()) * sp.dx() + (z - sp.z()) * sp.dz());
                    if (Double.isNaN(low) || t < low) low = t;
                }
        return low;
    }

    // ---- shards ----

    /** The shard of grid cell (cx, cz), or null. */
    public Shard shard(int cx, int cz) {
        Shard sh = shards.get(cx, cz);
        return sh == NO_SHARD ? null : sh;
    }

    private Shard makeShard(int cx, int cz) {
        SplittableRandom r = new SplittableRandom(mix(seed ^ SHARD_SALT ^ mix(key(cx, cz))));
        if (r.nextDouble() >= f.shardChance()) return NO_SHARD;
        double x = (cx + r.nextDouble()) * s.cell(), z = (cz + r.nextDouble()) * s.cell();
        double rad = f.shardRadiusMin() + r.nextDouble() * Math.max(0, f.shardRadiusMax() - f.shardRadiusMin());
        double top = f.shardTopMin() + r.nextDouble() * Math.max(0, f.shardTopMax() - f.shardTopMin());
        double thick = 1.5 + r.nextDouble() * rad * 0.35, point = rad * (0.8 + r.nextDouble() * 1.1);
        double ph = r.nextDouble() * Math.PI * 2;
        // shards keep to open void: never under an island's keels, and never resting on a shoal (they float clear of it)
        if (under(x, z, rad * 1.3)) return NO_SHARD;
        if (probe.cover((int) x, (int) z) <= 0 || probe.keepOut((int) x, (int) z, rad * 1.3 + 2)) return NO_SHARD;
        Column below = new Column();
        for (int k = 0; k < 5; k++) {
            double a = k * Math.PI / 2;
            double qx = k == 4 ? x : x + Math.cos(a) * rad, qz = k == 4 ? z : z + Math.sin(a) * rad;
            below.clear();
            shoals(qx + 0.5, qz + 0.5, below, false);
            double t = below.top();
            if (!Double.isNaN(t) && t > top - thick - point - f.shardClear()) return NO_SHARD;
        }
        // nor over (or in) a way between shoals
        if (!Double.isNaN(spanNear(x, z, rad * 1.3 + 1))) return NO_SHARD;
        return new Shard(x, z, rad, top, thick, point, ph);
    }

    private void shard(Shard sh, double px, double pz, Column col) {
        double dx = px - sh.x(), dz = pz - sh.z(), d2 = dx * dx + dz * dz, outer = sh.r() * 1.3;
        if (d2 >= outer * outer) return;
        double t = Math.atan2(dz, dx);
        double d = Math.sqrt(d2) / (sh.r() * (1 + 0.22 * Math.sin(3 * t + sh.ph()) + 0.1 * Math.sin(7 * t - sh.ph())));
        if (d >= 1) return;
        double top = sh.top() - 1.2 * d * d;
        double bottom = top - Math.max(1, sh.thick() * Math.sqrt(1 - d * d)) - sh.point() * Math.pow(1 - d, 2.2);
        col.add(bottom, top);
    }

    // ---- stacks ----

    /** The sea stack of stack cell (cx, cz), or null. */
    public Stack stack(int cx, int cz) {
        Stack st = stacks.get(cx, cz);
        return st == NO_STACK ? null : st;
    }

    private Stack makeStack(int cx, int cz) {
        int cell = f.stackCell();
        SplittableRandom r = new SplittableRandom(mix(seed ^ STACK_SALT ^ mix(key(cx, cz))));
        if (r.nextDouble() >= f.stackChance()) return NO_STACK;
        double x = (cx + 0.15 + 0.7 * r.nextDouble()) * cell, z = (cz + 0.15 + 0.7 * r.nextDouble()) * cell;
        double rad = f.stackRadiusMin() + r.nextDouble() * Math.max(0, f.stackRadiusMax() - f.stackRadiusMin());
        double top = f.stackTopMin() + r.nextDouble() * Math.max(0, f.stackTopMax() - f.stackTopMin());
        boolean tetherRoll = r.nextDouble() < f.tetherChance();
        double ph1 = r.nextDouble() * Math.PI * 2, ph2 = r.nextDouble() * Math.PI * 2;
        if (probe.cover((int) x, (int) z) <= 0 || probe.keepOut((int) x, (int) z, rad * STACK_REACH + 2)) return NO_STACK;
        // nothing stands in a spout's column
        double keep = rad * 2.6 + s.spoutRadius() + 3;
        if (nearSpout(x, z, keep)) return NO_STACK;
        if (under(x, z, rad)) top = Math.min(top, probe.underTop((int) x, (int) z, rad, s.underTop()) - f.stackUnderClear());
        // the rock above: a tether climbs into it, a free stack stops short of it
        Column above = new Column();
        shoals(Math.floor(x) + 0.5, Math.floor(z) + 0.5, above, false);
        double over = Double.NaN;
        for (int i = 0; i < above.n; i++) if (Double.isNaN(over) || above.lo[i] < over) over = above.lo[i];
        boolean tether = false;
        if (!Double.isNaN(over)) {
            // a tether roots into the shoal's body, never into a thin rim
            if (tetherRoll && above.top() - over >= f.tetherBody()) {
                top = over + f.tetherRoot();
                tether = true;
            } else top = Math.min(top, over - f.stackGap());
        }
        // a stack never stands up through a span: it stops short under it
        double way = spanNear(x, z, rad + 1);
        if (!tether && !Double.isNaN(way)) top = Math.min(top, way - f.spanThick() - f.stackGap());
        if (top < f.seaLevel() + 5) return NO_STACK;
        return new Stack(x, z, rad, top, tether, ph1, ph2);
    }

    /** Whether a Tearspout or Great Spout rises within {@code keep} blocks of (x, z). */
    public boolean nearSpout(double x, double z, double keep) {
        int c0x = (int) Math.floor((x - keep) / s.cell()), c1x = (int) Math.floor((x + keep) / s.cell());
        int c0z = (int) Math.floor((z - keep) / s.cell()), c1z = (int) Math.floor((z + keep) / s.cell());
        for (int cx = c0x; cx <= c1x; cx++)
            for (int cz = c0z; cz <= c1z; cz++) {
                Slab sl = slab(cx, cz);
                if (sl != null && sl.spout() && Math.hypot(sl.sx() + 0.5 - x, sl.sz() + 0.5 - z) < keep) return true;
            }
        for (int gx = Math.floorDiv((int) (x - keep), s.greatCell()); gx <= Math.floorDiv((int) (x + keep), s.greatCell()); gx++)
            for (int gz = Math.floorDiv((int) (z - keep), s.greatCell()); gz <= Math.floorDiv((int) (z + keep), s.greatCell()); gz++) {
                int[] g = great(gx, gz);
                if (g.length > 0 && Math.hypot(g[0] + 0.5 - x, g[1] + 0.5 - z) < keep) return true;
            }
        return false;
    }

    /** The arches that the sea stack of stack cell (cx, cz) starts (each pair of stacks is asked for once). */
    public Span[] arches(int cx, int cz) {
        return arches.get(cx, cz);
    }

    private Span[] makeArches(int cx, int cz) {
        Stack a = stack(cx, cz);
        if (a == null || a.tether() || f.archChance() <= 0) return NO_SPANS;
        List<Span> out = new ArrayList<>();
        for (int[] d : new int[][] {{1, 0}, {0, 1}, {1, 1}, {1, -1}}) {
            Stack b = stack(cx + d[0], cz + d[1]);
            Span sp = b == null || b.tether() ? null : makeArch(a, b, mix(seed ^ ARCH_SALT ^ mix(key(cx, cz)) + mix(key(d[0], d[1]))));
            if (sp != null) out.add(sp);
        }
        return out.isEmpty() ? NO_SPANS : out.toArray(NO_SPANS);
    }

    private Span makeArch(Stack a, Stack b, long salt) {
        SplittableRandom r = new SplittableRandom(salt);
        if (r.nextDouble() >= f.archChance()) return null;
        double bow = (r.nextDouble() - 0.5) * 0.12, dx = b.x() - a.x(), dz = b.z() - a.z(), len = Math.hypot(dx, dz);
        if (len > f.archMost() || len < a.r() + b.r() + 6) return null;
        dx /= len;
        dz /= len;
        double top0 = a.top() - 3, top1 = b.top() - 3;
        if (Math.min(top0, top1) < s.bottomMin() + 3) return null;
        double side = Math.abs(bow) * len + f.spanWidth() + 2;
        Span sp = new Span(a.x(), a.z(), dx, dz, len, top0, top1, -f.archRise() * len, bow * len, len / 2, len / 2, salt);
        if (Math.abs(top0 - top1) > len * 0.4 || probe.keepOut((int) sp.at(len / 2)[0], (int) sp.at(len / 2)[1], len / 2 + side)) return null;
        Column c = new Column();
        for (double t = 0; t <= len; t += 3) {
            double[] p = sp.at(t);
            // it stands free: under open void, clear of what hangs there
            if (probe.islandHeight((int) p[0], (int) p[1]) > s.islandF() || nearSpout(p[0], p[1], side + s.spoutRadius())) return null;
            for (int k = -1; k <= 1; k++) {
                c.clear();
                shoals(p[0] - dz * k * 4, p[1] + dx * k * 4, c, true);
                for (int i = 0; i < c.n; i++) if (c.lo[i] < sp.top(t) + 4) return null;
            }
        }
        return sp;
    }

    private void arches(double px, double pz, Column col) {
        int cell = f.stackCell(), x0 = (int) Math.floor(px / cell), z0 = (int) Math.floor(pz / cell);
        // an arch runs from its own cell to a neighbour's, one up or down on z, and bows a little out of them
        for (int cx = x0 - 2; cx <= x0 + 1; cx++)
            for (int cz = z0 - 2; cz <= z0 + 2; cz++)
                for (Span sp : arches.get(cx, cz)) span(sp, px, pz, true, col);
    }

    /** The widest a stack reaches from its axis, as a share of its radius (the tether's flare). */
    private static final double STACK_REACH = 2.6;

    /** The radius of stack {@code st} at height y. */
    double stackRadius(Stack st, double y, boolean flare) {
        double sea = f.seaLevel();
        if (y < sea) return st.r() * (1 + 0.06 * (sea - y));
        double t = Math.max(0, Math.min(1, (y - sea) / Math.max(1, st.top() - sea)));
        double r = st.r() * (1 - (st.tether() ? 0.4 : 0.5) * t);
        if (st.tether() && flare) r += st.r() * f.tetherFlare() * Math.pow(Math.max(0, (t - 0.7) / 0.3), 2);
        // ledges and bulges along its height
        return r * (1 + 0.13 * Math.sin(y * 0.47 + st.ph1()) + 0.07 * Math.sin(y * 1.31 - st.ph2()));
    }

    private void stacks(double px, double pz, Column col) {
        int cell = f.stackCell();
        double far = f.stackRadiusMax() * STACK_REACH + 1;
        int c0x = (int) Math.floor((px - far) / cell), c1x = (int) Math.floor((px + far) / cell);
        int c0z = (int) Math.floor((pz - far) / cell), c1z = (int) Math.floor((pz + far) / cell);
        double best = Double.MAX_VALUE;
        for (int cx = c0x; cx <= c1x; cx++)
            for (int cz = c0z; cz <= c1z; cz++) {
                Stack st = stack(cx, cz);
                if (st == null) continue;
                double dx = px - st.x(), dz = pz - st.z(), d = Math.sqrt(dx * dx + dz * dz);
                if (d > st.r() * STACK_REACH + 1) continue;
                double t = Math.atan2(dz, dx);
                double dw = d / (1 + 0.16 * Math.sin(3 * t + st.ph2()) + 0.08 * Math.sin(5 * t + st.ph1()));
                if (dw / st.r() < best) {
                    best = dw / st.r();
                    col.stack = st;
                    col.stackD = dw;
                    // a free stack's top is broken: lower toward its rim, unevenly
                    col.stackTop = st.tether() ? st.top() : st.top() - (d / st.r()) * (1.5 + 1.5 * Math.sin(4 * t + st.ph1()));
                }
            }
    }

    // ---- columns ----

    /** Adds every shoal, span and (with {@code shards}) shard over block column (px, pz) to {@code col}. */
    private void shoals(double px, double pz, Column col, boolean withShards) {
        int c0x = (int) Math.floor((px - reach) / s.cell()), c1x = (int) Math.floor((px + reach) / s.cell());
        int c0z = (int) Math.floor((pz - reach) / s.cell()), c1z = (int) Math.floor((pz + reach) / s.cell());
        for (int cx = c0x; cx <= c1x; cx++)
            for (int cz = c0z; cz <= c1z; cz++) {
                Slab sl = slab(cx, cz);
                if (sl != null) {
                    double ext = sl.r() * Math.max(1 + s.rimWobble(), f.lobeSpread() + 0.85 * (1 + s.rimWobble())) + 1;
                    if (Math.abs(px - sl.x()) < ext && Math.abs(pz - sl.z()) < ext) shoal(sl, hollow(cx, cz), px, pz, col);
                }
                if (withShards) {
                    Shard sh = shard(cx, cz);
                    if (sh != null) shard(sh, px, pz, col);
                }
            }
        for (Span sp : over.get((int) Math.floor(px / s.cell()), (int) Math.floor(pz / s.cell()))) span(sp, px, pz, false, col);
    }

    /** Whether block column (x, z) lies in a spout's (or the Great Spout's) hole. */
    public boolean inHole(int x, int z) {
        double px = x + 0.5, pz = z + 0.5, hr = s.spoutRadius() + 0.5;
        int c0x = (int) Math.floor((px - reach) / s.cell()), c1x = (int) Math.floor((px + reach) / s.cell());
        int c0z = (int) Math.floor((pz - reach) / s.cell()), c1z = (int) Math.floor((pz + reach) / s.cell());
        for (int cx = c0x; cx <= c1x; cx++)
            for (int cz = c0z; cz <= c1z; cz++) {
                Slab sl = slab(cx, cz);
                if (sl == null || !sl.spout()) continue;
                double hx = px - (sl.sx() + 0.5), hz = pz - (sl.sz() + 0.5);
                if (hx * hx + hz * hz <= hr * hr) return true;
            }
        int[] g = great(Math.floorDiv(x, s.greatCell()), Math.floorDiv(z, s.greatCell()));
        if (g.length > 0) {
            double hx = px - (g[0] + 0.5), hz = pz - (g[1] + 0.5);
            return hx * hx + hz * hz <= hr * hr;
        }
        return false;
    }

    /** Fills {@code col} with block column (x, z): the shoals and shards over it (holes for spouts cut) and its nearest stack. */
    public void column(int x, int z, Column col) {
        col.clear();
        if (!s.enabled()) return;
        double px = x + 0.5, pz = z + 0.5;
        stacks(px, pz, col);
        // a spout's hole goes through every shoal and shard there, so an overlapping neighbour never plugs it
        if (inHole(x, z)) return;
        shoals(px, pz, col, true);
        arches(px, pz, col);
        // a tether flares only where its shoal is over it, and stops just inside the shoal's underside: never a cap of its own
        if (col.stack != null && col.stack.tether()) {
            double lo = Double.NaN;
            for (int i = 0; i < col.n; i++)
                if (col.lo[i] <= col.stack.top() + 1 && (Double.isNaN(lo) || col.lo[i] < lo)) lo = col.lo[i];
            if (Double.isNaN(lo)) col.stackTop = col.stack.top() - f.tetherBody();
            else {
                col.flare = true;
                col.stackTop = Math.min(col.stackTop, lo + 1.5);
            }
        }
    }

    /**
     * The shoals' and shards' hull at block column (x, z): {@code out[0]} lowest bottom y, {@code out[1]} highest top y
     * (bottom above top: none). Holes for spouts are cut; stacks are left out.
     */
    public void column(int x, int z, double[] out) {
        Column c = new Column();
        column(x, z, c);
        c.hull(out);
    }

    /** The density of a single span at a block: positive is rock. */
    public static double density(double[] col, int y) {
        if (col[1] < col[0]) return -1;
        double v = Math.min(col[1] - y, y + 1 - col[0]);
        return Math.max(-1, Math.min(1, v));
    }

    /** The density of the layer at a block given its column ({@link #column(int, int, Column)}): positive is rock. */
    public double density(Column col, int y) {
        double v = -1;
        for (int i = 0; i < col.n; i++) v = Math.max(v, Math.min(col.hi[i] - y, y + 1 - col.lo[i]));
        Stack st = col.stack;
        if (st != null && y <= col.stackTop) v = Math.max(v, Math.min(stackRadius(st, y + 0.5, col.flare) - col.stackD, col.stackTop + 1 - y));
        return Math.max(-1, Math.min(1, v));
    }

    // ---- spouts ----

    /**
     * The Great Spout of region (gx, gz) as {x, z} (a spot in open void beside a big island's rim, kept 3 blocks inside
     * its chunk), or an empty array when the region has none.
     */
    public int[] great(int gx, int gz) {
        if (s.greatChance() <= 0) return NO_SPOT;
        return greats.get(gx, gz);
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
                if (probe.islandHeight(x, z) > 0 || probe.breach(x, z, 12)) continue;
                for (int d = 0; d < 8; d++) {
                    double b = d * Math.PI / 4;
                    if (probe.islandHeight((int) (x + Math.cos(b) * 10), (int) (z + Math.sin(b) * 10)) > s.islandF()) return new int[] {x, z};
                }
            }
        }
        return NO_SPOT;
    }

    /** The shoals with a spout whose centre lies in chunk (chunkX, chunkZ). */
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

    /** Whether a Tearspout's or a Great Spout's column comes within {@code keep} blocks of block column (x, z). */
    public boolean spoutWithin(int x, int z, double keep) {
        double reach = keep + s.spoutRadius();
        int r = (int) Math.ceil(reach);
        for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++)
            for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++) {
                for (Slab sl : spoutsIn(cx, cz)) if (Math.hypot(sl.sx() - x, sl.sz() - z) <= reach) return true;
                int[] g = greatIn(cx, cz);
                if (g.length > 0 && Math.hypot(g[0] - x, g[1] - z) <= reach) return true;
            }
        return false;
    }

    /**
     * The highest shoal top on the rim of spout {@code sl}'s hole (one block out of it, all round), or the shoal's own top
     * when nothing stands there: its spray crown stands {@code crown} over this.
     */
    public double rimTop(Slab sl) {
        double best = Double.NaN;
        Column c = new Column();
        int rr = s.spoutRadius() + 1;
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI / 6;
            int x = (int) Math.floor(sl.sx() + 0.5 + Math.cos(a) * (rr + 0.5)), z = (int) Math.floor(sl.sz() + 0.5 + Math.sin(a) * (rr + 0.5));
            c.clear();
            shoals(x + 0.5, z + 0.5, c, true);
            double t = c.top();
            if (!Double.isNaN(t) && (Double.isNaN(best) || t > best)) best = t;
        }
        return Double.isNaN(best) ? sl.top() : best;
    }

    /** The Great Spout whose centre lies in chunk (chunkX, chunkZ) as {x, z}, or an empty array. */
    public int[] greatIn(int chunkX, int chunkZ) {
        int[] g = great(Math.floorDiv(chunkX << 4, s.greatCell()), Math.floorDiv(chunkZ << 4, s.greatCell()));
        return g.length > 0 && (g[0] >> 4) == chunkX && (g[1] >> 4) == chunkZ ? g : NO_SPOT;
    }
}
