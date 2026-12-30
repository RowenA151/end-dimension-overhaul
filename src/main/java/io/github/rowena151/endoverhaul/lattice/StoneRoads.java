package io.github.rowena151.endoverhaul.lattice;

import io.github.rowena151.endoverhaul.lattice.WellCauseways.Link;
import io.github.rowena151.endoverhaul.lattice.WellCauseways.Params;
import io.github.rowena151.endoverhaul.lattice.WellCauseways.Span;
import io.github.rowena151.endoverhaul.lattice.WellCauseways.Stone;
import io.github.rowena151.endoverhaul.lattice.WellCauseways.StoneFilter;
import io.github.rowena151.endoverhaul.terrain.CellCache;
import java.util.ArrayList;
import java.util.List;

/**
 * The builders' stone roads (docs/06, Dec 30, 2026): from the waystone of each arrival room's dungeon gate to the dungeon it leads to, a
 * chain of stepping stones like the First's causeways ({@link WellCauseways}), closer set, so the dungeon can be reached on foot the
 * first time. Halfway stands a bigger stone, the road's stop. A road tries a few courses and keeps the one with the smallest widest gap,
 * so it bends round land it has to stay off. Pure maths, thread safe, cached per lattice cell (the roads) and per square of blocks.
 */
public final class StoneRoads {
    /** The ends of the roads of one lattice cell: {near x, near z, far x, far z} in End blocks each. Must be thread safe. */
    @FunctionalInterface
    public interface Ends {
        List<int[]> of(int i, int j);
    }

    /** Where a stone of radius r may lie on the road from (ax, az). Must be thread safe. */
    @FunctionalInterface
    public interface Ground {
        boolean allowed(int ax, int az, double x, double z, double r);
    }

    /** The lattice cells whose roads may reach End (x, z). */
    @FunctionalInterface
    public interface Cells {
        List<int[]> near(double x, double z);
    }

    /** Courses a road tries. */
    static final int COURSES = 12;
    private static final int TILE = 64, CACHE_MAX = 16384;
    private static final double NO_STOP = 1e9;
    private static final Stone[] NONE = new Stone[0];

    private final long seed;
    private final Params p;
    private final double stop;
    private final Ends ends;
    private final Cells cells;
    private final Ground ground;
    private final CellCache<Link[]> roads = new CellCache<>(4096, this::build);
    private final CellCache<Stone[]> near = new CellCache<>(CACHE_MAX, this::stonesNear);

    /** @param stop radius of the stone halfway (more than {@link Params#radiusMax}; 0: no stop) */
    public StoneRoads(long seed, Params p, double stop, Ends ends, Cells cells, Ground ground) {
        this.seed = seed;
        this.p = p;
        this.stop = stop <= 0 ? NO_STOP : Math.max(stop, p.radiusMax() + 1);
        this.ends = ends;
        this.cells = cells;
        this.ground = ground;
    }

    /** The roads of lattice cell (i, j). */
    public Link[] of(int i, int j) {
        return roads.get(i, j);
    }

    private Link[] build(int i, int j) {
        List<int[]> e = ends.of(i, j);
        Link[] out = new Link[e.size()];
        for (int n = 0; n < out.length; n++) {
            int[] at = e.get(n), a = {at[0], at[1]}, b = {at[2], at[3]};
            StoneFilter filter = (x, z, r) -> ground.allowed(a[0], a[1], x, z, r);
            long key = WellCauseways.mix(WellCauseways.mix(seed ^ 0x3C6EF372FE94F82BL) + CacheKeys.of(at[0], at[1]) * 0x9E3779B97F4A7C15L + CacheKeys.of(at[2], at[3]));
            double best = Double.MAX_VALUE;
            for (int c = 0; c < COURSES && best > p.spacing() * 2.6; c++) {
                Link l = WellCauseways.chain(WellCauseways.mix(key + c), a, b, i, j, p, filter);
                double gap = widest(l);
                if (gap < best) {
                    best = gap;
                    out[n] = l;
                }
            }
            if (stop < NO_STOP) out[n] = withStop(out[n], a, b, i, j, filter);
        }
        return out;
    }

