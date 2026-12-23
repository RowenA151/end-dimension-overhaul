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
 * Under a shoal most become <b>tethers</b> that flare into its keel, as if the shoal grew on them.</li>
 * <li><b>Shards</b>: small spinning-top rocks floating higher, between the shoals and the islands' keels.</li>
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
     * @param ceilingSoftness depth over which a shoal's top eases into its cap (0: cut flat), blocks
     */
    public record Forms(int lobesMin, int lobesMax, double lobeSpread, double lobeStep, double topNoise, double topNoiseScale, double tiltMax, double keelMin, double keelMax,
            double dripLength, double dripShare, double greatShoalChance, double greatShoalScale, int stackCell, double stackChance, double stackRadiusMin,
            double stackRadiusMax, double stackTopMin, double stackTopMax, double tetherChance, double shardChance, double shardRadiusMin,
            double shardRadiusMax, double shardTopMin, double shardTopMax, int seaLevel, double stackGap, double tetherBody, double tetherRoot,
            double tetherFlare, double stackUnderClear, double shardClear, double ceilingSoftness) {
        public static final Forms DEFAULT = new Forms(3, 5, 1.0, 4, 2.2, 14, 0.2, 5, 15, 7, 0.14, 0.12, 1.6, 48, 0.32, 3.5, 7.5, -46, -26, 0.7, 0.4, 3, 8,
                -24, -14, -56, 5, 6, 2, 1.6, 4, 6, 5);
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
     * One column of the layer: up to {@link #SPANS} rock spans (shoals and shards; {@code lo} bottom y, {@code hi} top y),
     * and the nearest stack with this column's wobbled distance from its axis.
     */
    public static final class Column {
        public static final int SPANS = 3;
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
    private static final int[] NO_SPOT = new int[0];
    private static final long SLAB_SALT = 0x2D5B1E9C7A43F861L, GREAT_SALT = 0x51F0C3A9E7B2D615L, SHARD_SALT = 0x6A09E667F3BCC909L,
            STACK_SALT = 0x3C6EF372FE94F82BL;

    private final long seed;
    private final Settings s;
    private final Forms f;
    private final Probe probe;
    private final Simplex topNoise, keelNoise, dripNoise;
    private final double reach;
    private final CellCache<Slab> slabs = new CellCache<>(65536, this::make);
    private final CellCache<Shard> shards = new CellCache<>(65536, this::makeShard);
    private final CellCache<Stack> stacks = new CellCache<>(65536, this::makeStack);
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
        return Math.max(Math.max(s.topMax(), f.shardTopMax()), f.stackTopMax()) + 1;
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

    /** Adds shoal {@code sl}'s rock at block column (px, pz) (block centre) to {@code col}. */
    private void shoal(Slab sl, double px, double pz, Column col) {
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
        if (top == Double.NEGATIVE_INFINITY) return;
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
        double bottom = Math.max(s.bottomMin(), top - depth);
        col.add(bottom, top);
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

    /** Adds every shoal and (with {@code shards}) shard over block column (px, pz) to {@code col}. */
    private void shoals(double px, double pz, Column col, boolean withShards) {
        int c0x = (int) Math.floor((px - reach) / s.cell()), c1x = (int) Math.floor((px + reach) / s.cell());
        int c0z = (int) Math.floor((pz - reach) / s.cell()), c1z = (int) Math.floor((pz + reach) / s.cell());
        for (int cx = c0x; cx <= c1x; cx++)
            for (int cz = c0z; cz <= c1z; cz++) {
                Slab sl = slab(cx, cz);
                if (sl != null) {
                    double ext = sl.r() * Math.max(1 + s.rimWobble(), f.lobeSpread() + 0.85 * (1 + s.rimWobble())) + 1;
                    if (Math.abs(px - sl.x()) < ext && Math.abs(pz - sl.z()) < ext) shoal(sl, px, pz, col);
                }
                if (withShards) {
                    Shard sh = shard(cx, cz);
                    if (sh != null) shard(sh, px, pz, col);
                }
            }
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
