package io.github.rowena151.endoverhaul.terrain;

/**
 * The Inverted Shelf's hanging range (1.0.0), as pure maths: under a big island in an Inverted Shelf patch the underside
 * hangs far below the vanilla bottom in flat, downward-facing terraces (the island's ground, mirrored), and a range of
 * stepped spires hangs from it, each narrowing tier by tier to a one-block needle. Some spires carry thin shelves of
 * rock that jut out past the tier above, so their tops are ledges you can stand on. No Minecraft types: a function of
 * the seed and the block position (plus the island height and radius world gen already has), so any world-gen thread
 * gets the same answer.
 *
 * <p>Every column reduces to at most one interval of hanging rock plus a few thin shelves, so the density is answered
 * from a y-range check, as the V1-J keels are. Everything only adds rock under the island; its top stays as it was.
 */
public final class InvertedShelf {
    /**
     * Every number the hanging range uses. Blocks and vanilla island-height units ({@code f}) unless noted.
     *
     * @param enabled      whether the range hangs at all (off: the patches keep their biome but no new rock)
     * @param edgeRamp     patch-rank units over which the range grows in from a patch's edge (smaller: sharper)
     * @param minRadius    islands smaller than this (radius) hang nothing
     * @param fullRadius   islands this big or bigger hang fully; between, the range grows with the island
     * @param rimF         island height where hanging starts (the thin rim hangs nothing)
     * @param baseMax      deepest the terraced underside hangs below the vanilla bottom
     * @param baseStep     height of one downward step of the underside (1: rolling ground a flipped player can walk)
     * @param baseJagScale size of the patches where the underside hangs deeper or shallower
     * @param spireCell    grid that may hold one spire per cell
     * @param spireChance  chance per cell of a spire
     * @param spireMinR    least radius of a spire's top tier
     * @param spireMaxR    greatest radius of a spire's top tier
     * @param spireMinLen  shortest spire under the underside
     * @param spireMaxLen  longest spire under the underside
     * @param tierHeight   height of one tier of a spire
     * @param shelfChance  chance a spire carries shelves
     * @param shelfEvery   tiers between a spire's shelves
     * @param shelfOut     how far a shelf juts out past its tier
     * @param shelfThick   thickness of a shelf
     * @param floor        nothing hangs below this y (the void-tear sea lies at -56)
     * @param thickExp     exponent of the island's thickness curve (rim to plateau); under 1 thickens it quickly
     * @param thinDepth    share of the underside's depth a thin island still hangs (the rest grows with thickness)
     * @param jagShare     share of the underside's depth the jag noise takes away at its shallowest
     * @param thinSpire    share of the spires' length a thin island still hangs (the rest grows with thickness)
     * @param fadeRadius   share of a spire's radius left where the range fades out (the rest grows with strength)
     * @param reachUp      blocks the hanging rock reaches up into the island past its vanilla bottom (one piece of rock)
     * @param shelfTaper   share of {@code shelfOut} a spire's deepest shelf loses (shelves narrow down the spire)
     * @param innerF       island height past which the range hangs fully; from {@code rimF} in to here it grows from nothing, so
     *                     toward the island's edge the spires shrink and go and a bare, smooth lip is left to walk round
     */
    public record Settings(boolean enabled, double edgeRamp, double minRadius, double fullRadius, double rimF, double baseMax, double baseStep,
            int baseJagScale, int spireCell, double spireChance, double spireMinR, double spireMaxR, double spireMinLen, double spireMaxLen,
            double tierHeight, double shelfChance, int shelfEvery, double shelfOut, double shelfThick, double floor, double thickExp, double thinDepth,
            double jagShare, double thinSpire, double fadeRadius, double reachUp, double shelfTaper, double innerF) {
        public static final Settings DEFAULT = new Settings(true, 0.05, 18, 32, 10, 13, 1, 40, 20, 0.7, 3, 7, 14, 42, 3, 0.5, 3, 2.5, 2, -36,
                0.7, 0.4, 0.75, 0.5, 0.5, 3, 0.4, 34);

        /** Farthest a spire's rock reaches from its axis. */
        public double reach() {
            return spireMaxR + shelfOut + 1;
        }
    }

    private final long seed;
    private final Settings s;
    private final Simplex jag;

    private record Key(long seed, Settings s) {}