    /** The stone of the chain nearest its middle, made the road's stop. */
    private Link withStop(Link l, int[] a, int[] b, int i, int j, StoneFilter filter) {
        List<Stone> st = new ArrayList<>(List.of(l.stones()));
        int mid = -1;
        double best = l.length() / 4, mx = (a[0] + b[0]) / 2.0, mz = (a[1] + b[1]) / 2.0;
        for (int k = 0; k < st.size(); k++) {
            Stone s = st.get(k);
            // how far along the road from its middle; a bowed road's middle lies well off the straight line
            double d = Math.abs((s.x() - mx) * (b[0] - a[0]) + (s.z() - mz) * (b[1] - a[1])) / Math.max(1, l.length());
            if (!s.pebble() && d < best && filter.allowed(s.x(), s.z(), stop)) {
                best = d;
                mid = k;
            }
        }
        if (mid < 0) return l;
        Stone s = st.get(mid);
        st.set(mid, new Stone(s.x(), s.z(), stop, 1, 0, 1, 80, false));
        return WellCauseways.link(a, b, i, j, st);
    }

    /** The most blocks from one stone's middle to the next's along the road, its ends included. */
    public static double widest(Link l) {
        double x = l.ax(), z = l.az(), most = 0;
        for (Stone s : l.stones()) {
            if (s.pebble()) continue;
            most = Math.max(most, Math.hypot(s.x() - x, s.z() - z));
            x = s.x();
            z = s.z();
        }
        return Math.max(most, Math.hypot(l.bx() - x, l.bz() - z));
    }

    /** Blocks from End (x, z) to the line of the nearest road, stone to stone, or {@code most} when none is nearer. */
    public double distance(double x, double z, double most) {
        double best = most * most;
        for (int[] c : cells.near(x, z))
            for (Link l : of(c[0], c[1])) {
                if (x < l.minX() - most || x > l.maxX() + most || z < l.minZ() - most || z > l.maxZ() + most) continue;
                double px = l.ax(), pz = l.az();
                for (Stone s : l.stones()) {
                    if (s.pebble()) continue;
                    best = Math.min(best, toSegment(x, z, px, pz, s.x(), s.z()));
                    px = s.x();
                    pz = s.z();
                }
                best = Math.min(best, toSegment(x, z, px, pz, l.bx(), l.bz()));
            }
        return Math.sqrt(best);
    }

    /** The square of the distance from (x, z) to the line from a to b. */
    private static double toSegment(double x, double z, double ax, double az, double bx, double bz) {
        double lx = bx - ax, lz = bz - az, sq = lx * lx + lz * lz;
        double t = sq <= 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * lx + (z - az) * lz) / sq));
        double dx = x - ax - lx * t, dz = z - az - lz * t;
        return dx * dx + dz * dz;
    }

    /** As {@link WellCauseways#height}. */
    public float height(double x, double z, double edge, float floor, double[] radius) {
        Stone[] s = near.get(Math.floorDiv((int) Math.floor(x), TILE), Math.floorDiv((int) Math.floor(z), TILE));
        return s.length == 0 ? floor : WellCauseways.raise(s, x, z, edge, floor, radius);
    }

    private Stone[] stonesNear(int ti, int tj) {
        double x0 = (double) ti * TILE, z0 = (double) tj * TILE, x1 = x0 + TILE, z1 = z0 + TILE;
        List<Stone> out = new ArrayList<>();
        for (int[] c : cells.near(x0 + TILE / 2.0, z0 + TILE / 2.0))
            for (Link l : of(c[0], c[1])) {
                if (l.maxX() < x0 || l.minX() > x1 || l.maxZ() < z0 || l.minZ() > z1) continue;
                WellCauseways.reaching(l, x0, z0, x1, z1, out);
            }
        return out.isEmpty() ? NONE : out.toArray(NONE);
    }

    /** As {@link WellCauseways#spans}. */
    public List<Span> spans(int x0, int z0, int x1, int z1, int every) {
        List<Span> out = new ArrayList<>();
        for (int[] c : cells.near((x0 + x1) / 2.0, (z0 + z1) / 2.0))
            for (Link l : of(c[0], c[1])) WellCauseways.spans(l, x0, z0, x1, z1, every, stop, out);
        return out;
    }
}
