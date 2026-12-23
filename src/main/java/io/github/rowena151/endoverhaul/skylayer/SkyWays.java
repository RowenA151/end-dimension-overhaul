package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Sink;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Wyrm Cradle's ways (docs/22), pure as {@link SkyLayout} is: where two brood rocks are neighbours, a narrow ridge of
 * End Stone winds from one nest to the other like a Wyrm swimming, thickest behind its head end, with ribs standing along
 * its back, moss and Breathblooms in its bends and a hollow for a Wyrm half way. It is broken in places, a leap each.
 */
public final class SkyWays {
    private SkyWays() {}

    /**
     * @param chance  chance that two neighbouring brood rocks have a way between them
     * @param breaks  breaks in a way, at most
     * @param ribs    blocks between two pairs of ribs (0: none)
     * @param blooms  chance a Breathbloom stands on a block of a way's moss
     */
    public record Params(double chance, int breaks, int ribs, double blooms) {
        public static final Params DEFAULT = new Params(0.9, 3, 8, 0.12);
    }

    /** One spot along a way's middle: where, the bearing it runs on there and its half-width; {@code gap}: in a break. */
    public record Spot(double x, double y, double z, double bearing, double half, boolean gap) {}

    /** A way from rim to rim of two brood rocks; {@code cot}: the hollow half way, as {@link SkyDressing#cots} gives them. */
    public record Way(SkyLayout.Rock a, SkyLayout.Rock b, List<Spot> path, int[] cot, long seed) {}

    private static final long SALT = 0x3A7_1E5L;
    /** Shortest and longest way, rim to rim; steepest climb between its ends; widest it sways off the straight line. */
    private static final double SHORTEST = 24, LONGEST = 190, STEEPEST = 0.32, SWAY = 13;
    /** Farthest a way's stone or ribs reach from its middle. */
    private static final int REACH = 8;
    private static final ConcurrentHashMap<Long, List<Way>> WAYS = new ConcurrentHashMap<>();

    /** The ways that leave the brood rock of Wyrm Cradle cell (i, j) for its neighbours at i + 1 and j + 1. */
    public static List<Way> from(ClusterLattice lattice, SkyLayout.Params p, int i, int j) {
        long key = SkyLayout.hash(lattice.seed(), i, j, SALT ^ p.hashCode());
        List<Way> w = WAYS.get(key);
        if (w != null) return w;
        if (WAYS.size() > 16384) WAYS.clear();
        w = new ArrayList<>(2);
        SkyLayout.Rock a = SkyLayout.cradleRock(lattice, p, i, j);
        if (a != null)
            for (int k = 0; k < 2; k++) {
                SkyLayout.Rock b = SkyLayout.cradleRock(lattice, p, i + 1 - k, j + k);
                Way one = b == null ? null : way(lattice, p, a, b, i, j, SkyLayout.mix(SkyLayout.hash(lattice.seed(), i, j, SALT) + k));
                if (one != null) w.add(one);
            }
        w = List.copyOf(w);
        WAYS.putIfAbsent(key, w);
        return w;
    }

