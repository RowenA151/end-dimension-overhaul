package io.github.rowena151.endoverhaul.lith;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import javax.annotation.Nullable;

/**
 * Works out a wandering Lith's loop from the sky's own layout alone: pure maths on the seed, so it needs no chunk loaded
 * and may run on any thread. The sky is cut into squares; a square's loop winds round its middle at a distance that
 * comes and goes, calls at up to {@code stopsMax} islands, and climbs over whatever else lies in its way.
 */
public final class SkyRoutes {
    private SkyRoutes() {}

    /** The numbers a loop is made from (config {@code skyLiths}). {@code top}: the highest it may go; {@code perchClear}: how far it keeps from an Elder Perch. */
    public record Params(int cell, double chance, int radiusMin, int radiusMax, int stopsMax, double climb, int bottom, int top, int perchClear) {}

    /** Blocks between a loop's points; the Lith's half-width with room to turn; its height. */
    static final double STEP = 3, HALF = 4.2, BODY = 2;
    private static final int SECTORS = 14, TRIES = 32;

    /** The loop of square (i, j), or null if it has none (its chance failed, or no two islands to call at). */
    @Nullable
    public static LithRoute plan(ClusterLattice lattice, SkyLayout.Params sky, Params p, int i, int j) {
        SplittableRandom r = new SplittableRandom(lattice.seed() * 0x9E3779B97F4A7C15L ^ (i * 0xC2B2AE3D27D4EB4FL + j) * 0x165667B19E3779F9L);
        if (r.nextDouble() >= p.chance()) return null;
        Solid solid = new Solid(lattice, sky);
        for (int t = 0; t < TRIES; t++) {
            double x = (i + 0.3 + r.nextDouble() * 0.4) * p.cell(), z = (j + 0.3 + r.nextDouble() * 0.4) * p.cell();
            LithRoute route = loop(lattice, sky, p, solid, r, x, z);
            if (route != null) return route;
        }
        return null;
    }

    /** An island to call at; {@code top} is the height of its open ground, or {@link Integer#MIN_VALUE} where that is not one height. */
    private record Land(double x, double z, int radius, int top) {}

    /** Farthest a landing may lie from an islet's top: more is an arch's back, a needle's tip or a stone adrift by it. */
    static final int LANDING_OFF = 3;

    /** A place beside an island for a Lith to wait: its spot (back flush with the ground beside it), and where a rider steps off. */
    private record Berth(double x, double y, double z, double ox, double oz, double lx, double ly, double lz) {}

    @Nullable
    private static LithRoute loop(ClusterLattice lattice, SkyLayout.Params sky, Params p, Solid solid, SplittableRandom r, double cx, double cz) {
        // Which islands it calls at: one in a sector at most, none in the sectors beside it.
        List<Land> lands = lands(lattice, sky, cx, cz, p.radiusMax());
        Berth[] berths = new Berth[SECTORS];
        int stops = 0, first = r.nextInt(SECTORS);
        for (int k = 0; k < SECTORS && stops < p.stopsMax(); k++) {
            int s = (first + k * 3) % SECTORS;
            if (berths[s] != null || berths[(s + 1) % SECTORS] != null || berths[(s + SECTORS - 1) % SECTORS] != null) continue;
            List<Land> here = new ArrayList<>();
            for (Land l : lands) {
                double d = Math.hypot(l.x - cx, l.z - cz);
                if (d >= p.radiusMin() && d <= p.radiusMax() && sector(l.x - cx, l.z - cz) == s) here.add(l);
            }
            if (here.isEmpty()) continue;
            berths[s] = berth(solid, here.get(r.nextInt(here.size())), cx, cz, r);
            if (berths[s] != null) stops++;
        }
        // An island whose berth can't be reached without cutting through another is dropped, and the loop drawn again.
        while (stops >= 2) {
            double[] wander = new double[SECTORS], heights = new double[SECTORS];
            SplittableRandom w = r.split();
            for (int s = 0; s < SECTORS; s++) {
                wander[s] = p.radiusMin() + w.nextDouble() * (p.radiusMax() - p.radiusMin());
                heights[s] = w.nextDouble() * 40 - 14;
            }
            Object out = draw(lattice, sky, p, solid, cx, cz, berths, wander, heights);
            if (out instanceof LithRoute route) return route;
            int bad = (Integer) out;
            if (bad < 0) return null;
            berths[bad] = null;
            stops--;
        }
        return null;
    }

