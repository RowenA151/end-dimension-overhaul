package io.github.rowena151.endoverhaul.terrain;

import io.github.rowena151.endoverhaul.ground.GroundMath;

/**
 * Loose rubble off a Ribbon's edge (2026-12-19, the chunks): a lump is a cluster of one to three overlapping lobes, each
 * a squashed blob with a rounded top and a tapered underside (a little floating island), its outline worn in and out by
 * a few random harmonics round its middle, the whole lump tilted on a random plane. Pure maths, a function of the salt
 * and the lump's grid cell only, so every world-gen thread makes the same lump; no Minecraft types.
 *
 * <p>Every column a lobe covers holds a core {@link #CORE} blocks thick round the lobe's (tilted) middle height, and a
 * second lobe's middle sits inside the first lobe's rock at its own middle column, so a lump is always one piece.
 */
public final class Rubble {
    private Rubble() {}

    /** Thickness of rock every column of a lobe holds round its middle height: over a block, so it always holds one. */
    public static final double CORE = 1.2;

    /** Most lobes in a lump. */
    public static final int MAX_LOBES = 3;

    /** Most a lobe is stretched along its long axis (its outline is never smaller than its radius). */
    public static final double MAX_STRETCH = 1.35;

    /** Second and third lobes: their radius over the first's, and their middle's distance from it over its radius. */
    static final double LOBE_R_MIN = 0.55, LOBE_R_MAX = 0.8, LOBE_OFF_MIN = 0.55, LOBE_OFF_MAX = 0.85;

    /** Smallest second or third lobe's radius, blocks (or the first lobe's least radius, if smaller): no 3x3 towers. */
    static final double LOBE_R_FLOOR = 1.8;

    /**
     * The rubble's shape: every number is a {@code terrain.ribbons} config value.
     *
     * @param minR      smallest first lobe's radius, blocks
     * @param maxR      largest first lobe's radius, blocks
     * @param lobes     most lobes in a lump (1..3)
     * @param jag       how far the outline juts out past the radius, a share of it (0: round), and how far the top's
     *                  high point sits off the middle (the same share)
     * @param tilt      steepest a lump's tilt, blocks up per block across
     * @param flatness  a lobe's rounded top's height over its radius (at least a block)
     * @param depth     a lobe's underside's depth over its radius (at least a block)
     * @param taper     how sharply the underside narrows to its point: 1 a cone, over 1 a pointier keel
     * @param rough     blocks each column's top and underside may stand proud of the smooth lobe
     * @param topShape  how a lobe's top falls from its middle to its rim: its height is {@code (1 - t)^topShape}, under
     *                  1 a rounded mound that slopes all the way across (a dome's flat middle stood up as a box on top)
     */
    public record Shape(double minR, double maxR, int lobes, double jag, double tilt, double flatness, double depth, double taper, double rough, double topShape) {
        /** Farthest a lump's rock reaches from its middle column, blocks (horizontally). */
        public double reach() {
            double r = Math.max(minR, maxR), out = r * (1 + Math.max(0, jag)) * MAX_STRETCH;
            if (lobes > 1) {
                double rk = Math.max(r * LOBE_R_MAX, Math.min(Math.min(minR, maxR), LOBE_R_FLOOR));
                out = Math.max(out, r * LOBE_OFF_MAX + 0.71 + rk * (1 + Math.max(0, jag)) * MAX_STRETCH);
            }
            return out;
        }
    }

    /** One lump's lobes. Mutable so a world-gen thread can reuse one (one per column scratch). */
    public static final class Lump {
        public int n;
        /** Each lobe's middle column, its height over the lump's middle (before the tilt), radius, top and underside. */
        public final int[] x = new int[MAX_LOBES], z = new int[MAX_LOBES];
        public final double[] h = new double[MAX_LOBES], r = new double[MAX_LOBES], up = new double[MAX_LOBES], down = new double[MAX_LOBES];
        final double[] ax = new double[MAX_LOBES], az = new double[MAX_LOBES], stretch = new double[MAX_LOBES];
        final double[] p1 = new double[MAX_LOBES], p2 = new double[MAX_LOBES], p3 = new double[MAX_LOBES];
        /** Each lobe's two rolling waves over its top and underside: direction (as an angle), wavenumber and phases. */
        final double[] wa = new double[MAX_LOBES], wb = new double[MAX_LOBES], ka = new double[MAX_LOBES], kb = new double[MAX_LOBES],
                qa = new double[MAX_LOBES], qb = new double[MAX_LOBES], qc = new double[MAX_LOBES], qd = new double[MAX_LOBES];
        /** Each lobe's apex: the high point of its top, shifted off its middle so one side stands as a broken face. */
        final double[] apexX = new double[MAX_LOBES], apexZ = new double[MAX_LOBES];
        /** The lump's middle column and height, and its tilt (blocks up per block along x and z). */
        public int mx, mz;
        public double my, tx, tz;
        /** Farthest this lump's rock reaches from its middle column, blocks. */
        public double extent;
        Shape shape;
        final double[] scratch = new double[3];