    private static Way way(ClusterLattice lattice, SkyLayout.Params p, SkyLayout.Rock a, SkyLayout.Rock b, int i, int j, long seed) {
        Params q = p.ways();
        if (u(seed) >= q.chance()) return null;
        double far = Math.hypot(b.x() - a.x(), b.z() - a.z()), run = far - (a.radius() + b.radius()) * 1.1 - 3;
        if (run < SHORTEST || run > LONGEST || Math.abs(b.top() - a.top()) > STEEPEST * run) return null;
        double ux = (b.x() - a.x()) / far, uz = (b.z() - a.z()) / far, from = a.radius() * 1.1 + 1.5;
        int n = (int) Math.ceil(run * 1.6), waves = Math.max(1, (int) Math.round(run / 60));
        double sway = Math.min(SWAY, run * 0.14) * (u(seed + 1) < 0.5 ? -1 : 1), hump = Math.min(3, run / waves * 0.055), phase = u(seed + 2) * Math.PI * 2;
        double[] xs = new double[n + 1], zs = new double[n + 1];
        for (int k = 0; k <= n; k++) {
            double s = k / (double) n, off = sway * Math.sin(2 * Math.PI * waves * s) * Math.sqrt(Math.sin(Math.PI * s) + 1e-9);
            xs[k] = a.x() + ux * (from + run * s) - uz * off;
            zs[k] = a.z() + uz * (from + run * s) + ux * off;
        }
        int middle = n / 2, breaks = Math.min(q.breaks(), (int) (run / 26));
        double[] gaps = new double[breaks];
        for (int g = 0; g < breaks; g++) {
            gaps[g] = (g + 0.7 + 0.6 * u(seed + 10 + g)) / (breaks + 1) * n;
            // never through the hollow half way
            if (Math.abs(gaps[g] - middle) < 14) gaps[g] = middle + (gaps[g] < middle ? -14 : 14);
        }
        List<Spot> path = new ArrayList<>(n + 1);
        for (int k = 0; k <= n; k++) {
            double s = k / (double) n, bow = Math.sin(Math.PI * s);
            if (k % 4 == 0 && !clear(lattice, p, a, b, i, j, xs[k], zs[k])) return null;
            double y = a.top() + (b.top() - a.top()) * s + hump * Math.sin(2 * Math.PI * waves * s + phase) * bow;
            int k0 = Math.max(0, k - 1), k1 = Math.min(n, k + 1);
            boolean gap = false;
            for (double g : gaps) gap |= Math.hypot(xs[k] - xs[(int) g], zs[k] - zs[(int) g]) < 1.6;
            path.add(new Spot(xs[k], y, zs[k], Math.atan2(zs[k1] - zs[k0], xs[k1] - xs[k0]), 1.3 + 2.4 * Math.sin(Math.PI * Math.pow(s, 0.7)), gap));
        }
        Spot m = path.get(middle);
        return new Way(a, b, List.copyOf(path), new int[] {(int) Math.round(m.x()), (int) Math.round(m.y()) + 1, (int) Math.round(m.z())}, seed);
    }

    /** Whether a way may pass End (x, z): in the Cradle's sky, and clear of every brood rock but its own two. */
    private static boolean clear(ClusterLattice lattice, SkyLayout.Params p, SkyLayout.Rock a, SkyLayout.Rock b, int i, int j, double x, double z) {
        int bx = (int) Math.round(x), bz = (int) Math.round(z);
        if (!SkyLayout.inDomain(lattice, x, z) || SkyLayout.nearRoost(lattice, p, bx, bz, 20) || SkyMoult.at(lattice, p, bx, bz, 20) != null
                || SkyLayout.haloAt(lattice, p, bx, bz, 20) != null) return false;
        for (int di = -1; di <= 2; di++)
            for (int dj = -1; dj <= 2; dj++) {
                SkyLayout.Rock r = SkyLayout.cradleRock(lattice, p, i + di, j + dj);
                if (r != null && !r.equals(a) && !r.equals(b) && Math.hypot(r.x() - x, r.z() - z) < r.radius() + 22) return false;
            }
        return true;
    }

    /** Adds every way that may reach the chunk at block (x0, z0). */
    static void addNear(List<SkyShapes.Shape> out, ClusterLattice lattice, SkyLayout.Params p, int x0, int z0) {
        int cell = p.cradleCell(), off = (int) SWAY + REACH;
        for (int i = Math.floorDiv(x0 - off, cell) - 1; i <= Math.floorDiv(x0 + 15 + off, cell); i++)
            for (int j = Math.floorDiv(z0 - off, cell) - 1; j <= Math.floorDiv(z0 + 15 + off, cell); j++)
                for (Way w : from(lattice, p, i, j))
                    for (Spot s : w.path())
                        if (near(s, x0, z0)) {
                            out.add(new WayShape(w, p.ways(), p.dressing()));
                            break;
                        }
    }

    private static boolean near(Spot s, int x0, int z0) {
        return s.x() >= x0 - REACH && s.x() <= x0 + 15 + REACH && s.z() >= z0 - REACH && s.z() <= z0 + 15 + REACH;
    }

    private static double u(long h) {
        return SkyLayout.unit(SkyLayout.mix(h));
    }