    private static int sector(double dx, double dz) {
        double a = Math.atan2(dz, dx) / (Math.PI * 2);
        return (int) ((a - Math.floor(a)) * SECTORS) % SECTORS;
    }

    /** The islands big enough to call at near (cx, cz). */
    private static List<Land> lands(ClusterLattice lattice, SkyLayout.Params sky, double cx, double cz, int range) {
        List<Land> out = new ArrayList<>();
        int sc = sky.shoalCell(), cc = sky.cradleCell();
        for (int i = Math.floorDiv((int) cx - range, sc); i <= Math.floorDiv((int) cx + range, sc); i++)
            for (int j = Math.floorDiv((int) cz - range, sc); j <= Math.floorDiv((int) cz + range, sc); j++)
                for (SkyLayout.Rock k : SkyLayout.shoals(lattice, sky, i, j)) if (k.radius() >= 5) out.add(new Land(k.x(), k.z(), k.radius(), k.top()));
        for (int i = Math.floorDiv((int) cx - range, cc); i <= Math.floorDiv((int) cx + range, cc); i++)
            for (int j = Math.floorDiv((int) cz - range, cc); j <= Math.floorDiv((int) cz + range, cc); j++) {
                SkyLayout.Rock k = SkyLayout.cradleRock(lattice, sky, i, j);
                if (k != null) out.add(new Land(k.x(), k.z(), k.radius(), Integer.MIN_VALUE));
            }
        SkyLayout.Roost roost = roostNear(lattice, sky, cx, cz, range);
        if (roost != null) for (SkyLayout.Crag c : roost.crags()) if (!c.main()) out.add(new Land(c.x(), c.z(), c.radius(), Integer.MIN_VALUE));
        return out;
    }

    @Nullable
    private static SkyLayout.Roost roostNear(ClusterLattice lattice, SkyLayout.Params sky, double x, double z, int margin) {
        if (!SkyLayout.nearRoost(lattice, sky, x, z, margin)) return null;
        int e = lattice.settings().endScale();
        Cluster c = lattice.nearestCluster(x / e, z / e);
        return SkyLayout.roost(lattice, sky, c);
    }

    /** A berth off {@code l}'s rim, on the side toward or away from the loop's middle; null if its rim has none that fits. */
    @Nullable
    private static Berth berth(Solid solid, Land l, double cx, double cz, SplittableRandom r) {
        double to = Math.atan2(l.z - cz, l.x - cx) + (r.nextBoolean() ? 0 : Math.PI);
        for (int k = 0; k < 12; k++) {
            double a = to + (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2) * Math.PI / 9, dx = Math.cos(a), dz = Math.sin(a);
            // From the middle out: the last ground before the open air is where a rider steps off.
            int edge = -1, ground = 0;
            for (int d = 1; d <= l.radius * 2 + 6; d++) {
                int top = solid.top(l.x + dx * d, l.z + dz * d);
                if (top == Integer.MIN_VALUE) break;
                edge = d;
                ground = top;
            }
            if (edge < 3 || l.top != Integer.MIN_VALUE && Math.abs(ground - l.top) > LANDING_OFF) continue;
            double y = ground + 1 - BODY;
            // The spot: as near the rim as the whole body fits, its back flush with the ground there.
            for (double d = edge + 2.5; d <= edge + 4.5; d += 0.5) {
                double x = l.x + dx * d + 0.5, z = l.z + dz * d + 0.5;
                if (!solid.open(x, z, 2.9, y - 0.5, y + BODY + 2.5)) continue;
                double step = edge - 1;
                int foot = solid.top(l.x + dx * step, l.z + dz * step);
                if (foot == Integer.MIN_VALUE || Math.abs(foot - ground) > 1 || l.top != Integer.MIN_VALUE && Math.abs(foot - l.top) > LANDING_OFF || !solid.open(l.x + dx * step, l.z + dz * step, 0, foot + 1, foot + 2)) break;
                return new Berth(x, y, z, dx, dz, Math.floor(l.x + dx * step) + 0.5, foot + 1, Math.floor(l.z + dz * step) + 0.5);
            }
        }
        return null;
    }