        /** How far this lump's rock reaches from its middle column in the direction (ux, uz), a unit vector, blocks. */
        public double edge(double ux, double uz) {
            for (double d = Math.ceil(extent); d > 0; d -= 0.5)
                for (int k = 0; k < n; k++)
                    if (span(this, k, mx + (int) Math.round(ux * d), mz + (int) Math.round(uz * d), scratch)) return d;
            return 0;
        }
    }

    /**
     * Fills {@code out} with the lump of grid cell (gx, gz) whose first lobe's middle is column (mx, mz) at height my.
     */
    public static void make(long salt, int gx, int gz, int mx, int mz, double my, Shape s, Lump out) {
        out.shape = s;
        out.mx = mx;
        out.mz = mz;
        out.my = my;
        double minR = Math.min(s.minR(), s.maxR()), maxR = Math.max(s.minR(), s.maxR());
        double r0 = minR + u(salt, gx, gz, 10) * (maxR - minR);
        double tiltAng = u(salt, gx, gz, 11) * 2 * Math.PI, slope = Math.max(0, s.tilt()) * u(salt, gx, gz, 12);
        out.tx = slope * Math.cos(tiltAng);
        out.tz = slope * Math.sin(tiltAng);
        int lobes = Math.max(1, Math.min(MAX_LOBES, s.lobes()));
        out.n = 1 + (int) Math.min(lobes - 1, Math.floor(u(salt, gx, gz, 13) * lobes));
        lobe(out, 0, mx, mz, 0, r0, salt, gx, gz);
        out.extent = r0 * (1 + Math.max(0, s.jag())) * out.stretch[0];
        double[] span = out.scratch;
        for (int k = 1; k < out.n; k++) {
            double a = u(salt, gx, gz, 20 + k) * 2 * Math.PI;
            double off = r0 * (LOBE_OFF_MIN + (LOBE_OFF_MAX - LOBE_OFF_MIN) * u(salt, gx, gz, 30 + k));
            int lx = mx + (int) Math.round(Math.cos(a) * off), lz = mz + (int) Math.round(Math.sin(a) * off);
            double rk = Math.max(Math.min(minR, LOBE_R_FLOOR), r0 * (LOBE_R_MIN + (LOBE_R_MAX - LOBE_R_MIN) * u(salt, gx, gz, 40 + k)));
            // its middle sits inside the first lobe's rock at that column (or on the lump's middle plane where the first
            // lobe doesn't reach), so the two share a block there and the lump is one piece
            double hk = 0;
            if (spanFlat(out, 0, lx, lz, span)) {
                double lo = span[1] + CORE / 2, hi = span[0] - CORE / 2;
                // low in the first lobe's rock: the lump spreads out sideways and hangs lower there, instead of a small
                // lobe standing on its top like a box
                if (hi > lo) hk = lo + (hi - lo) * (0.1 + 0.35 * u(salt, gx, gz, 50 + k));
            }
            lobe(out, k, lx, lz, hk, rk, salt, gx, gz);
            out.extent = Math.max(out.extent, Math.hypot(lx - mx, lz - mz) + rk * (1 + Math.max(0, s.jag())) * out.stretch[k]);
        }
    }

    private static void lobe(Lump l, int k, int x, int z, double h, double r, long salt, int gx, int gz) {
        Shape s = l.shape;
        l.x[k] = x;
        l.z[k] = z;
        l.h[k] = h;
        l.r[k] = r;
        l.up[k] = Math.max(1, r * s.flatness());
        l.down[k] = Math.max(1, r * s.depth());
        double ang = u(salt, gx, gz, 60 + k) * Math.PI;
        l.ax[k] = Math.cos(ang);
        l.az[k] = Math.sin(ang);
        l.stretch[k] = 1 + (MAX_STRETCH - 1) * u(salt, gx, gz, 70 + k);
        l.p1[k] = u(salt, gx, gz, 80 + k) * 2 * Math.PI;
        l.p2[k] = u(salt, gx, gz, 90 + k) * 2 * Math.PI;
        l.p3[k] = u(salt, gx, gz, 100 + k) * 2 * Math.PI;
        l.wa[k] = u(salt, gx, gz, 110 + k) * Math.PI;
        l.wb[k] = l.wa[k] + Math.PI / 3 + u(salt, gx, gz, 120 + k) * Math.PI / 3;
        l.ka[k] = 2 * Math.PI / (WAVE_MIN + (WAVE_MAX - WAVE_MIN) * u(salt, gx, gz, 130 + k));
        l.kb[k] = 2 * Math.PI / (WAVE_MIN + (WAVE_MAX - WAVE_MIN) * u(salt, gx, gz, 140 + k));
        l.qa[k] = u(salt, gx, gz, 150 + k) * 2 * Math.PI;
        l.qb[k] = u(salt, gx, gz, 160 + k) * 2 * Math.PI;
        l.qc[k] = u(salt, gx, gz, 170 + k) * 2 * Math.PI;
        l.qd[k] = u(salt, gx, gz, 180 + k) * 2 * Math.PI;
        double aa = u(salt, gx, gz, 190 + k) * 2 * Math.PI, shift = Math.max(0, s.jag()) * r * u(salt, gx, gz, 200 + k);
        l.apexX[k] = shift * Math.cos(aa);
        l.apexZ[k] = shift * Math.sin(aa);
    }