    private static final java.util.concurrent.ConcurrentHashMap<Key, InvertedShelf> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    public static InvertedShelf of(long seed, Settings s) {
        if (CACHE.size() > 16) CACHE.clear();
        return CACHE.computeIfAbsent(new Key(seed, s), k -> new InvertedShelf(k.seed(), k.s()));
    }

    private InvertedShelf(long seed, Settings s) {
        this.seed = seed;
        this.s = s;
        jag = new Simplex(seed ^ 0x4CF5AD432745937FL);
    }

    public Settings settings() {
        return s;
    }

    /** Most shelves a column keeps. */
    public static final int MAX_SHELVES = 3;

    /** One column of hanging rock. Mutable so a world-gen thread can reuse one per column. */
    public static final class Column {
        /** Rock from {@code bottom} up to {@code top} (top below bottom: none). */
        public double top = -1e9, bottom = 1e9;
        public int shelves;
        public final double[] shelfTop = new double[MAX_SHELVES], shelfBottom = new double[MAX_SHELVES];
        /** The terraced underside's bottom here (before spires), for tests and the decoration. */
        public double base = 1e9;
        /** The range's strength here (0..1: patch, clearance and island size together); 0 where nothing hangs. */
        public double strength;

        public void clear() {
            strength = 0;
            top = -1e9;
            bottom = 1e9;
            base = 1e9;
            shelves = 0;
        }

        public boolean any() {
            return top > bottom;
        }

        public double minY() {
            double lo = top > bottom ? bottom : Double.POSITIVE_INFINITY;
            for (int i = 0; i < shelves; i++) lo = Math.min(lo, shelfBottom[i]);
            return lo;
        }

        public double maxY() {
            return top > bottom ? top : shelves > 0 ? shelfTop[0] : Double.NEGATIVE_INFINITY;
        }
    }

    /** A spire hanging from the underside: axis at (x, z), top-tier radius {@code r}, {@code tiers} tiers, shelves or not. */
    public record Spire(double x, double z, double r, int tiers, boolean shelves) {}

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /**
     * The spire of grid cell (ci, cj), or null, where the column's range strength is {@code k} (0..1: patch, island size
     * and thickness together). Spires are longer where the island is thicker and the patch deeper.
     */
    public Spire spire(int ci, int cj, double k) {
        long h = mix(mix(seed ^ 0x7A3C9E1B5D2F4086L) + ci * 0x9E3779B97F4A7C15L + cj * 0xC2B2AE3D27D4EB4FL);
        if (unit(h) >= s.spireChance()) return null;
        int cell = Math.max(4, s.spireCell());
        double edge = Math.min(cell / 2.0 - 0.5, 2);
        double x = ci * cell + edge + unit(mix(h + 1)) * (cell - 2 * edge), z = cj * cell + edge + unit(mix(h + 2)) * (cell - 2 * edge);
        double r = s.spireMinR() + (Math.max(s.spireMinR(), s.spireMaxR()) - s.spireMinR()) * unit(mix(h + 3));
        double len = (s.spireMinLen() + (Math.max(s.spireMinLen(), s.spireMaxLen()) - s.spireMinLen()) * unit(mix(h + 4))) * k;
        int tiers = (int) Math.floor(len / Math.max(1, s.tierHeight()));
        if (tiers < 2) return null;
        r *= s.fadeRadius() + (1 - s.fadeRadius()) * k;
        // the axis on a block's centre, so the last tier is a one-block needle
        return new Spire(Math.floor(x) + 0.5, Math.floor(z) + 0.5, r, tiers, unit(mix(h + 5)) < s.shelfChance());
    }

    /** Radius of tier {@code t} (0 at the top) of a spire: narrowing evenly to a one-block needle at the last tier. */
    static double tierRadius(Spire sp, int t) {
        return 0.5 + (sp.r() - 0.5) * (1 - t / (double) Math.max(1, sp.tiers() - 1));
    }

