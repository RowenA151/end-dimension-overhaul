package io.github.rowena151.endoverhaul.terrain;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import java.util.concurrent.ConcurrentHashMap;

/**
 * More vertical End terrain (V1-J), as pure maths over the vanilla-style island height field {@code f} (vanilla's
 * units: positive is land, 80 a full plateau): taller islands with cliffs, ledges and overhangs (a "lift" over the
 * island's thick middle, in one or two tiers), undersides that hang deep (a jagged keel under the island), and,
 * per cell, an occasional floating island stacked over the land or a stone arch standing on it. No Minecraft types;
 * a function of the seed, the lattice and the block position, so any world-gen thread gets the same answer.
 *
 * <p>Everything only adds rock: the vanilla island stays as it was, so whatever reads {@code f} still finds land. A
 * mask keeps the lift (and the stacked islands and arches) off the Eyrie and its clearing, the satellites' and wild
 * nests' islands, the paths of stepping stones between them, and (fed in by world gen) spots where a structure could
 * start; inside a domain the lift is weaker (dragons hold space together).
 */
public final class TallTerrain {
    /**
     * Every number the vertical terrain uses. End blocks and vanilla island-height units ({@code f}) unless noted.
     *
     * @param enabled      whether islands grow tall at all (off: today's profiles)
     * @param liftMax      tallest a lifted island's cliffs rise over its vanilla top
     * @param liftScale    rough size of the patches of lifted islands (neighbours differ in height)
     * @param liftCover    share of the land in lifted patches
     * @param cliffF       island height at a cliff's foot: the lift covers the land with more than this
     * @param tierF        island height where a second, higher tier stands (on islands that have one)
     * @param tierShare    the second tier's rise as a share of the first's
     * @param overhang     how far a cliff face wanders in and out with height (island-height units)
     * @param wobbleScale  size of the bulges, ledges and overhangs on a cliff face
     * @param flare        how much wider a lifted island gets toward its top (island-height units per block of rise)
     * @param keelMax      deepest an island's underside hangs below its vanilla bottom
     * @param keelScale    rough size of the patches of deep-hanging islands
     * @param keelCover    share of the land with deep undersides
     * @param keelF        island height where the keel starts (thinner rims hang nothing)
     * @param keelFloor    no keel hangs below this height (the void-tear sea is at -40)
     * @param domainShare  the lift's strength inside a domain, as a share of the Wastes'
     * @param eyrieClear   blocks past the Eyrie's radius kept at today's profile
     * @param satClear     share of a satellite's or wild nest's island radius kept at today's profile
     * @param pathClear    blocks either side of the line of stepping stones from an Eyrie to each satellite kept as today
     * @param clearRamp    blocks over which the lift grows in past any of those
     * @param liftMinRadius islands smaller than this (radius, blocks) are never lifted: no needles
     * @param liftFullRadius islands this big or bigger lift fully; between, the lift grows with the island
     * @param originClear  blocks round the End's origin (where vanilla and other mods expect vanilla's ground) kept as today
     */
    public record Settings(boolean enabled, double liftMax, int liftScale, double liftCover, double cliffF, double tierF, double tierShare,
            double overhang, int wobbleScale, double flare, double keelMax, int keelScale, double keelCover, double keelF, double keelFloor,
            double domainShare, double eyrieClear, double satClear, double pathClear, double clearRamp, double liftMinRadius, double liftFullRadius, double originClear) {
        public static final Settings DEFAULT = new Settings(true, 38, 380, 0.55, 46, 70, 0.45, 2.5, 18, 0.04, 40, 300, 0.6, 22, -30, 0.6, 160,
                1.5, 72, 96, 24, 56, 128);
    }

    /** The vanilla top of the island's rock where its height value is {@code f} (about; vanilla's 3D noise adds a few). */
    public static double vanillaTop(double f) {
        double s = (f - 8) / 128.0;
        return 56 + 256 * s / (23.4375 + s);
    }