    /** The loop through {@code berths}; or the sector of one that can't be reached cleanly, or -1 if no loop fits here at all. */
    private static Object draw(ClusterLattice lattice, SkyLayout.Params sky, Params p, Solid solid, double cx, double cz, Berth[] berths, double[] wander, double[] heights) {
        // Its corners: a berth with a run in and a run out along its island's rim, or a free turn at a distance of its own.
        List<double[]> corners = new ArrayList<>();
        double level = 0;
        int n = 0;
        for (Berth b : berths) if (b != null) {
            level += b.y;
            n++;
        }
        level /= n;
        for (int s = 0; s < SECTORS; s++) {
            Berth b = berths[s];
            if (b == null) {
                double a = (s + 0.5) / SECTORS * Math.PI * 2;
                corners.add(new double[] {cx + Math.cos(a) * wander[s], Math.max(p.bottom() + 8, level + heights[s]), cz + Math.sin(a) * wander[s], -1});
                continue;
            }
            // Along the rim the way the loop goes round, swinging a little out from the island before and after.
            double tx = -b.oz, tz = b.ox;
            if (tx * -(b.z - cz) + tz * (b.x - cx) < 0) {
                tx = -tx;
                tz = -tz;
            }
            corners.add(new double[] {b.x - tx * 16 + b.ox * 7, b.y, b.z - tz * 16 + b.oz * 7, -1});
            corners.add(new double[] {b.x, b.y, b.z, s});
            corners.add(new double[] {b.x + tx * 16 + b.ox * 7, b.y, b.z + tz * 16 + b.oz * 7, -1});
        }
        // Drawn smooth, then cut into even steps with each berth exactly on one.
        List<double[]> line = new ArrayList<>();
        List<Integer> at = new ArrayList<>(), who = new ArrayList<>();
        int m = corners.size(), start = 0;
        while (corners.get(start)[3] < 0) start++;
        for (int from = start; from < start + m; ) {
            int to = from + 1;
            while (corners.get(to % m)[3] < 0) to++;
            at.add(line.size());
            who.add((int) corners.get(from % m)[3]);
            leg(corners, from, to, line);
            from = to;
        }
        double[][] pts = line.toArray(new double[0][]);
        int len = pts.length;
        // Over everything in the way: each point as high as the ground near it asks, the climb there and back eased.
        double[] y = new double[len];
        double rise = p.climb() * STEP;
        for (int k = 0; k < len; k++) {
            y[k] = pts[k][1];
            // Never higher or lower than an even climb from each berth allows.
            for (int a : at) {
                int d = Math.min(Math.abs(k - a), len - Math.abs(k - a));
                y[k] = Math.clamp(y[k], pts[a][1] - rise * d, pts[a][1] + rise * d);
            }
        }
        ease(y, rise);
        boolean[] fixed = new boolean[len];
        for (int a : at) for (int d = -1; d <= 1; d++) fixed[Math.floorMod(a + d, len)] = true;
        for (int round = 0; ; round++) {
            boolean clean = true;
            double[] need = y.clone();
            for (int k = 0; k < len; k++) {
                if (fixed[k]) continue;
                double over = solid.over(pts[k][0], pts[k][2], HALF, y[k] - 2, y[k] + BODY + 3);
                if (over == Double.NEGATIVE_INFINITY) continue;
                need[k] = over + 3;
                clean = false;
            }
            if (clean) break;
            if (round >= 12) return who.get(nearestStop(at, worst(need, y), len));
            ease(need, rise);
            // A berth may not be lifted off its island.
            for (int k = 0; k < at.size(); k++)
                for (int d = -1; d <= 1; d++) if (need[Math.floorMod(at.get(k) + d, len)] > pts[at.get(k)][1] + 0.01) return who.get(k);
            y = need;
        }
        SkyLayout.Roost roost = roostNear(lattice, sky, cx, cz, p.radiusMax() + 40);
        for (int k = 0; k < len; k++) {
            pts[k][1] = y[k];
            if (y[k] > p.top() || y[k] < p.bottom() + 2) return -1;
            if (roost != null && p.perchClear() > 0 && Math.abs(y[k] - roost.nest()[1]) < p.perchClear()
                    && Math.hypot(pts[k][0] - roost.nest()[0], pts[k][2] - roost.nest()[2]) < p.perchClear()) return -1;
        }
        List<LithRoute.Stop> stops = new ArrayList<>();
        for (int k = 0; k < at.size(); k++) {
            Berth b = berths[who.get(k)];
            stops.add(new LithRoute.Stop(at.get(k), b.lx, b.ly, b.lz));
        }
        // Walked once more as the Lith will go it, for what the points beside a berth, tied to its height, may clip.
        LithRoute route = new LithRoute(pts, stops);
        int steps = (int) (route.length() * 2);
        for (int k = 0; k < steps; k++) {
            double[] at0 = route.point(k / (double) steps);
            if (!solid.open(at0[0], at0[2], 2.1, at0[1] + 0.05, at0[1] + BODY + 1)) return who.get(nearestStop(at, (int) ((long) k * len / steps), len));
        }
        return route;
    }

