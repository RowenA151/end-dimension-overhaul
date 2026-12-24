package io.github.rowena151.endoverhaul.terrain;

import io.github.rowena151.endoverhaul.ground.GroundMath;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Ribbons (V1-J): long, snaking, narrow strips of End Stone out in the Wastes. Pure maths (no Minecraft types), a
 * function of the seed and the End block position only, so the terrain ({@code worldgen/TallTerrainDensity}) and the
 * biome rule ({@code EndZones}) agree on every thread.
 *
 * <p>A ribbon runs along a zero line of a domain-warped simplex field: where the field crosses zero, the strip's
 * distance from its centre line is about |n| / |grad n|, so its width is set in blocks, not noise units. Ribbons
 * gather in noise-chosen regions some way past every dragon's domain; a second, independent layer floats higher
 * in part of each region, so ribbons sometimes stack or cross. Each strip rises and falls gently and hangs a thin
 * keel under its crown, like a stretched-out vanilla island.
 */
public final class Ribbons {
    private static final long REGION_SALT = 0x5851F42D4C957F2DL, STACK_SALT = 0x2545F4914F6CDD1DL, CHUNK_SALT = 0x6A09E667F3BCC909L;

    /**
     * Every number the Ribbons use. End blocks unless noted.
     *
     * @param enabled     whether there are Ribbons at all
     * @param start       Overworld blocks past the nearest domain's edge (main or wild) where Ribbon regions may begin
     * @param fade        Overworld blocks over which they grow in from {@code start} (and die away before {@code end})
     * @param end         Overworld blocks past the nearest domain's edge where they have died away, short of the deep
     *                    Wastes (EndZones.Rules.deep less its wobble), so the open sea between clusters stays theirs
     * @param regionScale rough size of a Ribbon region (the patch noise's grid)
     * @param regionCover share of the outer Wastes in Ribbon regions
     * @param ridgeScale  wavelength of the ribbon field: ribbons in a region lie roughly half this apart
     * @param widthMin    narrowest a ribbon gets, edge to edge (a little narrower still where it breaks)
     * @param widthMax    widest a ribbon gets, edge to edge
     * @param widthScale  how far along a ribbon its width changes
     * @param baseY       mean height of the lower ribbons' crowns
     * @param rise        blocks a ribbon rises and falls either side of its mean height
     * @param riseScale   how far along a ribbon it takes to rise and fall
     * @param crown       thickness of rock over a ribbon's centre line
     * @param keel        deepest a ribbon's underside hangs under its centre line
     * @param stackShare  share of a region where a second, higher layer of ribbons runs
     * @param stackLift   blocks the second layer runs above the first
     * @param biomeMargin blocks either side of a ribbon that still count as the Ribbon biome
     * @param topCap      no ribbon's crown rises above this y
     * @param regionRamp  patch-rank units over which a region's edge fades in (smaller: sharper region edges)
     * @param stackRamp   patch-rank units over which the second layer fades in
     * @param islandMerge a ribbon whose underside would hang less than this many blocks over an island's top reaches
     *                    down into it instead (no strips hovering a block or two over the ground)
     * @param crownShape  the crown's height over the centre line is {@code crown * (1 - (d/w)^2)^crownShape}: under 0.5
     *                    a flat-topped walk with a rounded shoulder that slopes down to nothing at the edge (no lip)
     * @param keelShape   the keel's depth is {@code keel * (1 - (d/w)^2)^keelShape}: over 1 keeps it under the middle,
     *                    so the edge is a thin, even rim instead of a ragged wall
     * @param crumble     blocks the crumbled edge wanders in and out of the strip's smooth edge (2026-12-19, the
     *                    stepped edges: an outline that reads as erosion instead of a staircase across the block grid)
     * @param crumbleScale how far along the edge the crumble changes, blocks
     * @param crumbleFull half width (blocks) from which a strip's edge is fully crumbled; narrower parts crumble less, so
     *                    a thin stretch never wears to bits
     * @param notchDepth  blocks a notch bites into the edge
     * @param notchScale  rough size of the notch noise, blocks
     * @param notchAbove  notches bite where their noise (-1..1) tops this
     * @param overhangAbove short overhangs run where their noise (-1..1) tops this
     * @param overhangScale rough length of a stretch of overhang along the edge, blocks
     * @param overhangReach blocks the rock under an overhang is cut back from the edge
     * @param overhangThickness thickness of the overhanging shelf, blocks
     * @param chunkCell   the loose chunks' grid: at most one chunk per cell this many blocks across
     * @param chunkChance share of cells that may hold a loose chunk (only those just off a strip's edge keep one)
     * @param chunkMinRadius smallest loose chunk's (first lobe's) radius: from 1.6 every chunk is at least
     *                    {@link #MIN_CHUNK_BLOCKS} blocks
     * @param chunkMaxRadius largest loose chunk's (first lobe's) radius
     * @param chunkGapMin least air between a loose chunk's farthest reach and the strip's crumbled edge, blocks
     * @param chunkGapMax most air between a loose chunk's farthest reach and the strip's crumbled edge, blocks
     * @param chunkDrop   most blocks a loose chunk sits below the strip's mid-crown height
     * @param chunkFlatness a loose chunk's rounded top's height over its radius (at least a block)
     * @param chunkStrength least strip strength (region, stack and structure clearance, 0..1) at a loose chunk's middle for it to lie there
     * @param keelEdgeSlope steepest the keel deepens in from the edge, blocks down per block in: a notch or a narrow
     *                    stretch shows a face about the crown's thickness, not a cut through the whole keel
     * @param minHalfWidth narrowest smooth half width a strip keeps: where a strip
     *                    breaks it ends bluntly here instead of trailing off in a dotted line of single blocks
     * @param chunkLobes  most overlapping lobes in a loose chunk (1..3; 2026-12-19, rubble not boxes, see {@link Rubble})
     * @param chunkJag    how far a loose chunk's outline juts out past its radius, a share of it (0: round), and how far
     *                    its high point sits off its middle (the same share)
     * @param chunkTilt   steepest a loose chunk tilts, blocks up per block across
     * @param chunkDepth  a loose chunk's tapered underside's depth over its radius (at least a block)
     * @param chunkTaper  how sharply that underside narrows: 1 a cone, over 1 a pointier keel
     * @param chunkRough  blocks each column of a loose chunk's top and underside may stand proud of its smooth shape
     * @param chunkTopShape how a loose chunk's top falls to its rim: {@code (1 - t)^this}, under 1 a rounded mound
     */
    public record Settings(boolean enabled, double start, double fade, double end, int regionScale, double regionCover, int ridgeScale, double widthMin,
            double widthMax, int widthScale, double baseY, double rise, int riseScale, double crown, double keel, double stackShare,
            double stackLift, double biomeMargin, double topCap, double regionRamp, double stackRamp, double islandMerge, double crownShape, double keelShape,
            double crumble, int crumbleScale, double crumbleFull, double notchDepth, int notchScale, double notchAbove, double overhangAbove,
            int overhangScale, double overhangReach, double overhangThickness, int chunkCell, double chunkChance, double chunkMinRadius,
            double chunkMaxRadius, double chunkGapMin, double chunkGapMax, double chunkDrop, double chunkFlatness, double chunkStrength, double keelEdgeSlope, double minHalfWidth,
            int chunkLobes, double chunkJag, double chunkTilt, double chunkDepth, double chunkTaper, double chunkRough, double chunkTopShape) {
        // Dec 21 (Rowen): more random, filled-out strips, wider irregular masses rather than a line of blocks: 7-34 wide
        // (was 4.5-30), about 1.8x the rock of the Dec 18 strips
        public static final Settings DEFAULT = new Settings(true, 120, 120, 820, 1400, 0.35, 420, 7, 34, 260, 66, 14, 520, 4, 10, 0.5, 28, 6, 122, 0.06, 0.08, 8, 0.1, 2.0,
                2.2, 10, 5, 2.4, 8, 0.25, 0.25, 14, 2.5, 2.0, 11, 0.5, 2.5, 4.5, 1.5, 5, 5, 0.5, 0.9, 1.2, 1.5, 3, 0.35, 0.5, 1.1, 1.5, 1.6, 0.7);
        public static final Settings NONE = new Settings(false, 120, 120, 820, 1400, 0, 420, 4.5, 30, 260, 66, 14, 520, 4, 10, 0.5, 28, 6, 122, 0.06, 0.08, 8, 0.1, 2.0,
                2.2, 10, 5, 2.4, 8, 0.25, 0.25, 14, 2.5, 2.0, 11, 0.5, 2.5, 4.5, 1.5, 5, 5, 0.5, 0.9, 1.2, 1.5, 3, 0.35, 0.5, 1.1, 1.5, 1.6, 0.7);

        /** Farthest a ribbon's rock (its crumbled edge or a loose chunk) lies past the strip's smooth edge, blocks. */
        public double crumbleReach() {
            return Math.max(0, crumble) + Math.max(chunkGapMin, chunkGapMax) + 2 * rubble().reach() + 1;
        }

        /** The loose chunks' shape. */
        public Rubble.Shape rubble() {
            return new Rubble.Shape(chunkMinRadius, chunkMaxRadius, chunkLobes, chunkJag, chunkTilt, chunkFlatness, chunkDepth, chunkTaper, chunkRough, chunkTopShape);
        }
    }

