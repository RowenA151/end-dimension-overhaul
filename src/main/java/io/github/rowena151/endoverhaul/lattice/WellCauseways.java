package io.github.rowena151.endoverhaul.lattice;

import io.github.rowena151.endoverhaul.terrain.CellCache;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The First's causeways (w6 A): each standing well is joined to its nearest standing neighbours by a loose chain of
 * small stepping-stone islands, so the Wastes carry readable lines from well to well. Pure maths on the seed and the
 * well sites (passed in as {@link Wells}, which answers only for standing wells), free of Minecraft types: thread safe
 * (C2ME), deterministic, and cached per well region (the links) and per square of blocks (the stones).
 *
 * <p>A link exists between two wells when either picks the other among its {@link Params#links} nearest standing
 * neighbours within {@link Params#maxLength}. Along a link a stone sits about every {@link Params#spacing} blocks,
 * the chain bowed to one side ({@link Params#bow}) and each stone pushed off it ({@link Params#stray}), with a seeded
 * radius; a stone's ragged edge never comes within {@link Params#courtGap} of either Heart, and {@link StoneFilter}
 * leaves out stones the world keeps clear (domains, End Cities).
 */
public final class WellCauseways {
    /** The most a ragged edge stretches an island (ClusterIslandsDensity's edge noise: 1 + 0.22 + 0.08). */
    public static final double EDGE_MAX = 1.3;

    /**
     * Causeway numbers.
     *
     * @param links     nearest standing neighbours a well links to
     * @param maxLength longest link, End blocks (Heart to Heart)
     * @param spacing   blocks between stones along a link
     * @param courtGap  blocks a stone's ragged edge keeps from either Heart
     * @param stray     a stone's sideways push off the chain, as a share of the spacing
     * @param bow       the chain's bow to one side at its middle, as a share of the link's length
     * @param radiusMin least stone radius, blocks
     * @param radiusMax greatest stone radius, blocks
     * @param gapChance chance a stone is left out (a break to pearl or bridge)
     * @param stretch   greatest ratio of a stone's long axis to its short one (1: round)
     * @param pebbleChance chance a stone has a small pebble island beside it
     * @param peakMin   least peak of a stone's island value (80 is a full flat-topped plateau; lower is a thinner, domed stone)
     */
    public record Params(int links, double maxLength, double spacing, double courtGap, double stray, double bow, double radiusMin,
            double radiusMax, double gapChance, double stretch, double pebbleChance, double peakMin) {
        public static final Params DEFAULT = new Params(2, 400, 24, 18, 0.2, 0.1, 6, 12, 0.08, 1.8, 0.35, 45);

        public Params {
            links = Math.max(0, links);
            spacing = Math.max(4, spacing);
            radiusMin = Math.max(1, radiusMin);
            radiusMax = Math.max(radiusMin, radiusMax);
            stretch = Math.max(1, stretch);
            peakMin = Math.max(1, Math.min(80, peakMin));
        }
    }

    /** The standing well of well region (ri, rj) as {x, z} End blocks, or null. Must be thread safe. */
    @FunctionalInterface
    public interface Wells {
        int[] at(int ri, int rj);
    }

    /** Whether a stone of radius r may stand at End (x, z). Called once per stone, when its link is built. */
    @FunctionalInterface
    public interface StoneFilter {
        boolean allowed(double x, double z, double r);
    }

    /**
     * One stone: its centre and radius in End blocks, its long axis (unit {@code ca, sa}) and the square root of its
     * stretch (the long semi-axis is {@code r * k}, the short {@code r / k}), the peak of its island value, and whether it is only
     * a pebble beside a stone of the chain.
     */
    public record Stone(double x, double z, double r, double ca, double sa, double k, float peak, boolean pebble) {
        /** Farthest its ragged edge reaches from its centre. */
        public double reach() {
            return r * k * EDGE_MAX;
        }

        /** Its island value at offset (dx, dz) from its centre, with {@code edge} the ragged-edge stretch. */
        float at(double dx, double dz, double edge) {
            double u = (dx * ca + dz * sa) / k, v = (-dx * sa + dz * ca) * k;
            return Math.min(peak, island(Math.sqrt(u * u + v * v) / edge, r));
        }
    }

    /** A link between two wells, with its stones and their bounding box (ragged edge included). */
    public record Link(int ax, int az, int bx, int bz, int ai, int aj, Stone[] stones, double minX, double minZ, double maxX, double maxZ) {
        public double length() {
            return Math.hypot(bx - ax, bz - az);
        }

        boolean covers(double x, double z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }
    }

    private static final Link[] NONE = new Link[0];
    private static final Stone[] NO_STONES = new Stone[0];
    private static final int CACHE_MAX = 16384;
    /** Side of the squares whose stones are kept together, in blocks: every column of the End asks for them. */
    private static final int TILE = 64;

    private final long seed;
    private final int region;
    private final Params p;
    private final Wells wells;
    private final StoneFilter filter;
    /** Regions a well looks across for neighbours, and regions a column looks across for links. */
    private final int pickReach, columnReach;
    private final ConcurrentHashMap<Long, int[][]> picks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Link[]> links = new ConcurrentHashMap<>();
    private final CellCache<Stone[]> near = new CellCache<>(CACHE_MAX, this::stonesNear);

    public WellCauseways(long seed, int region, Params p, Wells wells, StoneFilter filter) {
        this.seed = seed;
        this.region = Math.max(16, region);
        this.p = p;
        this.wells = wells;
        this.filter = filter;
        this.pickReach = (int) Math.ceil(p.maxLength() / this.region);
        // A column a stone reaches lies within half a link, plus the bow, stray and a stone's ragged radius, of one end.
        double reach = p.maxLength() / 2 + p.bow() * p.maxLength() + p.stray() * p.spacing() + p.spacing() + 2.5 * EDGE_MAX * p.radiusMax() * Math.sqrt(p.stretch());
        this.columnReach = (int) Math.ceil(reach / this.region);
    }

    public Params params() {
        return p;
    }

    /** The {@code links} nearest standing neighbours of region (ri, rj)'s well within {@code maxLength}, as region pairs; empty if none stands. */
    int[][] picks(int ri, int rj) {
        long key = CacheKeys.of(ri, rj);
        int[][] got = picks.get(key);
        if (got != null) return got;
        int[] w = wells.at(ri, rj);
        int[][] out;
        if (w == null || p.links() == 0) out = new int[0][];
        else {
            List<double[]> c = new ArrayList<>();
            for (int i = ri - pickReach; i <= ri + pickReach; i++)
                for (int j = rj - pickReach; j <= rj + pickReach; j++) {
                    if (i == ri && j == rj) continue;
                    int[] v = wells.at(i, j);
                    if (v == null) continue;
                    double d = Math.hypot(v[0] - w[0], v[1] - w[1]);
                    if (d <= p.maxLength()) c.add(new double[] {d, i, j});
                }
            // nearest first; ties broken by region so the order never depends on the scan
            c.sort((a, b) -> a[0] != b[0] ? Double.compare(a[0], b[0]) : a[1] != b[1] ? Double.compare(a[1], b[1]) : Double.compare(a[2], b[2]));
            int n = Math.min(p.links(), c.size());
            out = new int[n][];
            for (int k = 0; k < n; k++) out[k] = new int[] {(int) c.get(k)[1], (int) c.get(k)[2]};
        }
        if (picks.size() > CACHE_MAX) picks.clear();
        picks.putIfAbsent(key, out);
        return out;
    }

    /** Every link of region (ri, rj)'s well: its own picks and the neighbours that pick it. Empty if no well stands. */
    public Link[] links(int ri, int rj) {
        long key = CacheKeys.of(ri, rj);
        Link[] got = links.get(key);
        if (got != null) return got;
        int[] w = wells.at(ri, rj);
        Link[] out = NONE;
        if (w != null && p.links() > 0) {
            List<Link> l = new ArrayList<>();
            for (int i = ri - pickReach; i <= ri + pickReach; i++)
                for (int j = rj - pickReach; j <= rj + pickReach; j++) {
                    if (i == ri && j == rj) continue;
                    if (!picked(ri, rj, i, j) && !picked(i, j, ri, rj)) continue;
                    int[] v = wells.at(i, j);
                    if (v != null) l.add(build(ri, rj, w, i, j, v));
                }
            out = l.toArray(NONE);
        }
        if (links.size() > CACHE_MAX) links.clear();
        links.putIfAbsent(key, out);
        return out;
    }

    private boolean picked(int ri, int rj, int i, int j) {
        for (int[] k : picks(ri, rj)) if (k[0] == i && k[1] == j) return true;
        return false;
    }

    /** Orders the two ends by region so a link is the same whichever end builds it. */
    private Link build(int ri, int rj, int[] w, int i, int j, int[] v) {
        boolean swap = ri > i || (ri == i && rj > j);
        int[] a = swap ? v : w, b = swap ? w : v;
        int ai = swap ? i : ri, aj = swap ? j : rj, bi = swap ? ri : i, bj = swap ? rj : j;
        long lk = mix(mix(seed ^ 0x6A09E667F3BCC909L) + CacheKeys.of(ai, aj) * 0x9E3779B97F4A7C15L + CacheKeys.of(bi, bj));
        return chain(lk, a, b, ai, aj, p, filter);
    }

    /** The chain of stones from (End x, z) {@code a} to {@code b}, seeded by {@code lk}: a causeway, or a road ({@link StoneRoads}). Pure. */
    static Link chain(long lk, int[] a, int[] b, int ai, int aj, Params p, StoneFilter filter) {
        double lx = b[0] - a[0], lz = b[1] - a[1], len = Math.hypot(lx, lz);
        double ux = lx / len, uz = lz / len, nx = -uz, nz = ux;
        int count = (int) Math.round(len / p.spacing());
        double step = len / Math.max(1, count);
        double bow = (unit(lk, 0, 0) * 2 - 1) * p.bow() * len;
        List<Stone> out = new ArrayList<>();
        for (int k = 1; k < count; k++) {
            if (unit(lk, k, 1) < p.gapChance()) continue;
            double t = k * step + (unit(lk, k, 2) - 0.5) * step * 0.4;
            double u = t / len;
            double side = bow * Math.sin(Math.PI * u) + (unit(lk, k, 3) * 2 - 1) * p.stray() * p.spacing();
            double x = a[0] + ux * t + nx * side, z = a[1] + uz * t + nz * side;
            // mostly small, now and then a bigger one: the root of two rolls' product leans low
            double r = p.radiusMin() + (p.radiusMax() - p.radiusMin()) * Math.sqrt(unit(lk, k, 4) * unit(lk, k, 5));
            // long axis roughly along the chain, turned up to 50 degrees either way
            double ang = Math.atan2(uz, ux) + (unit(lk, k, 6) - 0.5) * Math.toRadians(100);
            double kk = Math.sqrt(1 + (p.stretch() - 1) * unit(lk, k, 7));
            float peak = (float) (p.peakMin() + (80 - p.peakMin()) * unit(lk, k, 8));
            Stone st = fit(new Stone(x, z, r, Math.cos(ang), Math.sin(ang), kk, peak, false), a, b, p);
            if (st == null || !filter.allowed(st.x(), st.z(), st.r() * st.k())) continue;
            out.add(st);
            // a pebble beside it, off to one side and a little behind or ahead
            if (unit(lk, k, 9) < p.pebbleChance()) {
                double pr = st.r() * (0.3 + 0.25 * unit(lk, k, 10));
                double pa = unit(lk, k, 11) * Math.PI * 2, pd = st.r() * kk + pr * 0.6;
                Stone pb = fit(new Stone(st.x() + Math.cos(pa) * pd, st.z() + Math.sin(pa) * pd, pr, 1, 0, 1, Math.max(st.peak() - 15, 30), true), a, b, p);
                if (pb != null && pb.r() >= pr * 0.99 && filter.allowed(pb.x(), pb.z(), pb.r())) out.add(pb);
            }
        }
        return link(a, b, ai, aj, out);
    }

    static Link link(int[] a, int[] b, int ai, int aj, List<Stone> out) {
        double minX = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (Stone st : out) {
            double e = st.reach();
            minX = Math.min(minX, st.x() - e);
            minZ = Math.min(minZ, st.z() - e);
            maxX = Math.max(maxX, st.x() + e);
            maxZ = Math.max(maxZ, st.z() + e);
        }
        return new Link(a[0], a[1], b[0], b[1], ai, aj, out.toArray(new Stone[0]), minX, minZ, maxX, maxZ);
    }

    /** The stone shrunk so its ragged edge keeps {@code courtGap} off both Hearts, or null when that leaves it too small. */
    private static Stone fit(Stone s, int[] a, int[] b, Params p) {
        double room = Math.min(Math.hypot(s.x() - a[0], s.z() - a[1]), Math.hypot(s.x() - b[0], s.z() - b[1])) - p.courtGap();
        double r = Math.min(s.r(), room / (EDGE_MAX * s.k()));
        if (r < Math.min(s.r(), p.radiusMin() * 0.5)) return null;
        return r == s.r() ? s : new Stone(s.x(), s.z(), r, s.ca(), s.sa(), s.k(), s.peak(), s.pebble());
    }

    /**
     * The causeway height at End (x, z): {@code floor} raised to the highest stone's island profile there (vanilla
     * units: 80 plateau, 0 at the ragged edge, -100 beyond), with {@code edge} the column's ragged-edge stretch. When a
     * stone raises it and {@code radius} is given, the stone's radius goes into {@code radius[0]}.
     */
    public float height(double x, double z, double edge, float floor, double[] radius) {
        return raise(near.get(Math.floorDiv((int) Math.floor(x), TILE), Math.floorDiv((int) Math.floor(z), TILE)), x, z, edge, floor, radius);
    }

    /** {@link #height} over these stones. */
    static float raise(Stone[] stones, double x, double z, double edge, float floor, double[] radius) {
        float f = floor;
        for (Stone s : stones) {
            double dx = x - s.x(), dz = z - s.z();
            double reach = s.r() * s.k() * edge;
            if (dx * dx + dz * dz >= reach * reach) continue;
            float h = s.at(dx, dz, edge);
            if (h > f) {
                f = h;
                if (radius != null) radius[0] = s.r();
            }
        }
        return f;
    }

    /** Every stone whose ragged edge can reach the square (ti, tj) of {@link #TILE} blocks: none, nearly everywhere. */
    private Stone[] stonesNear(int ti, int tj) {
        double x0 = (double) ti * TILE, z0 = (double) tj * TILE, x1 = x0 + TILE, z1 = z0 + TILE;
        int r0 = Math.floorDiv(ti * TILE, region) - columnReach, r1 = Math.floorDiv(ti * TILE + TILE - 1, region) + columnReach;
        int q0 = Math.floorDiv(tj * TILE, region) - columnReach, q1 = Math.floorDiv(tj * TILE + TILE - 1, region) + columnReach;
        List<Stone> out = new ArrayList<>();
        for (int i = r0; i <= r1; i++)
            for (int j = q0; j <= q1; j++)
                for (Link l : links(i, j)) {
                    if (l.maxX() < x0 || l.minX() > x1 || l.maxZ() < z0 || l.minZ() > z1) continue;
                    // each link shows up at both its ends: take it at its first end, or at the second when the first is out of the scan
                    boolean atFirst = i == l.ai() && j == l.aj();
                    if (!atFirst && l.ai() >= r0 && l.ai() <= r1 && l.aj() >= q0 && l.aj() <= q1) continue;
                    reaching(l, x0, z0, x1, z1, out);
                }
        return out.isEmpty() ? NO_STONES : out.toArray(NO_STONES);
    }

    /** Adds to {@code out} the stones of {@code l} whose ragged edge can reach the box. */
    static void reaching(Link l, double x0, double z0, double x1, double z1, List<Stone> out) {
        for (Stone s : l.stones()) {
            double dx = s.x() - Math.max(x0, Math.min(x1, s.x())), dz = s.z() - Math.max(z0, Math.min(z1, s.z())), e = s.reach();
            if (dx * dx + dz * dz < e * e) out.add(s);
        }
    }

    /**
     * One piece of the First's road over a causeway: the stone it crosses, the way the road runs there (unit
     * {@code ux, uz}, from the stone before toward the one after), its number along the link and whether a milestone stands by it.
     * {@code back} and {@code ahead} are the blocks to the stone (or well) before and after it: a span keeps to its own half of each.
     * {@code stop} is the resting place halfway along a road to a dungeon, {@code builders} whether the road is one of those ({@link StoneRoads}) and not the First's.
     */
    public record Span(Stone stone, double ux, double uz, int k, boolean milestone, double back, double ahead, boolean stop, boolean builders) {}

    /**
     * The spans of road whose stone's centre lies in the box [x0, x1] x [z0, z1] (End blocks): one for each stone of a
     * link but its pebbles, every {@code every}-th (0: none) with a milestone. Each link is taken once. Pure.
     */
    public List<Span> spans(int x0, int z0, int x1, int z1, int every) {
        List<Span> out = new ArrayList<>();
        int ri = Math.floorDiv((x0 + x1) / 2, region), rj = Math.floorDiv((z0 + z1) / 2, region);
        java.util.Set<String> ends = new java.util.HashSet<>();
        for (int i = ri - columnReach; i <= ri + columnReach; i++)
            for (int j = rj - columnReach; j <= rj + columnReach; j++)
                for (Link l : links(i, j)) {
                    if (!ends.add(l.ax() + "," + l.az() + "," + l.bx() + "," + l.bz())) continue;
                    spans(l, x0, z0, x1, z1, every, Double.MAX_VALUE, out);
                }
        return out;
    }

    /** Adds {@code l}'s spans whose stone's centre lies in the box to {@code out}; a stone of radius {@code stop} or more is the road's stop. */
    static void spans(Link l, int x0, int z0, int x1, int z1, int every, double stop, List<Span> out) {
        if (l.maxX() < x0 || l.minX() > x1 || l.maxZ() < z0 || l.minZ() > z1) return;
        List<Stone> st = new ArrayList<>();
        for (Stone s : l.stones()) if (!s.pebble()) st.add(s);
        for (int k = 0; k < st.size(); k++) {
            Stone s = st.get(k);
            if (s.x() < x0 || s.x() >= x1 + 1 || s.z() < z0 || s.z() >= z1 + 1) continue;
            double fx = k == 0 ? l.ax() : st.get(k - 1).x(), fz = k == 0 ? l.az() : st.get(k - 1).z();
            double tx = k == st.size() - 1 ? l.bx() : st.get(k + 1).x(), tz = k == st.size() - 1 ? l.bz() : st.get(k + 1).z();
            double len = Math.max(1e-6, Math.hypot(tx - fx, tz - fz));
            boolean rest = s.r() >= stop;
            out.add(new Span(s, (tx - fx) / len, (tz - fz) / len, k, !rest && every > 0 && k % every == every - 1,
                    Math.hypot(s.x() - fx, s.z() - fz), Math.hypot(tx - s.x(), tz - s.z()), rest, stop < Double.MAX_VALUE));
        }
    }

    /** The island profile of {@code ClusterIslandsDensity}: 80 plateau, zero at r, -100 beyond. */
    static float island(double d, double r) {
        return (float) Math.max(-100.0, Math.min(80.0, 100.0 - d * 100.0 / r));
    }

    static double unit(long h, long k, long salt) {
        return (mix(h + k * 0xC2B2AE3D27D4EB4FL + salt * 0x165667B19E3779F9L) >>> 11) * 0x1.0p-53;
    }

    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