    /** Lifts points until none lies more than {@code rise} under the next: every climb is an even one. */
    private static void ease(double[] y, double rise) {
        int len = y.length;
        for (int k = 0; k < 2 * len; k++) y[(k + 1) % len] = Math.max(y[(k + 1) % len], y[k % len] - rise);
        for (int k = 2 * len; k > 0; k--) y[(k - 1) % len] = Math.max(y[(k - 1) % len], y[k % len] - rise);
    }

    private static int worst(double[] need, double[] y) {
        int out = 0;
        for (int k = 0; k < y.length; k++) if (need[k] - y[k] > need[out] - y[out]) out = k;
        return out;
    }

    private static int nearestStop(List<Integer> at, int k, int len) {
        int best = 0, least = Integer.MAX_VALUE;
        for (int i = 0; i < at.size(); i++) {
            int d = Math.abs(at.get(i) - k);
            d = Math.min(d, len - d);
            if (d < least) {
                least = d;
                best = i;
            }
        }
        return best;
    }

    /** Adds the points of the smooth line from corner {@code from} up to (not with) corner {@code to}, about {@link #STEP} apart. */
    private static void leg(List<double[]> c, int from, int to, List<double[]> out) {
        int m = c.size();
        List<double[]> fine = new ArrayList<>();
        for (int i = from; i < to; i++) {
            double[] a = c.get(Math.floorMod(i - 1, m)), b = c.get(i % m), d = c.get((i + 1) % m), e = c.get((i + 2) % m);
            int n = Math.max(4, (int) Math.ceil(LithRoute.dist(Arrays.copyOf(b, 3), Arrays.copyOf(d, 3))));
            for (int k = 0; k < n; k++) fine.add(centripetal(a, b, d, e, k / (double) n));
        }
        fine.add(Arrays.copyOf(c.get(to % m), 3));
        double total = 0;
        for (int i = 1; i < fine.size(); i++) total += LithRoute.dist(fine.get(i - 1), fine.get(i));
        int n = Math.max(2, (int) Math.round(total / STEP));
        double gone = 0;
        int i = 1;
        for (int k = 0; k < n; k++) {
            double want = total * k / n;
            while (i < fine.size() - 1 && gone + LithRoute.dist(fine.get(i - 1), fine.get(i)) < want) gone += LithRoute.dist(fine.get(i - 1), fine.get(i++));
            double[] a = fine.get(i - 1), b = fine.get(i);
            double t = Math.min(1, (want - gone) / Math.max(1e-9, LithRoute.dist(a, b)));
            out.add(new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t});
        }
    }

    /** A centripetal Catmull-Rom curve from b to c: no loops or cusps however unevenly the corners lie. */
    private static double[] centripetal(double[] a, double[] b, double[] c, double[] d, double u) {
        double t1 = knot(a, b), t2 = t1 + knot(b, c), t3 = t2 + knot(c, d), t = t1 + (t2 - t1) * u;
        double[] out = new double[3];
        for (int k = 0; k < 3; k++) {
            double a1 = (t1 - t) / t1 * a[k] + t / t1 * b[k];
            double a2 = (t2 - t) / (t2 - t1) * b[k] + (t - t1) / (t2 - t1) * c[k];
            double a3 = (t3 - t) / (t3 - t2) * c[k] + (t - t2) / (t3 - t2) * d[k];
            double b1 = (t2 - t) / t2 * a1 + t / t2 * a2, b2 = (t3 - t) / (t3 - t1) * a2 + (t - t1) / (t3 - t1) * a3;
            out[k] = (t2 - t) / (t2 - t1) * b1 + (t - t1) / (t2 - t1) * b2;
        }
        return out;
    }

    private static double knot(double[] a, double[] b) {
        double x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2];
        return Math.max(1e-4, Math.sqrt(Math.sqrt(x * x + y * y + z * z)));
    }

    /** What the sky's islands fill, column by column, read from their shapes a chunk at a time. */
    private static final class Solid {
        private final ClusterLattice lattice;
        private final SkyLayout.Params sky;
        /** Per chunk, each column's filled heights as a bit set; null for a chunk with nothing in it. */
        private final Map<Long, java.util.BitSet[]> chunks = new HashMap<>();
        /** Per chunk, each column's highest block a rider can stand on: not what grows, lies or is poured there. */
        private final Map<Long, int[]> grounds = new HashMap<>();
        private static final java.util.Set<SkyShapes.Mat> NO_GROUND = java.util.EnumSet.of(SkyShapes.Mat.VINE, SkyShapes.Mat.VINE_RIPE, SkyShapes.Mat.VINE_TIP,
                SkyShapes.Mat.CRYSTAL_CLUSTER_DOWN, SkyShapes.Mat.BREATHBLOOM, SkyShapes.Mat.CHORUS, SkyShapes.Mat.CHORUS_FLOWER, SkyShapes.Mat.TEARS,
                SkyShapes.Mat.SPORE_PUFF, SkyShapes.Mat.DRIFT_CRYSTAL, SkyShapes.Mat.WYRM_EGG, SkyShapes.Mat.END_ROD);

        Solid(ClusterLattice lattice, SkyLayout.Params sky) {
            this.lattice = lattice;
            this.sky = sky;
        }

        @Nullable
        private java.util.BitSet column(int x, int z) {
            int x0 = x >> 4 << 4, z0 = z >> 4 << 4;
            long key = (long) x0 << 32 ^ z0 & 0xFFFFFFFFL;
            java.util.BitSet[] c = chunks.get(key);
            if (c == null && !chunks.containsKey(key)) {
                List<SkyShapes.Shape> shapes = SkyLayout.shapesNear(lattice, sky, x0, z0);
                if (!shapes.isEmpty()) {
                    java.util.BitSet[] made = new java.util.BitSet[256];
                    int[] ground = new int[256];
                    Arrays.fill(ground, Integer.MIN_VALUE);
                    for (SkyShapes.Shape s : shapes)
                        s.fill(x0, z0, (bx, by, bz, mat) -> {
                            int i = (bx & 15) << 4 | bz & 15;
                            if (by < 0) return;
                            if (made[i] == null) made[i] = new java.util.BitSet(512);
                            made[i].set(by);
                            if (!NO_GROUND.contains(mat)) ground[i] = Math.max(ground[i], by);
                        });
                    grounds.put(key, ground);
                    c = made;
                }
                chunks.put(key, c);
            }
            return c == null ? null : c[(x & 15) << 4 | z & 15];
        }

        /** The highest ground at (x, z); {@link Integer#MIN_VALUE} for a column with none. */
        int top(double x, double z) {
            int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
            column(bx, bz);
            int[] g = grounds.get((long) (bx >> 4 << 4) << 32 ^ (bz >> 4 << 4) & 0xFFFFFFFFL);
            return g == null ? Integer.MIN_VALUE : g[(bx & 15) << 4 | bz & 15];
        }

        boolean open(double x, double z, double half, double lo, double hi) {
            return over(x, z, half, lo, hi) == Double.NEGATIVE_INFINITY;
        }

        /**
         * With anything filled between {@code lo} and {@code hi} within {@code half} of (x, z): the top of what stands
         * there, straight up from it; minus infinity if it is all open.
         */
        double over(double x, double z, double half, double lo, double hi) {
            double out = Double.NEGATIVE_INFINITY;
            for (int bx = (int) Math.floor(x - half); bx <= Math.floor(x + half); bx++)
                for (int bz = (int) Math.floor(z - half); bz <= Math.floor(z + half); bz++) {
                    java.util.BitSet b = column(bx, bz);
                    if (b == null) continue;
                    int hit = b.nextSetBit(Math.max(0, (int) Math.floor(lo)));
                    if (hit < 0 || hit > hi) continue;
                    out = Math.max(out, b.nextClearBit(hit));
                }
            return out;
        }
    }
}