    /** Fewest blocks a loose chunk of radius 1.6 or more holds (its middle column two high, its eight neighbours at least one). */
    public static final int MIN_CHUNK_BLOCKS = 10;

    /** Half width of a strip's middle that never wears away: over half a diagonal (0.71), so it joins face to face. */
    static final double SOUND_CORE = 0.8;

    /** Thickness of rock every column of a strip holds round its centre line's height (or its shelf's level). */
    static final double CORE = 2.0;

    /**
     * The share (0..1) of a ribbon's full crown or keel left at {@code t} = distance from its centre line / its half
     * width: {@code (1 - t^2)^shape}, 1 on the centre line falling continuously to 0 at the edge (0 past it). With
     * shape 0.5 it is an ellipse, so the strip rounds over at its edge instead of ending in a lip or a wall.
     */
    public static double profile(double t, double shape) {
        double p = 1 - t * t;
        if (p <= 0) return 0;
        return p >= 1 ? 1 : Math.pow(p, shape);
    }

    /** Most rock intervals a column holds: two strips and the lobes of a few loose chunks. */
    public static final int MAX_INTERVALS = 16;

    /**
     * One column of ribbon: up to two strips and the loose chunks over it, each an interval of rock. Mutable so a
     * world-gen thread can reuse one per column (it also holds that thread's scratch for the maths).
     */
    public static final class Column {
        public final double[] top = new double[MAX_INTERVALS], bottom = new double[MAX_INTERVALS], inside = new double[MAX_INTERVALS];
        /** Whether interval k is a loose chunk (not part of a strip). */
        public final boolean[] loose = new boolean[MAX_INTERVALS];
        /**
         * For a strip: blocks in from the broad line of its edge (its wander alone, without the fine crumble, notches
         * or overhangs), that line's distance from the centre line, and the strip's crown top and keel bottom on its
         * centre line here. All smooth along the strip and the same right across it (but the first), so what world gen
         * decides by them (reaching down into an island) comes in whole cross-sections, never a lone column or a
         * one-block fin along the keel's deepest line. Unset for a loose chunk.
         */
        public final double[] body = new double[MAX_INTERVALS], bodyHalf = new double[MAX_INTERVALS], midTop = new double[MAX_INTERVALS],
                midBottom = new double[MAX_INTERVALS];
        public int layers;
        /**
         * For a loose chunk: its lump's middle column and height, and how far its rock reaches from there (Dec 21, the
         * Fragment cores of the big lumps). Unset for a strip.
         */
        public final int[] lumpX = new int[MAX_INTERVALS], lumpZ = new int[MAX_INTERVALS];
        public final double[] lumpY = new double[MAX_INTERVALS], lumpExtent = new double[MAX_INTERVALS];
        /** Least distance to a strip's smooth edge minus its width (negative inside a strip). */
        public double nearest = Double.POSITIVE_INFINITY;
        /** The same to a strip wide enough here to be rock ({@code minHalfWidth}), what the biome reads: where one breaks off there is none. */
        public double strip = Double.POSITIVE_INFINITY;
        final Probe here = new Probe(), cell = new Probe();
        final Rubble.Lump lump = new Rubble.Lump();
        final double[] span = new double[3];