    /** One way, written chunk by chunk. */
    public record WayShape(Way w, Params p, SkyDressing.Params dress) implements SkyShapes.Shape {
        @Override
        public void fill(int x0, int z0, Sink sink) {
            List<int[]> cots = new ArrayList<>(SkyDressing.cots(dress, w.a()));
            cots.addAll(SkyDressing.cots(dress, w.b()));
            // each column belongs to the spot of the path nearest to it
            double[] far = new double[256];
            Spot[] mine = new Spot[256];
            java.util.Arrays.fill(far, 36);
            for (Spot s : w.path()) {
                if (!near(s, x0, z0)) continue;
                for (int x = Math.max(x0, (int) s.x() - 5); x <= Math.min(x0 + 15, (int) s.x() + 6); x++)
                    for (int z = Math.max(z0, (int) s.z() - 5); z <= Math.min(z0 + 15, (int) s.z() + 6); z++) {
                        double d = (x - s.x()) * (x - s.x()) + (z - s.z()) * (z - s.z());
                        int c = (x - x0) * 16 + z - z0;
                        if (d >= far[c]) continue;
                        far[c] = d;
                        mine[c] = s;
                    }
            }
            for (int x = x0; x < x0 + 16; x++)
                for (int z = z0; z < z0 + 16; z++) {
                    Spot s = mine[(x - x0) * 16 + z - z0];
                    if (s == null || s.gap()) continue;
                    double t = Math.sqrt(far[(x - x0) * 16 + z - z0]) / (s.half() * (0.85 + 0.35 * SkyShapes.noise(w.seed() + 3, x / 3.0, z / 3.0)));
                    if (t > 1 || nearCot(cots, x, z) || SkyDressing.inCot(cotSeed(), w.cot(), x, z)) continue;
                    int top = (int) Math.round(s.y());
                    int bottom = top - 1 - (int) Math.round((1 - t * t) * s.half() * (0.6 + 0.7 * SkyShapes.noise(w.seed() + 5, x / 2.5, z / 2.5)));
                    for (int y = bottom; y <= top; y++) sink.set(x, y, z, y >= top - 1 ? Mat.END_STONE : Mat.VOID_SLATE);
                    if (t < 0.8 && SkyShapes.noise(w.seed() + 7, x / 5.0, z / 5.0) > 0.58) {
                        sink.set(x, top, z, Mat.BREATH_MOSS);
                        if (t < 0.45 && SkyLayout.unit(SkyLayout.hash(w.seed(), x, z, 0xB100)) < p.blooms()) sink.set(x, top + 1, z, Mat.BREATHBLOOM);
                    }
                    if (t < 0.8) SkyDressing.vine(dress, w.seed(), x, z, bottom, dress.vines() * 2, sink);
                }
            ribs(x0, z0, sink);
            SkyDressing.cot(dress, cotSeed(), w.cot(), x0, z0, sink);
        }

        private long cotSeed() {
            return SkyLayout.mix(w.seed() + 9);
        }

        /** Pairs of curved ribs along its back, tallest where it is thickest, open to the sky between them. */
        private void ribs(int x0, int z0, Sink sink) {
            if (p.ribs() <= 0) return;
            Spot last = w.path().get(0);
            for (Spot s : w.path()) {
                if (Math.hypot(s.x() - last.x(), s.z() - last.z()) < p.ribs()) continue;
                last = s;
                if (s.half() < 2 || !near(s, x0, z0) || Math.hypot(s.x() - w.cot()[0], s.z() - w.cot()[2]) < 6) continue;
                for (int side = -1; side <= 1; side += 2) {
                    double a = s.bearing() + side * Math.PI / 2;
                    SkyShapes.tusk(x0, z0, sink, (int) Math.round(s.x()), (int) Math.round(s.z()), Math.cos(a), Math.sin(a), s.half() * 0.85, (int) Math.round(s.y()),
                            2 + (int) Math.round(s.half()), 1.2);
                }
            }
        }

        private static boolean nearCot(List<int[]> cots, int x, int z) {
            for (int[] c : cots) if (Math.hypot(x - c[0], z - c[2]) < 5) return true;
            return false;
        }
    }
}