    /** The vanilla bottom of the island's rock where its height value is {@code f} (about), or NaN where there is none. */
    public static double vanillaBottom(double f) {
        double s = (f - 8) / 128.0;
        if (s <= 0) return Double.NaN;
        return 4 + 28 * 0.234375 / (0.234375 + s);
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private record Key(long seed, Settings s) {}

    private static final ConcurrentHashMap<Key, TallTerrain> CACHE = new ConcurrentHashMap<>();

    public static TallTerrain of(long seed, Settings s) {
        if (CACHE.size() > 16) CACHE.clear();
        return CACHE.computeIfAbsent(new Key(seed, s), k -> new TallTerrain(k.seed(), k.s()));
    }

    private final Settings s;
    private final Simplex lift, variety, tier, keel, jag, wobble, bump;

    private TallTerrain(long seed, Settings s) {
        this.s = s;
        lift = new Simplex(seed ^ 0x2B992DDFA23249D6L);
        variety = new Simplex(seed ^ 0x6C8E9CF570932BD5L);
        tier = new Simplex(seed ^ 0x5A0D3A64E2D1C5B7L);
        keel = new Simplex(seed ^ 0x1D8E4E27C47D124FL);
        jag = new Simplex(seed ^ 0x7FB5D329728EA185L);
        wobble = new Simplex(seed ^ 0x3C79AC492BA7B653L);
        bump = new Simplex(seed ^ 0x0E8B5C9F1A2D3E4FL);
    }

    public Settings settings() {
        return s;
    }

    /**
     * Where the vertical terrain may change End (x, z), 0..1, from the lattice alone: 0 on and round the Eyrie, the
     * satellites' and wild nests' islands and the stepping-stone paths, the domain share inside a domain, 1 out in
     * the Wastes. Continuous, so a lifted island never ends in a seam.
     */
    public static double mask(ClusterLattice lattice, double x, double z, Settings s, double eyrieR, double satR, double wildR) {
        double e = lattice.settings().endScale();
        double ox = x / e, oz = z / e;
        Cluster c = lattice.nearestCluster(ox, oz);
        double ramp = Math.max(1, s.clearRamp());
        double ex = c.centerX() * e, ez = c.centerZ() * e;
        double m = smooth((Math.hypot(x - ex, z - ez) - eyrieR - s.eyrieClear()) / ramp);
        // the End's origin, where vanilla and other mods expect vanilla's ground, keeps today's profile too
        m *= smooth((Math.hypot(x, z) - s.originClear()) / ramp);
        if (m <= 0) return 0;
        for (Satellite sat : c.satellites()) {
            double sx = sat.x() * e, sz = sat.z() * e;
            m *= smooth((Math.hypot(x - sx, z - sz) - satR * s.satClear()) / ramp);
            // the stepping stones' path from the Eyrie out to this satellite
            double lx = sx - ex, lz = sz - ez, len = Math.hypot(lx, lz);
            if (len > 1) {
                double t = Math.max(0, Math.min(len, ((x - ex) * lx + (z - ez) * lz) / len));
                double px = ex + lx * t / len, pz = ez + lz * t / len;
                m *= smooth((Math.hypot(x - px, z - pz) - s.pathClear()) / ramp);
            }
            if (m <= 0) return 0;
        }
        for (Domain w : c.wild()) {
            m *= smooth((Math.hypot(x - w.centerX() * e, z - w.centerZ() * e) - wildR * s.satClear()) / ramp);
            if (m <= 0) return 0;
        }
        double past = EndZones.pastAnyEdge(lattice, ox, oz) * e; // End blocks past the nearest edge
        double share = s.domainShare() + (1 - s.domainShare()) * smooth(past / ramp + 0.5);
        return m * share;
    }

    /** One column's vertical terrain. Mutable so a world-gen thread can reuse one per column. */
    public static final class Column {
        /** Island height value and mask the column was built from. */
        public double f, mask;
        /** The lift's rise over the vanilla top here (0: none), and whether a second tier stands here. */
        public double rise, top1, top2, base;
        public boolean tiered;
        /** The keel: rock from {@code keelBottom} up to {@code keelTop} (keelTop below keelBottom: none). */
        public double keelTop = -1e9, keelBottom = 1e9;
        public int x, z;

        public double minY() {
            return keelTop > keelBottom ? keelBottom : rise > 0 ? base : Double.POSITIVE_INFINITY;
        }

        public double maxY() {
            return rise > 0 ? (tiered ? top2 : top1) : keelTop > keelBottom ? keelTop : Double.NEGATIVE_INFINITY;
        }
    }

    /**
     * Fills {@code out} for End column (x, z) with island height value {@code f}, the radius in blocks of the island
     * it belongs to ({@code radius}) and mask {@code mask}.
     */
    public void column(int x, int z, double f, double radius, double mask, Column out) {
        out.x = x;
        out.z = z;
        out.f = f;
        out.mask = mask;
        out.rise = 0;
        out.tiered = false;
        out.keelTop = -1e9;
        out.keelBottom = 1e9;
        if (!s.enabled() || f <= s.keelF() - 8) return;
        // the lift: patches of the Wastes where the islands stand tall, each island its own height
        double rise = 0;
        if (mask > 0 && f > s.cliffF() - s.overhang() - 30 * s.flare() - 4) {
            double n = 0.75 * lift.noise(x / (double) s.liftScale(), z / (double) s.liftScale())
                    + 0.25 * lift.noise(x / (s.liftScale() / 3.0) + 50, z / (s.liftScale() / 3.0));
            double u = smooth((n - (1 - 2 * s.liftCover()) * 0.6) / 0.3);
            double v = 0.5 + 0.5 * variety.noise(x / 150.0, z / 150.0);
            double size = smooth((radius - s.liftMinRadius()) / Math.max(1, s.liftFullRadius() - s.liftMinRadius()));
            rise = s.liftMax() * mask * u * size * (0.45 + 0.55 * v);
        }
        if (rise >= 3) {
            out.rise = rise;
            out.base = vanillaTop(s.cliffF()) - 4;
            out.top1 = vanillaTop(Math.min(80, f)) - 1 + rise + 1.5 * bump.noise(x / 11.0, z / 11.0);
            out.tiered = tier.noise(x / 240.0, z / 240.0) > -0.1;
            out.top2 = out.top1 + rise * s.tierShare();
            double cap = 123;
            out.top1 = Math.min(out.top1, cap);
            out.top2 = Math.min(out.top2, cap);
        }
        // the keel: a deep, jagged underside on the islands of some patches (deeper still under a lifted island)
        if (f > s.keelF()) {
            double k = smooth((0.5 + 0.5 * keel.noise(x / (double) s.keelScale(), z / (double) s.keelScale()) - (1 - s.keelCover())) / 0.25);
            double shape = Math.pow(Math.min(1, (f - s.keelF()) / Math.max(1, 80 - s.keelF())), 0.8);
            double depth = (s.keelMax() * k + 0.5 * out.rise) * shape
                    * (0.6 + 0.4 * (0.5 + 0.5 * jag.noise(x / 41.0, z / 41.0))) * (0.75 + 0.25 * jag.noise(x / 6.0, z / 6.0));
            double bottom = vanillaBottom(f);
            if (depth > 2 && !Double.isNaN(bottom)) {
                out.keelTop = bottom + 3;
                out.keelBottom = Math.max(s.keelFloor(), bottom - depth);
            }
        }
    }

    /** Density at height y in a column {@link #column} filled: positive in rock, clamped to [-1, 1]. */
    public double density(Column c, int y) {
        double best = -1;
        if (c.keelTop > c.keelBottom && y >= c.keelBottom - 1 && y <= c.keelTop + 1)
            best = Math.min(y - c.keelBottom, c.keelTop - y);
        if (c.rise > 0 && y >= c.base - 1) {
            double top = c.tiered ? c.top2 : c.top1;
            if (y <= top + 1) {
                double up = Math.max(0, y - c.base);
                double reach = s.overhang() + s.flare() * (top - c.base) + 1;
                double f = c.f + s.flare() * up;
                // only near a cliff's face does the face's wobble matter
                if (Math.abs(f - s.cliffF()) < reach || (c.tiered && Math.abs(f - s.tierF()) < reach)) {
                    double ws = s.wobbleScale();
                    f += s.overhang() * wobble.noise(c.x / ws, y / (ws * 1.6), c.z / ws); // tall grooves, few thin ledges
                }
                double v = Math.min((f - s.cliffF()) / 3, c.top1 - y);
                if (c.tiered) v = Math.max(v, Math.min((f - s.tierF()) / 3, c.top2 - y));
                v = Math.min(v, y - c.base + 1);
                best = Math.max(best, v);
            }
        }
        return Math.max(-1, Math.min(1, best));
    }

    // ---- stacked islands and arches ----

    /** A floating island stacked over the land: centre (x, z), crown at {@code y}, radius {@code r}. */
    public record Floater(double x, double z, double y, double r, long seed) {
        public double minY() {
            return y - r * 0.95 - 2;
        }

        public double maxY() {
            return y + 3;
        }

        public double reach() {
            return r * 1.3 + 1;
        }
    }

    /**
     * A stone arch standing on an island: the middle of its span at (x, z), its feet {@code half} blocks either way
     * along {@code angle}, standing on {@code base}, rising {@code rise} over it; {@code thick} the rib's depth and
     * {@code width} its breadth across the span.
     */
    public record Arch(double x, double z, double angle, double half, double base, double rise, double thick, double width) {
        public double minY() {
            return base - 4;
        }

        public double maxY() {
            return base + rise + thick;
        }

        public double reach() {
            return half + thick * 2 + width;
        }
    }

    /** Density of a floating island at (x, y, z): a flat top and a cone of hanging rock, vanilla's shape in small. */
    public double density(Floater fl, int x, int y, int z) {
        double dx = x - fl.x(), dz = z - fl.z();
        double d = Math.sqrt(dx * dx + dz * dz);
        double rEff = fl.r() * (1 + 0.22 * bump.noise(x / 9.0 + fl.seed() % 97, z / 9.0));
        if (d >= rEff + 1) return -1;
        double t = Math.max(0, 1 - d / rEff);
        double top = fl.y() + 1.2 * bump.noise(x / 7.0, z / 7.0 + 30) + Math.min(1, t * 4);
        double bottom = fl.y() - fl.r() * 0.95 * Math.pow(t, 0.8) * (0.75 + 0.25 * jag.noise(x / 6.0, z / 6.0 + 70));
        double v = Math.min(Math.min(top - y, y - bottom), (rEff - d));
        return Math.max(-1, Math.min(1, v));
    }

    /** Density of an arch at (x, y, z): an elliptic rib of weathered stone, much thicker toward its feet. */
    public double density(Arch a, int x, int y, int z) {
        double cos = Math.cos(a.angle()), sin = Math.sin(a.angle());
        double dx = x - a.x(), dz = z - a.z();
        double u = dx * cos + dz * sin, p = -dx * sin + dz * cos;
        double v = y - a.base();
        if (v < -4 || Math.abs(p) > a.width() + 2) return -1;
        double vv = Math.max(0, v);
        double q = Math.sqrt((u / a.half()) * (u / a.half()) + (vv / a.rise()) * (vv / a.rise()));
        double scale = Math.min(a.half(), a.rise());
        double low = 1 - Math.min(1, vv / a.rise()); // 1 at the feet, 0 at the crown
        double rough = 1 + 0.3 * bump.noise(x / 5.0, y / 5.0 + 17, z / 5.0);
        double rib = a.thick() / 2 * (1 + 0.6 * low * low) * rough - Math.abs(q - 1) * scale;
        double val = Math.min(rib, a.width() / 2 * (1 + 0.5 * low * low) * rough - Math.abs(p));
        if (v < 0 && Math.abs(u) < a.half() * 0.6) return -1; // no rock under the span's middle
        return Math.max(-1, Math.min(1, val));
    }
}