        public void clear() {
            layers = 0;
            nearest = strip = Double.POSITIVE_INFINITY;
        }

        /** How many of the intervals are strips (not loose chunks). */
        public int strips() {
            int n = 0;
            for (int i = 0; i < layers; i++) if (!loose[i]) n++;
            return n;
        }

        int add(double top, double bottom, double inside, boolean loose) {
            if (layers >= MAX_INTERVALS) return -1;
            int k = layers++;
            this.top[k] = top;
            this.bottom[k] = bottom;
            this.inside[k] = inside;
            this.loose[k] = loose;
            return k;
        }

        public double minY() {
            double m = Double.POSITIVE_INFINITY;
            for (int i = 0; i < layers; i++) m = Math.min(m, bottom[i]);
            return m;
        }

        public double maxY() {
            double m = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < layers; i++) m = Math.max(m, top[i]);
            return m;
        }

        /** Density at height y: positive in rock, clamped to [-1, 1]. */
        public double density(double y) {
            double best = -1;
            for (int i = 0; i < layers; i++) {
                double v = Math.min(Math.min(top[i] - y, y - bottom[i]), inside[i]);
                if (v > best) best = v;
            }
            return Math.max(-1, Math.min(1, best));
        }
    }

    private record Key(long seed, Settings s) {}

    /** A column per thread for {@link #biome} (called per biome quart). */
    private static final ThreadLocal<Column> SCRATCH = ThreadLocal.withInitial(Column::new);

    private static final ConcurrentHashMap<Key, Ribbons> CACHE = new ConcurrentHashMap<>();

    /** The Ribbons of a seed (cached; the settings are STARTUP config, so there is one per world). */
    public static Ribbons of(long seed, Settings s) {
        if (CACHE.size() > 16) CACHE.clear();
        return CACHE.computeIfAbsent(new Key(seed, s), k -> new Ribbons(k.seed(), k.s()));
    }

    private final long seed;
    private final Settings s;
    private final Simplex[] ridge = new Simplex[2], warpX = new Simplex[2], warpZ = new Simplex[2], riseN = new Simplex[2];
    private final Simplex[] crumbleN = new Simplex[2], notchN = new Simplex[2], overhangN = new Simplex[2];
    private final Simplex width, keelN;
    private final Rubble.Shape rubble;
    /** Farthest a loose chunk's rock reaches from its middle column, blocks. */
    private final double rubbleReach;

    private Ribbons(long seed, Settings s) {
        this.seed = seed;
        this.s = s;
        for (int i = 0; i < 2; i++) {
            long b = seed * 31 + i * 0x632BE59BD9B4E019L;
            ridge[i] = new Simplex(b ^ 0x1A2B3C4DL);
            warpX[i] = new Simplex(b ^ 0x5E6F7A8BL);
            warpZ[i] = new Simplex(b ^ 0x9C0D1E2FL);
            riseN[i] = new Simplex(b ^ 0x3F4E5D6CL);
            crumbleN[i] = new Simplex(b ^ 0x2B7E1516L);
            notchN[i] = new Simplex(b ^ 0x28AED2A6L);
            overhangN[i] = new Simplex(b ^ 0x452821E6L);
        }
        width = new Simplex(seed ^ 0x7B8C9DAEL);
        keelN = new Simplex(seed ^ 0x13579BDFL);
        rubble = s.rubble();
        rubbleReach = rubble.reach();
    }

    public Settings settings() {
        return s;
    }

    /**
     * How strongly End (x, z) lies in a Ribbon region, 0..1, {@code past} Overworld blocks past the nearest domain's
     * edge. 0 when Ribbons are off or the spot is too near a domain.
     */
    public double region(int x, int z, double past) {
        if (!s.enabled() || s.regionCover() <= 0 || past <= s.start() || past >= s.end()) return 0;
        double ramp = Math.min(1, Math.min(past - s.start(), s.end() - past) / Math.max(1, s.fade()));
        double rank = GroundMath.patchRank(seed ^ REGION_SALT, x, z, s.regionScale());
        double over = (rank - (1 - s.regionCover())) / Math.max(1e-3, s.regionRamp());
        if (over <= 0) return 0;
        return ramp * Math.min(1, over);
    }

    /** Whether the regional part alone could hold a ribbon here (cheap; skips the domain lookup when false). */
    public boolean mayHold(int x, int z) {
        return s.enabled() && s.regionCover() > 0 && GroundMath.patchRank(seed ^ REGION_SALT, x, z, s.regionScale()) > 1 - s.regionCover();
    }

    /** Fills {@code out} with the ribbons over End column (x, z), {@code past} Overworld blocks past the nearest domain's edge. */
    public void column(int x, int z, double past, Column out) {
        column(x, z, past, 1, out);
    }

    /**
     * As {@link #column(int, int, double, Column)}, with the strips thinned by {@code clear} (0..1: 0 where world gen
     * keeps the ground round a structure as it was, so the ribbons taper away before they reach it).
     */
    public void column(int x, int z, double past, double clear, Column out) {
        column(x, z, past, clear, null, out);
    }

    /**
     * Where each End column lies: its own distance past the nearest domain's edge and its own clearance, as world gen
     * passes them to {@link #column}. A column's connectivity chain ({@link #held}) reads the columns it passes through
     * with these, so it judges each one exactly as that column judges itself and the rock it keeps is always joined,
     * however fast the clearance ramps (round a structure) or the region fades.
     */
    public interface Field {
        double past(int x, int z);

        double clear(int x, int z);
    }

    /**
     * As {@link #column(int, int, double, double, Column)}, with {@code field} giving every other column's past and
     * clearance (null: taken as this column's, which is right only where neither changes).
     */
    public void column(int x, int z, double past, double clear, Field field, Column out) {
        out.clear();
        double cl = Math.max(0, Math.min(1, clear));
        if (region(x, z, past) * cl <= 0) return;
        for (int i = 0; i < 2; i++) {
            double strength = strength(i, x, z, past, cl);
            if (strength <= 0) continue;
            layer(i, x, z, past, cl, field, strength, out);
        }
    }

    /** How strongly layer {@code i} runs at (x, z), 0..1: its region, the second layer's patches, the clearance. */
    private double strength(int i, int x, int z, double past, double clear) {
        double reg = region(x, z, past) * clear;
        if (i == 0 || reg <= 0) return reg;
        return reg * Math.min(1, Math.max(0, (GroundMath.patchRank(seed ^ STACK_SALT, x, z, s.regionScale() / 2) - (1 - s.stackShare())) / Math.max(1e-3, s.stackRamp())));
    }

    /** Whether End (x, z) is Ribbon biome: within {@code biomeMargin} of a ribbon that is there (not of the line where one has broken off or thinned to nothing). */
    public boolean biome(int x, int z, double past) {
        if (region(x, z, past) <= 0) return false;
        Column c = SCRATCH.get();
        column(x, z, past, c);
        return c.strip < s.biomeMargin();
    }

    /** One strip's geometry at a point: its half width, the distance from its centre line and the way in toward it. */
    static final class Probe {
        double w, d, inX, inZ, sharp;
    }

    /**
     * The geometry of layer {@code i}'s strip at (x, z) with its width times {@code strength}; false when the point
     * lies more than {@code reach} blocks past the strip's smooth edge (or there is no strip near).
     */
    private boolean probe(int i, double x, double z, double strength, double reach, Probe p) {
        double L = s.ridgeScale() * (i == 0 ? 1 : 1.37);
        // the strip's width here: widthMin..widthMax along its length, breaking where the width noise dips low
        double u = width.noise(x / s.widthScale() + i * 17.3, z / s.widthScale());
        double w;
        if (u < -0.6) w = s.widthMin() * Math.max(0, (u + 1) / 0.4) - 1;
        else {
            double t = Math.min(1, (u + 0.6) / 1.6);
            w = s.widthMin() + (s.widthMax() - s.widthMin()) * t * t * (3 - 2 * t);
        }
        w *= strength * 0.5; // half the strip's width either side of its centre line
        if (w + reach <= 0) return false;
        double W = 2.3 * L;
        double wx = 0.55 * warpX[i].noise(x / W, z / W), wz = 0.55 * warpZ[i].noise(x / W, z / W);
        double px = x / L + wx, pz = z / L + wz;
        double n = ridge[i].noise(px, pz);
        // a strip needs |n| < (w + reach) |grad n|; the gradient of unit simplex rarely tops ~3.5 per noise unit, and
        // the warp stretches it by at most about 1.7
        if (Math.abs(n) > (w + reach) * 6.0 / L) return false;
        double h = 1.0 / L; // one block in noise units
        double nx = (ridge[i].noise(px + h, pz) - ridge[i].noise(px - h, pz)) / (2 * h);
        double nz = (ridge[i].noise(px, pz + h) - ridge[i].noise(px, pz - h)) / (2 * h);
        // per block, through the warp (2026-12-19): the warp squeezes and stretches the field by up to about half, so
        // without it a strip's distance (and so its width and edge) came out up to twice what it is in blocks
        double e = 16;
        double jxx = 1 / L + 0.55 * (warpX[i].noise((x + e) / W, z / W) - warpX[i].noise(x / W, z / W)) / e;
        double jxz = 0.55 * (warpX[i].noise(x / W, (z + e) / W) - warpX[i].noise(x / W, z / W)) / e;
        double jzx = 0.55 * (warpZ[i].noise((x + e) / W, z / W) - warpZ[i].noise(x / W, z / W)) / e;
        double jzz = 1 / L + 0.55 * (warpZ[i].noise(x / W, (z + e) / W) - warpZ[i].noise(x / W, z / W)) / e;
        double gx = nx * jxx + nz * jzx, gz = nx * jxz + nz * jzz;
        double gt = Math.sqrt(gx * gx + gz * gz), g = Math.max(gt, 0.4 / L); // per block
        double d = Math.abs(n) / g;
        p.w = w;
        p.d = d;
        // where the field lies nearly flat (a saddle, where a strip spreads into a wide slab) d is no distance in
        // blocks: the slab keeps its smooth edge there instead of crumbling
        p.sharp = gt / g;
        // a unit step toward the centre line (down the gradient of |n|)
        double sgn = -Math.signum(n) / g;
        p.inX = sgn * gx;
        p.inZ = sgn * gz;
        return d < w + reach;
    }

    /** How fully a strip of half width {@code w} crumbles, 0..1: narrow stretches crumble less, so they never wear to bits. */
    private double crumbleShare(Probe p) {
        return Math.max(0, Math.min(1, p.w / Math.max(1e-3, s.crumbleFull()))) * p.sharp * p.sharp;
    }

    /**
     * The crumbled edge's distance from the centre line at (x, z), for a strip of smooth half width {@code w}: worn in
     * and out by noise along the edge, and notched.
     */
    private double edge(int i, double x, double z, Probe p) {
        double w = p.w, k = crumbleShare(p);
        if (k <= 0) return w;
        // two octaves: the broad wander, and a finer one at a third of its scale that breaks up the grid's even steps
        double c = 0.75 * crumbleN[i].noise(x / s.crumbleScale(), z / s.crumbleScale())
                + 0.35 * crumbleN[i].noise(x * 3.0 / s.crumbleScale() + 57.1, z * 3.0 / s.crumbleScale() - 23.9);
        double nb = notchN[i].noise(x / s.notchScale() + 31.7, z / s.notchScale());
        double bite = Math.max(0, Math.min(1, (nb - s.notchAbove()) / 0.4));
        return Math.max(sound(p), w + k * (s.crumble() * c - s.notchDepth() * bite));
    }

    /**
     * Distance from the centre line within which nothing wears away, for a strip of smooth half width {@code w}: at
     * least {@link #SOUND_CORE} blocks (or the whole strip, if narrower), so the sound middle runs face to face along
     * the grid however the strip lies across it.
     */
    private double sound(Probe p) {
        return Math.max(Math.min(p.w, SOUND_CORE), p.w - crumbleShare(p) * (Math.max(0, s.crumble()) + Math.max(0, s.notchDepth())));
    }

    /**
     * Whether the strip's rock at column (x, z) holds on to the rest. Each column has a next column: its face
     * neighbour most nearly toward the centre line. A column inside the crumbled edge is rock if it is sound (nothing
     * can wear it away) or its next column is rock, so every column of rock is joined face to face, column by column,
     * to the sound middle of its strip, and a notch can't cut a speck off the edge. The chain is followed with each
     * column's own maths, so the answer is the same whichever column asks.
     */
    private boolean held(int i, int x, int z, double past, double clear, Field field, double reach, Probe p, Probe q) {
        if (p.d <= sound(p)) return true;
        int cx = x, cz = z;
        double inX = p.inX, inZ = p.inZ;
        for (int n = 0; n < 48; n++) {
            if (Math.abs(inX) >= Math.abs(inZ)) cx += inX >= 0 ? 1 : -1;
            else cz += inZ >= 0 ? 1 : -1;
            // each column of the chain at its own strength, from its own past and clearance, as it makes itself (with
            // this column's, a chain could keep a column that the clearance thins away when it asks itself, so the
            // rock beyond it would float)
            double qp = field == null ? past : field.past(cx, cz), qc = field == null ? clear : Math.max(0, Math.min(1, field.clear(cx, cz)));
            if (!probe(i, cx, cz, strength(i, cx, cz, qp, qc), reach, q)) return false;
            if (q.d >= edge(i, cx, cz, q) || q.w < s.minHalfWidth()) return false;
            if (q.d <= sound(q)) return true;
            inX = q.inX;
            inZ = q.inZ;
        }
        return false;
    }

    /**
     * How much of an overhang the edge has at (x, z), 0..1; negative (down to -1) just outside an overhang's stretch,
     * where the rock still reaches the shelf's level so the two join.
     */
    private double overhang(int i, double x, double z, Probe p) {
        double k = crumbleShare(p);
        if (k <= 0 || s.overhangReach() <= 0) return -2;
        double o = overhangN[i].noise(x / s.overhangScale() - 12.9, z / s.overhangScale());
        if (o <= s.overhangAbove()) return o > s.overhangAbove() - 0.45 ? -1 : -2;
        return k * Math.min(1, (o - s.overhangAbove()) / 0.2);
    }

    /** Layer {@code i}'s centre-line height at (x, z). */
    private double centreY(int i, double x, double z) {
        return s.baseY() + (i == 1 ? s.stackLift() : 0) + s.rise() * riseN[i].noise(x / s.riseScale(), z / s.riseScale())
                + 2.5 * riseN[i].noise(x / 70.0 + 40, z / 70.0);
    }

    private void layer(int i, int x, int z, double past, double clear, Field field, double strength, Column out) {
        double reach = Math.max(s.biomeMargin(), s.crumbleReach());
        Probe p = out.here;
        if (!probe(i, x, z, strength, reach, p)) return;
        double w = p.w, d = p.d;
        out.nearest = Math.min(out.nearest, d - w);
        if (w >= s.minHalfWidth()) out.strip = Math.min(out.strip, d - w);
        double we = edge(i, x, z, p);
        // a stretch narrower than minHalfWidth (where a strip breaks) ends bluntly instead of trailing off in a
        // dotted line of single blocks
        if (d < we && w >= s.minHalfWidth() && held(i, x, z, past, clear, field, reach, p, out.cell)) {
            double cy = centreY(i, x, z);
            double t = d / we;
            // a lens with a flat crown: the walk stays nearly level to its shoulder and the keel thins to the centre
            // line's height at the edge. Where an overhang runs, the rock under the last few blocks is cut back, so the
            // crown's edge juts out as a thin shelf over air.
            double top = cy + s.crown() * profile(t, s.crownShape());
            double oh = overhang(i, x, z, p), o = Math.max(0, oh);
            // the cut-back follows the broad wander of the edge only (not its fine crumble or notches), so the rock
            // under a shelf ends in an even line instead of single columns hanging among the shelf's
            double broad = Math.max(sound(p), w + crumbleShare(p) * s.crumble() * 0.75
                    * crumbleN[i].noise(x / (double) s.crumbleScale(), z / (double) s.crumbleScale()));
            double ws = Math.min(we, broad);
            double wb = o > 0 ? Math.max(sound(p), ws - o * s.overhangReach()) : we;
            // the keel follows that broad line too (never past the body's edge): a tongue of rock the fine crumble
            // leaves out past it is a thin slab, not a fin hanging under the strip
            double wk = Math.min(wb, ws);
            double hang = 0.6 + 0.4 * (0.5 + 0.5 * keelN.noise(x / 64.0 + i * 9.1, z / 64.0));
            double bottom;
            // the keel thins to nothing at the body's edge, never steeper than keelEdgeSlope, so a notch or a narrow
            // stretch shows a short face (about the crown's thickness), not a cut through the whole keel
            // every column of the strip holds a core slab CORE blocks thick round the centre line's height, so its
            // very edge is a rim of whole blocks and each column shares a block's height with the next one in (no
            // sliver that holds a lone block, or a block that only touches the strip at a corner)
            double half = CORE / 2;
            // the shelf's underside is level (set where the cut-back starts)
            double level = oh > -2 ? Math.max(cy, cy + s.crown() * profile(wb / we, s.crownShape()) - s.overhangThickness()) : cy;
            if (d < wb) {
                bottom = cy - Math.max(half, Math.min(s.keel() * hang * profile(d / wk, s.keelShape()), s.keelEdgeSlope() * Math.max(0, wk - d)));
                // and where a shelf runs, the rock behind it reaches the shelf's level too, so the two join face to face
                top = Math.max(top, Math.max(cy + half, oh > -2 ? level + CORE : cy));
            } else {
                // the shelf keeps the core's thickness where the crown drops away at the very edge
                bottom = level;
                top = Math.max(top, bottom + CORE);
            }
            if (top > s.topCap()) {
                bottom -= top - s.topCap(); // pressed under the cap it keeps its thickness
                top = s.topCap();
            }
            double mt = cy + s.crown(), mb = cy - s.keel() * hang;
            if (mt > s.topCap()) {
                mb -= mt - s.topCap();
                mt = s.topCap();
            }
            int k = out.add(top, bottom, we - d, false);
            if (k >= 0) {
                out.body[k] = broad - d;
                out.bodyHalf[k] = broad;
                out.midTop[k] = mt;
                out.midBottom[k] = mb;
            }
        }
        // loose chunks a few blocks off the edge: only past the edge, and only where the strip is at full strength at the lump's middle
        if (s.chunkChance() <= 0 || d < we + s.chunkGapMin() - 0.5) return;
        if (d > w + reach) return;
        chunks(i, x, z, past, clear, field, out);
    }

    /**
     * The loose chunks of layer {@code i} that cover column (x, z): each a lump of rubble ({@link Rubble}), one interval
     * of rock per lobe.
     */
    private void chunks(int i, int x, int z, double past, double clear, Field field, Column out) {
        int cell = Math.max(2, s.chunkCell());
        double reach = rubbleReach;
        int c0x = Math.floorDiv((int) Math.floor(x - reach), cell), c1x = Math.floorDiv((int) Math.ceil(x + reach), cell);
        int c0z = Math.floorDiv((int) Math.floor(z - reach), cell), c1z = Math.floorDiv((int) Math.ceil(z + reach), cell);
        long salt = seed ^ CHUNK_SALT ^ (i * 0x9E3779B97F4A7C15L);
        Probe q = out.cell;
        Rubble.Lump lump = out.lump;
        double[] span = out.span;
        for (int gx = c0x; gx <= c1x; gx++)
            for (int gz = c0z; gz <= c1z; gz++) {
                if (GroundMath.unit(salt, gx, 0, gz) >= s.chunkChance()) continue;
                // the chunk's middle is a block's column (so its middle column always holds two blocks)
                int mx = gx * cell + (int) Math.floor(GroundMath.unit(salt, gx, 1, gz) * cell);
                int mz = gz * cell + (int) Math.floor(GroundMath.unit(salt, gx, 2, gz) * cell);
                if ((x - mx) * (double) (x - mx) + (z - mz) * (double) (z - mz) > reach * reach) continue;
                // where the chunk lies off its strip, decided at its middle (with the strip at full strength), so the
                // whole chunk is kept or dropped as one
                if (!probe(i, mx, mz, 1, s.crumbleReach(), q)) continue;
                double mp = field == null ? past : field.past(mx, mz), mc = field == null ? clear : Math.max(0, Math.min(1, field.clear(mx, mz)));
                if (strength(i, mx, mz, mp, mc) < s.chunkStrength()) continue;
                if (crumbleShare(q) < 0.999) continue;
                double yc = centreY(i, mx, mz) + s.crown() * 0.5 - GroundMath.unit(salt, gx, 4, gz) * s.chunkDrop();
                Rubble.make(salt, gx, gz, mx, mz, yc, rubble, lump);
                double gap = q.d - edge(i, mx, mz, q) - lump.extent;
                if (gap < s.chunkGapMin() || gap > s.chunkGapMax()) continue;
                // the whole lump under the cap, or none of it (top of a lobe: its middle, top, rough and the tilt across it)
                if (yc + lumpTop(lump) > s.topCap()) continue;
                // layer 0's rubble leaves the last slot free, so a crowded column never loses layer 1's strip to it
                int room = MAX_INTERVALS - (i == 0 ? 1 : 0);
                for (int k = 0; k < lump.n && out.layers < room; k++)
                    if (Rubble.span(lump, k, x, z, span)) {
                        int at = out.add(span[0], span[1], span[2], true);
                        if (at < 0) continue;
                        out.lumpX[at] = lump.mx;
                        out.lumpZ[at] = lump.mz;
                        out.lumpY[at] = lump.my;
                        out.lumpExtent[at] = lump.extent;
                    }
            }
    }

    /** Highest a lump's rock rises over its middle height, blocks (a bound). */
    private double lumpTop(Rubble.Lump l) {
        double tilt = Math.hypot(l.tx, l.tz) * l.extent, top = 0;
        for (int k = 0; k < l.n; k++) top = Math.max(top, l.h[k] + l.up[k] + Math.max(0, s.chunkRough()));
        return top + tilt;
    }
}