    /** Wavelengths (blocks) of the rolling waves that roughen a lobe's top and underside: a few blocks, so the surface
     * rolls in short slopes instead of standing in single-column pillars. */
    static final double WAVE_MIN = 2.5, WAVE_MAX = 4.5;

    /** Blocks round a lobe's apex over which its top stays level: a crest a few columns across, never a lone block. */
    static final double APEX_FLAT = 1.5;

    private static double u(long salt, int gx, int gz, int k) {
        return GroundMath.unit(salt, gx, k, gz);
    }

    /**
     * How far lobe k's outline lies from its middle in the direction {@code theta} (in the lobe's own frame), over its
     * radius: 1 plus a share of {@code jag} from three harmonics, so the outline bulges and dents but never falls
     * inside the radius (the lump keeps its size).
     */
    public static double outline(double theta, double jag, double p1, double p2, double p3) {
        double hmx = 0.5 * Math.cos(2 * theta + p1) + 0.3 * Math.cos(3 * theta + p2) + 0.2 * Math.cos(5 * theta + p3); // -1..1
        return 1 + Math.max(0, jag) * (0.5 + 0.5 * hmx);
    }

    /**
     * Lobe k's rock at column (x, z): {top, bottom, inside} into {@code out} (absolute heights, tilt included; inside is
     * blocks in from its outline); false when the column lies outside the lobe.
     */
    public static boolean span(Lump l, int k, int x, int z, double[] out) {
        if (!spanFlat(l, k, x, z, out)) return false;
        double ty = l.my + l.tx * (x - l.mx) + l.tz * (z - l.mz);
        out[0] += ty;
        out[1] += ty;
        return true;
    }

    /** As {@link #span}, the heights over the lump's middle plane (no tilt, no middle height). */
    static boolean spanFlat(Lump l, int k, int x, int z, double[] out) {
        Shape s = l.shape;
        double dx = x - l.x[k], dz = z - l.z[k];
        double along = (dx * l.ax[k] + dz * l.az[k]) / l.stretch[k], across = -dx * l.az[k] + dz * l.ax[k];
        double dist = Math.sqrt(along * along + across * across);
        double rr = l.r[k] * (dist < 1e-9 ? 1 : outline(Math.atan2(across, along), s.jag(), l.p1[k], l.p2[k], l.p3[k]));
        double t = dist / rr;
        if (t >= 1) return false;
        // the top falls away from the apex (off the middle by up to jag x radius), so the lump is lopsided: a long slope
        // one way and a short broken face the other, not a stepped pyramid round its middle column
        // (never nearer the apex than a block and a half, so the high point is a little crest of several columns, not
        // one lone block standing on top like a chimney)
        double ra = l.r[k] * (1 + Math.max(0, s.jag()));
        double ta = Math.min(1, Math.max(APEX_FLAT, Math.hypot(dx - l.apexX[k], dz - l.apexZ[k])) / ra);
        double f = Math.pow(1 - ta, Math.max(0.1, s.topShape())), g = Math.pow(1 - t, Math.max(0.1, s.taper()));
        // rough top and underside: two rolling waves a few blocks long across the lobe, so the surface rises and dips
        // in short slopes (a per-column jitter stood up single-block pillars that read as stacked boxes); only ever more
        // rock than the smooth lobe, so it stays one piece
        double ua = dx * Math.cos(l.wa[k]) + dz * Math.sin(l.wa[k]), ub = dx * Math.cos(l.wb[k]) + dz * Math.sin(l.wb[k]);
        double bump = 0.5 + 0.25 * Math.cos(ua * l.ka[k] + l.qa[k]) + 0.25 * Math.cos(ub * l.kb[k] + l.qb[k]);
        double sag = 0.5 + 0.25 * Math.cos(ua * l.ka[k] + l.qc[k]) + 0.25 * Math.cos(ub * l.kb[k] + l.qd[k]);
        double h = l.h[k];
        double top = h + l.up[k] * f + s.rough() * bump * Math.sqrt(f), bottom = h - l.down[k] * g - s.rough() * 1.3 * sag * g;
        out[0] = Math.max(top, h + CORE / 2);
        out[1] = Math.min(bottom, h - CORE / 2);
        out[2] = (1 - t) * rr;
        return true;
    }
}