    /**
     * Fills {@code out} for End column (x, z) under an island of height value {@code f} (vanilla units) and radius
     * {@code radius}, in a patch {@code strength} deep (0..1, already faded in from the patch's edge and kept clear of
     * structures). {@code out} is cleared first.
     */
    public void column(int x, int z, double f, double radius, double strength, Column out) {
        out.clear();
        if (!s.enabled() || strength <= 0 || f <= Math.max(8.5, s.rimF())) return;
        double size = smooth((radius - s.minRadius()) / Math.max(1, s.fullRadius() - s.minRadius()));
        double k = strength * size;
        if (k <= 0.02) return;
        double inner = smooth((f - s.rimF()) / Math.max(1, s.innerF() - s.rimF()));
        double vb = TallTerrain.vanillaBottom(f);
        if (Double.isNaN(vb)) return;
        double thick = Math.pow(Math.min(1, (f - s.rimF()) / Math.max(1, 80 - s.rimF())), s.thickExp());
        double j = 0.5 + 0.5 * jag.noise(x / (double) Math.max(1, s.baseJagScale()), z / (double) Math.max(1, s.baseJagScale()));
        double step = Math.max(1, s.baseStep());
        double depth = s.baseMax() * k * (s.thinDepth() + (1 - s.thinDepth()) * thick) * (1 - s.jagShare() + s.jagShare() * j) * inner;
        // the underside's ground, mirrored: rolling in steps a flipped player can walk
        double base = Math.floor((vb - depth) / step) * step;
        if (base > vb - 1) base = vb - 1;
        out.strength = k;
        out.top = vb + s.reachUp(); // reaches into the island, so the range is one piece of rock with it
        out.base = base;
        double bottom = base - 0.5;
        // the spires of the cells round the column (and their shelves)
        double kk = k * (s.thinSpire() + (1 - s.thinSpire()) * thick) * inner;
        int cell = Math.max(4, s.spireCell());
        double reach = s.reach();
        double th = Math.max(1, s.tierHeight());
        for (int ci = Math.floorDiv((int) Math.floor(x - reach), cell); ci <= Math.floorDiv((int) Math.ceil(x + reach), cell); ci++)
            for (int cj = Math.floorDiv((int) Math.floor(z - reach), cell); cj <= Math.floorDiv((int) Math.ceil(z + reach), cell); cj++) {
                Spire sp = spire(ci, cj, kk);
                if (sp == null) continue;
                double d = Math.hypot(x + 0.5 - sp.x(), z + 0.5 - sp.z());
                if (d > sp.r() + s.shelfOut() + 0.5) continue;
                // the deepest tier still as wide as d
                int deepest = -1;
                for (int t = 0; t < sp.tiers(); t++) {
                    if (tierRadius(sp, t) < d) break;
                    deepest = t;
                }
                if (deepest >= 0) bottom = Math.min(bottom, base - (deepest + 1) * th - 0.5);
                if (!sp.shelves()) continue;
                for (int t = Math.max(1, s.shelfEvery()); t < sp.tiers() - 1; t += Math.max(1, s.shelfEvery())) {
                    double rs = tierRadius(sp, t) + s.shelfOut() * (1 - s.shelfTaper() * t / (double) sp.tiers());
                    if (d > rs || d <= tierRadius(sp, t)) continue;
                    double top = base - t * th - 0.5;
                    addShelf(out, top, top - Math.max(1, s.shelfThick()));
                }
            }
        out.bottom = Math.max(s.floor() + 0.5, bottom);
        // shelves under the floor or inside the solid rock go
        int n = 0;
        for (int i = 0; i < out.shelves; i++) {
            if (out.shelfBottom[i] < s.floor() || out.shelfBottom[i] >= out.bottom - 0.01 && out.shelfTop[i] <= out.top + 0.01) continue;
            out.shelfTop[n] = out.shelfTop[i];
            out.shelfBottom[n] = out.shelfBottom[i];
            n++;
        }
        out.shelves = n;
    }

    private static void addShelf(Column out, double top, double bottom) {
        for (int i = 0; i < out.shelves; i++)
            if (Math.abs(out.shelfTop[i] - top) < 0.01) return;
        if (out.shelves < MAX_SHELVES) {
            out.shelfTop[out.shelves] = top;
            out.shelfBottom[out.shelves] = bottom;
            out.shelves++;
        }
    }

    /** Density at height y in a column {@link #column} filled: positive in rock, clamped to [-1, 1]. */
    public static double density(Column c, int y) {
        double best = -1;
        if (c.top > c.bottom && y >= c.bottom - 1 && y <= c.top + 1) best = Math.min(y - c.bottom, c.top - y);
        for (int i = 0; i < c.shelves; i++)
            if (y >= c.shelfBottom[i] - 1 && y <= c.shelfTop[i] + 1) best = Math.max(best, Math.min(y - c.shelfBottom[i], c.shelfTop[i] - y));
        return Math.max(-1, Math.min(1, best));
    }
}
