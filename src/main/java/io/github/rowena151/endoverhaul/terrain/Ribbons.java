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
    private static final long REGION_SALT = 0x5851F42D4C957F2DL, STACK_SALT = 0x2545F4914F6CDD1DL;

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
     */
    public record Settings(boolean enabled, double start, double fade, double end, int regionScale, double regionCover, int ridgeScale, double widthMin,
            double widthMax, int widthScale, double baseY, double rise, int riseScale, double crown, double keel, double stackShare,
            double stackLift, double biomeMargin, double topCap, double regionRamp, double stackRamp, double islandMerge, double crownShape, double keelShape) {
        public static final Settings DEFAULT = new Settings(true, 120, 120, 820, 1400, 0.35, 420, 3, 20, 260, 66, 14, 520, 3, 10, 0.5, 28, 6, 122, 0.06, 0.08, 8, 0.2, 2.0);
        public static final Settings NONE = new Settings(false, 120, 120, 820, 1400, 0, 420, 3, 20, 260, 66, 14, 520, 3, 10, 0.5, 28, 6, 122, 0.06, 0.08, 8, 0.2, 2.0);
    }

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

    /** One column of ribbon: up to two layers. Mutable so a world-gen thread can reuse one per column. */
    public static final class Column {
        public final double[] top = new double[2], bottom = new double[2], inside = new double[2];
        public int layers;
        /** Least distance to a layer's edge minus its width (negative inside a strip): what the biome reads. */
        public double nearest = Double.POSITIVE_INFINITY;

        public void clear() {
            layers = 0;
            nearest = Double.POSITIVE_INFINITY;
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
    private final Simplex width, keelN;

    private Ribbons(long seed, Settings s) {
        this.seed = seed;
        this.s = s;
        for (int i = 0; i < 2; i++) {
            long b = seed * 31 + i * 0x632BE59BD9B4E019L;
            ridge[i] = new Simplex(b ^ 0x1A2B3C4DL);
            warpX[i] = new Simplex(b ^ 0x5E6F7A8BL);
            warpZ[i] = new Simplex(b ^ 0x9C0D1E2FL);
            riseN[i] = new Simplex(b ^ 0x3F4E5D6CL);
        }
        width = new Simplex(seed ^ 0x7B8C9DAEL);
        keelN = new Simplex(seed ^ 0x13579BDFL);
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
        out.clear();
        double reg = region(x, z, past) * Math.max(0, Math.min(1, clear));
        if (reg <= 0) return;
        double stack = Math.min(1, Math.max(0, (GroundMath.patchRank(seed ^ STACK_SALT, x, z, s.regionScale() / 2) - (1 - s.stackShare())) / Math.max(1e-3, s.stackRamp())));
        for (int i = 0; i < 2; i++) {
            double strength = i == 0 ? reg : reg * stack;
            if (strength <= 0) continue;
            layer(i, x, z, strength, out);
        }
    }

    /** Whether End (x, z) is Ribbon biome: within {@code biomeMargin} of a ribbon. */
    public boolean biome(int x, int z, double past) {
        if (region(x, z, past) <= 0) return false;
        Column c = SCRATCH.get();
        column(x, z, past, c);
        return c.nearest < s.biomeMargin();
    }

    private void layer(int i, int x, int z, double strength, Column out) {
        double L = s.ridgeScale() * (i == 0 ? 1 : 1.37);
        // the strip's width here: widthMin..widthMax along its length, breaking where the width noise dips low
        double u = width.noise(x / (double) s.widthScale() + i * 17.3, z / (double) s.widthScale());
        double w;
        if (u < -0.6) w = s.widthMin() * Math.max(0, (u + 1) / 0.4) - 1;
        else {
            double t = Math.min(1, (u + 0.6) / 1.6);
            w = s.widthMin() + (s.widthMax() - s.widthMin()) * t * t * (3 - 2 * t);
        }
        w *= strength * 0.5; // half the strip's width either side of its centre line
        double margin = s.biomeMargin();
        if (w + margin <= 0) return;
        double wx = 0.55 * warpX[i].noise(x / (2.3 * L), z / (2.3 * L)), wz = 0.55 * warpZ[i].noise(x / (2.3 * L), z / (2.3 * L));
        double px = x / L + wx, pz = z / L + wz;
        double n = ridge[i].noise(px, pz);
        // a strip needs |n| < (w + margin) |grad n|; the gradient of unit simplex rarely tops ~3.5 per noise unit
        if (Math.abs(n) > (w + margin) * 3.5 / L) return;
        double h = 1.0 / L; // one block in noise units
        double gx = (ridge[i].noise(px + h, pz) - ridge[i].noise(px - h, pz)) / 2;
        double gz = (ridge[i].noise(px, pz + h) - ridge[i].noise(px, pz - h)) / 2;
        double g = Math.max(Math.sqrt(gx * gx + gz * gz), 0.4 / L); // per block
        double d = Math.abs(n) / g;
        out.nearest = Math.min(out.nearest, d - w);
        if (d >= w) return;
        double t = d / w;
        double cy = s.baseY() + (i == 1 ? s.stackLift() : 0) + s.rise() * riseN[i].noise(x / (double) s.riseScale(), z / (double) s.riseScale())
                + 2.5 * riseN[i].noise(x / 70.0 + 40, z / 70.0);
        // a lens: the crown rounds over (an ellipse) and the keel thins to the same line at the edge, so the strip's
        // thickness falls continuously to nothing there and the density has no hard in/out step at its edge
        double top = cy + s.crown() * profile(t, s.crownShape());
        double hang = 0.6 + 0.4 * (0.5 + 0.5 * keelN.noise(x / 64.0 + i * 9.1, z / 64.0));
        double bottom = cy - s.keel() * hang * profile(t, s.keelShape());
        if (top > s.topCap()) {
            bottom -= top - s.topCap(); // pressed under the cap it keeps its thickness
            top = s.topCap();
        }
        int k = out.layers++;
        out.top[k] = top;
        out.bottom[k] = bottom;
        out.inside[k] = w - d;
    }
}
