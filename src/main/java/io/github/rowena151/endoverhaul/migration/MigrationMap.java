package io.github.rowena151.endoverhaul.migration;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkySolid;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import javax.annotation.Nullable;

/**
 * Where the sky's fish migrate (docs/22): from the seed and the sky's own layout alone, so the same world always has the
 * same routes. Pure maths, safe on any thread, and slow (a flyway leg takes about a tenth of a second, some half a second): never ask it on the
 * server's own thread, {@link Migrations} does the asking.
 *
 * <p><b>Flyways</b>, the Skyrays': lines that cross the whole sky, some running east or west and some north or south, one of
 * each through every {@code flywayCell} square. Every line runs one way for ever and its neighbour runs back. In each square
 * the two meet at a waypoint: over a Fixed Star if a Halo stands there, beside the High Roost if one does, else in the open.
 * <b>Rounds</b>, the Moonfish's: short closed loops round a group of Shoals islets.
 * <b>Climbs</b>, the Skylances': closed loops that rise from just over an islet to a flyway and join it, the way it runs.
 * <b>Undertows</b>, the Gloamfish's: closed loops low over the void-tear sea that come up over one shoal of the deep layer.
 */
public final class MigrationMap {
    public enum Kind {
        FLYWAY, ROUND, CLIMB, UNDERTOW;

        /** Whether it is a loop: all but the flyways, which run on for ever. */
        public boolean closed() {
            return this != FLYWAY;
        }

        /** Whether it runs in the deep void and not in the sky. */
        public boolean deep() {
            return this == UNDERTOW;
        }
    }

    /**
     * One stretch: a flyway's leg from one waypoint to the next ({@code axis} 0 east-west, 1 north-south; {@code line} which
     * line; {@code leg} counts waypoints the way it runs), the round or undertow of square ({@code line}, {@code leg}), or a climb
     * to a flyway (its axis and line; {@code leg} is {@link #SLOTS} times the flyway's leg, plus which climb of that one).
     */
    public record Key(Kind kind, int axis, int line, long leg) {}

    /** The numbers routes are made from (config {@code migration}). {@code top}: the highest a fish may go; {@code climbs}: most to one leg of a flyway. */
    public record Params(int flywayCell, int flywayY, int flywayBend, int flywayDip, int roundCell, double roundChance, int roundMin, int roundMax, int climbs, int climbWide,
            int undertowCell, double undertowChance, int undertowMin, int undertowMax, int undertowLow, int undertowHigh, int bottom, int top, int perchClear) {
        public static final Params DEFAULT = new Params(3072, 398, 140, 44, 640, 0.75, 55, 95, 4, 240, 384, 0.8, 50, 85, -42, 24, 304, 436, 48);
    }

    /** Climbs a flyway's leg has room for in a {@link Key}. */
    public static final int SLOTS = 16;
    /** The deep void's lowest: the tear sea. */
    static final int DEEP_BOTTOM = -56;

    /** How far aside of its line a route may be bent round what is in the way. */
    static final int REACH = 60, ROUND_REACH = 30, DEEP_REACH = 40;
    private static final long FLY = 0xF1_7A_11L, ROUND = 0x20_0D_5L, UNDER = 0x6_10A_3L;

    private final ClusterLattice lattice;
    private final SkyLayout.Params sky;
    private final Params p;
    private final ConcurrentMap<Long, double[]> waypoints = new ConcurrentHashMap<>();
    private final ConcurrentMap<Key, java.util.Optional<MigrationRoute>> legs = new ConcurrentHashMap<>();
    /** Makes the deep void's air from its lowest height; null: there is no deep layer. */
    @Nullable
    private final java.util.function.IntFunction<DeepAir> deep;

    public MigrationMap(ClusterLattice lattice, SkyLayout.Params sky, Params p, @Nullable java.util.function.IntFunction<DeepAir> deep) {
        this.deep = deep;
        this.lattice = lattice;
        this.sky = sky;
        this.p = p;
    }

    public Params params() {
        return p;
    }

    // ---- hashing ----

    private double unit(long a, long b, long salt) {
        long h = lattice.seed() ^ a * 0x9E3779B97F4A7C15L ^ Long.rotateLeft(b * 0xC2B2AE3D27D4EB4FL, 21) ^ salt * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
    }

    // ---- flyways ----

    /** Which way line {@code line} of {@code axis} runs: 1 east (or south), -1 west (or north). Neighbours run opposite ways. */
    public int direction(int axis, int line) {
        return (line & 1) == (unit(axis, 0, FLY) < 0.5 ? 0 : 1) ? 1 : -1;
    }

    /** The square of the {@code n}th waypoint along a flyway, the way it runs. */
    private int[] square(int axis, int line, long n) {
        int k = (int) (n * direction(axis, line));
        return axis == 0 ? new int[] {k, line} : new int[] {line, k};
    }

    private RouteFinder finder(int reach) {
        SkySolid solid = new SkySolid(lattice, sky);
        int floor = p.bottom();
        return new RouteFinder((cx, cz) -> {
            long m = 0;
            int c = RouteFinder.CELL;
            for (int x = cx * c; x < cx * c + c; x++)
                for (int z = cz * c; z < cz * c + c; z++) {
                    BitSet b = solid.column(x, z);
                    if (b == null) continue;
                    for (int y = b.nextSetBit(floor); y >= 0 && y - floor < 64 * c; y = b.nextSetBit(y + 1)) m |= 1L << (y - floor) / c;
                }
            return m | perch(cx * c + c / 2, cz * c + c / 2);
        }, floor, p.top(), reach);
    }

    /** The air round an Elder Perch, as filled heights: routes leave it to the dragons. */
    private long perch(int x, int z) {
        if (p.perchClear() <= 0 || !SkyLayout.nearRoost(lattice, sky, x, z, p.perchClear())) return 0;
        int e = lattice.settings().endScale();
        int[] nest = SkyLayout.roost(lattice, sky, lattice.nearestCluster(x / (double) e, z / (double) e)).nest();
        double half = p.perchClear() * p.perchClear() - Math.pow(nest[0] - x, 2) - Math.pow(nest[2] - z, 2);
        if (half <= 0) return 0;
        half = Math.sqrt(half);
        long m = 0;
        for (int k = 0; k < 64; k++) if (Math.abs(p.bottom() + (k + 0.5) * RouteFinder.CELL - nest[1]) < half) m |= 1L << k;
        return m;
    }

    /** Where the flyways of square (i, j) cross: over its Halo's star, beside its Roost, or in open air. x, y, z. */
    public double[] waypoint(int i, int j) {
        if (waypoints.size() > 8192) waypoints.clear();
        return waypoints.computeIfAbsent((long) i << 32 ^ j & 0xFFFFFFFFL, k -> makeWaypoint(i, j));
    }

    private double[] makeWaypoint(int i, int j) {
        int cell = p.flywayCell();
        List<double[]> tries = new ArrayList<>();
        // A Roost: off its rim, on the side of the square's middle.
        double mx = (i + 0.5) * cell, mz = (j + 0.5) * cell;
        int e = lattice.settings().endScale();
        Cluster c = lattice.nearestCluster(mx / e, mz / e);
        double rx = c.centerX() * (double) e, rz = c.centerZ() * (double) e;
        if (Math.floorDiv((long) rx, (long) cell) == i && Math.floorDiv((long) rz, (long) cell) == j) {
            double to = Math.atan2(mz - rz, mx - rx), r = SkyLayout.roostRadius(lattice, sky, c) + 24;
            for (int k = 0; k < 9; k++) {
                double a = to + (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2) * 0.35;
                tries.add(new double[] {rx + Math.cos(a) * r, rz + Math.sin(a) * r});
            }
        }
        // A Halo, well inside the square: the one nearest its middle, right over the star.
        SkyLayout.Halo best = null;
        int hc = sky.haloCell();
        for (int a = Math.floorDiv(i * cell, hc); a <= Math.floorDiv((i + 1) * cell - 1, hc); a++)
            for (int b = Math.floorDiv(j * cell, hc); b <= Math.floorDiv((j + 1) * cell - 1, hc); b++) {
                SkyLayout.Halo h = SkyLayout.halo(lattice, sky, a, b);
                if (h != null && Math.max(Math.abs(h.x() - mx), Math.abs(h.z() - mz)) < cell * 0.4
                        && (best == null || Math.hypot(h.x() - mx, h.z() - mz) < Math.hypot(best.x() - mx, best.z() - mz))) best = h;
            }
        if (best != null) tries.add(new double[] {best.x() + 0.5, best.z() + 0.5});
        for (int k = 0; k < 12; k++) tries.add(new double[] {mx + (unit(i, j, FLY + 10 + k) - 0.5) * cell * 0.4, mz + (unit(i, j, FLY + 40 + k) - 0.5) * cell * 0.4});
        RouteFinder f = finder(REACH);
        // With room all round it if there is such a place, so that a way in and a way out are sure to be found.
        for (int room = 24; room >= 0; room -= 24) for (double[] t : tries) if (roomy(f, t[0], t[1], room)) return new double[] {t[0], p.flywayY(), t[1]};
        double[] t = tries.get(tries.size() - 1);
        return new double[] {t[0], p.flywayY(), t[1]};
    }

    private boolean roomy(RouteFinder f, double x, double z, int room) {
        for (int r = room; r > 0; r -= 12)
            for (int k = 0; k < 8; k++) if (!f.open(x + Math.cos(k * Math.PI / 4) * r, p.flywayY(), z + Math.sin(k * Math.PI / 4) * r)) return false;
        return f.open(x, p.flywayY(), z);
    }

    /** The line a flyway's leg would take through an empty sky: a long bend past its waypoints, dipping toward the islets. */
    private double[][] wish(Key k) {
        double[][] w = new double[4][];
        for (int n = 0; n < 4; n++) {
            int[] s = square(k.axis(), k.line(), k.leg() - 1 + n);
            w[n] = waypoint(s[0], s[1]);
        }
        double amp = (unit(k.line(), k.leg(), FLY + 100 + k.axis()) * 2 - 1) * p.flywayBend(), phase = unit(k.line(), k.leg(), FLY + 102 + k.axis()) * Math.PI * 2;
        double dip = unit(k.line(), k.leg(), FLY + 104 + k.axis()) * p.flywayDip();
        double dx = w[2][0] - w[1][0], dz = w[2][2] - w[1][2], l = Math.max(1, Math.hypot(dx, dz));
        return RouteFinder.sample(u -> {
            double u2 = u * u, u3 = u2 * u, s = Math.sin(Math.PI * u), ease = s * s;
            double[] out = new double[3];
            for (int a = 0; a < 3; a += 2)
                out[a] = (2 * u3 - 3 * u2 + 1) * w[1][a] + (u3 - 2 * u2 + u) * (w[2][a] - w[0][a]) / 2 + (3 * u2 - 2 * u3) * w[2][a] + (u3 - u2) * (w[3][a] - w[1][a]) / 2;
            double off = amp * ease * Math.sin(Math.PI * 4 * u + phase);
            out[0] += -dz / l * off;
            out[2] += dx / l * off;
            out[1] = p.flywayY() - dip * ease * (0.6 + 0.4 * Math.sin(Math.PI * 6 * u + phase));
            return out;
        }, 256);
    }

    // ---- rounds ----

    /** The middle of square (i, j)'s round: on its biggest Shoals islet that leaves the loop inside the square; null for none. */
    @Nullable
    private SkyLayout.Rock middle(int i, int j) {
        if (unit(i, j, ROUND) >= p.roundChance()) return null;
        int cell = p.roundCell(), in = p.roundMax() + ROUND_REACH, sc = sky.shoalCell();
        SkyLayout.Rock best = null;
        for (int a = Math.floorDiv(i * cell, sc) - 1; a <= Math.floorDiv((i + 1) * cell, sc) + 1; a++)
            for (int b = Math.floorDiv(j * cell, sc) - 1; b <= Math.floorDiv((j + 1) * cell, sc) + 1; b++)
                for (SkyLayout.Rock r : SkyLayout.shoals(lattice, sky, a, b)) {
                    if (r.x() < i * cell + in || r.x() >= (i + 1) * cell - in || r.z() < j * cell + in || r.z() >= (j + 1) * cell - in) continue;
                    if (best == null || r.radius() > best.radius()) best = r;
                }
        return best;
    }

    @Nullable
    private double[][] round(int i, int j) {
        SkyLayout.Rock m = middle(i, j);
        if (m == null) return null;
        RouteFinder f = finder(ROUND_REACH);
        double wide = p.roundMin() + unit(i, j, ROUND + 1) * (p.roundMax() - p.roundMin()), phase = unit(i, j, ROUND + 2) * Math.PI * 2;
        double y = Math.clamp(m.top() + 9, p.bottom() + 12, p.top() - 12);
        int way = unit(i, j, ROUND + 3) < 0.5 ? 1 : -1;
        java.util.function.DoubleFunction<double[]> ring = a -> {
            double r = wide * (1 + 0.16 * Math.sin(2 * a + phase) + 0.1 * Math.sin(3 * a - phase));
            return new double[] {m.x() + Math.cos(a) * r, y + 8 * Math.sin(2 * a - phase), m.z() + Math.sin(a) * r};
        };
        for (int k = 0; k < 16; k++) {
            double start = phase + k * Math.PI / 8;
            double[] s = ring.apply(start);
            if (!f.open(s[0], s[1], s[2])) continue;
            double[][] line = f.thread(RouteFinder.sample(u -> ring.apply(start + way * u * Math.PI * 2), 128), true);
            if (line != null) return java.util.Arrays.copyOf(line, line.length - 1);
        }
        return null;
    }

    // ---- climbs ----

    /** The flyway leg that climb {@code k} joins. */
    private static Key joined(Key k) {
        return new Key(Kind.FLYWAY, k.axis(), k.line(), Math.floorDiv(k.leg(), SLOTS));
    }

    /**
     * A climb: a loop with an islet under its foot and its head on the flyway, where the two run the same way. The nearest
     * fitting islet by its own share of the leg; null if there is none that a loop no steeper than a glider's nose can reach.
     */
    @Nullable
    private double[][] climb(Key k) {
        int n = (int) Math.floorMod(k.leg(), (long) SLOTS);
        MigrationRoute fly = n < p.climbs() ? leg(joined(k)) : null;
        if (fly == null) return null;
        double from = 0.05 + 0.9 * n / p.climbs(), to = 0.05 + 0.9 * (n + 1) / p.climbs();
        int sc = sky.shoalCell(), wide = p.climbWide();
        java.util.Set<Long> cells = new java.util.LinkedHashSet<>();
        for (double u = from; u <= to; u += sc / 2.0 / fly.length()) {
            double[] at = fly.point(u);
            for (int a = Math.floorDiv((int) at[0] - wide, sc); a <= Math.floorDiv((int) at[0] + wide, sc); a++)
                for (int b = Math.floorDiv((int) at[2] - wide, sc); b <= Math.floorDiv((int) at[2] + wide, sc); b++) cells.add((long) a << 32 ^ b & 0xFFFFFFFFL);
        }
        // the islet, the height of the loop's foot over it, where on the leg it joins and how far across it is
        record Foot(SkyLayout.Rock rock, double y, double along, double across) {}
        List<Foot> feet = new ArrayList<>();
        for (long c : cells)
            for (SkyLayout.Rock r : SkyLayout.shoals(lattice, sky, (int) (c >> 32), (int) c)) {
                double along = fly.near(r.x(), p.flywayY(), r.z()).along(), y = Math.max(r.top() + 9, p.bottom() + 12);
                double[] at = fly.point(along);
                double across = Math.hypot(at[0] - r.x(), at[2] - r.z()), up = at[1] - y;
                if (along >= from && along < to && up >= 20 && across >= Math.max(110, up * 2.5) && across <= wide) feet.add(new Foot(r, y, along, across));
            }
        feet.sort(java.util.Comparator.comparingDouble(Foot::across));
        for (Foot f : feet.subList(0, Math.min(6, feet.size()))) {
            double[] at = fly.point(f.along()), way = fly.heading(f.along());
            double mx = (at[0] + f.rock().x()) / 2, mz = (at[2] + f.rock().z()) / 2, r = f.across() / 2, a0 = Math.atan2(at[2] - mz, at[0] - mx);
            int run = -Math.sin(a0) * way[0] + Math.cos(a0) * way[2] > 0 ? 1 : -1;
            double[][] line = finder(ROUND_REACH).thread(RouteFinder.sample(u -> {
                double a = a0 + run * u * Math.PI * 2, high = (1 + Math.cos(u * Math.PI * 2)) / 2;
                return new double[] {mx + Math.cos(a) * r, f.y() + (at[1] - f.y()) * high, mz + Math.sin(a) * r};
            }, 128), true);
            if (line != null) return java.util.Arrays.copyOf(line, line.length - 1);
        }
        return null;
    }

    // ---- undertows ----

    /** An undertow: a loop low over the sea that rises over one shoal, where whoever it carries can be let down. */
    @Nullable
    private double[][] undertow(int i, int j) {
        if (deep == null || unit(i, j, UNDER) >= p.undertowChance()) return null;
        DeepAir air = deep.apply(DEEP_BOTTOM);
        var s = air.landing(i, j, p.undertowCell(), 24);
        if (s == null) return null;
        RouteFinder f = new RouteFinder(air, DEEP_BOTTOM, p.undertowHigh(), DEEP_REACH);
        double ground = Double.isNaN(air.top(s.x(), s.z())) ? s.top() : air.top(s.x(), s.z()), high = ground + 9;
        while (high < ground + 20 && !f.open(s.x(), high, s.z())) high++;
        if (!f.open(s.x(), high, s.z())) return null;
        double top = high, low = p.undertowLow(), turn = unit(i, j, UNDER + 1) * Math.PI * 2;
        int way = unit(i, j, UNDER + 2) < 0.5 ? 1 : -1;
        double[][] best = null;
        double lowest = Double.MAX_VALUE;
        for (int k = 0; k < 6; k++) {
            // The shoal lies on the loop's rim. Of the ways round the loop may lie, the one with the least rock to climb over;
            // the first that has next to none will do.
            double a0 = turn + k * Math.PI / 3, r = p.undertowMin() + unit(i, j, UNDER + 3 + k) * (p.undertowMax() - p.undertowMin());
            double mx = s.x() - Math.cos(a0) * r, mz = s.z() - Math.sin(a0) * r;
            double[][] line = f.thread(RouteFinder.sample(u -> {
                double a = a0 + way * u * Math.PI * 2, up = (1 + Math.cos(u * Math.PI * 2)) / 2;
                return new double[] {mx + Math.cos(a) * r, low + (top - low) * up, mz + Math.sin(a) * r};
            }, 128), true);
            if (line == null) continue;
            double mean = java.util.Arrays.stream(line).mapToDouble(at -> at[1]).average().orElse(0);
            if (mean >= lowest) continue;
            lowest = mean;
            best = java.util.Arrays.copyOf(line, line.length - 1);
            if (mean < (low + top) / 2 + 3) break;
        }
        return best;
    }

    // ---- what is where ----

    /** A flyway's leg, kept: its climbs are asked for soon after it. */
    @Nullable
    private MigrationRoute leg(Key k) {
        var r = legs.get(k);
        if (r != null) return r.orElse(null);
        double[][] pts = finder(REACH).thread(wish(k), false);
        r = java.util.Optional.ofNullable(pts == null ? null : new MigrationRoute(pts, false));
        if (legs.size() > 64) legs.clear();
        legs.put(k, r);
        return r.orElse(null);
    }

    /** The route of {@code k}; null if that square has none. The same key always gives the same route. */
    @Nullable
    public MigrationRoute plan(Key k) {
        double[][] pts = switch (k.kind()) {
            case FLYWAY -> null;
            case ROUND -> round(k.line(), (int) k.leg());
            case CLIMB -> climb(k);
            case UNDERTOW -> undertow(k.line(), (int) k.leg());
        };
        return k.kind() == Kind.FLYWAY ? leg(k) : pts == null ? null : new MigrationRoute(pts, true);
    }

    /** Every stretch in the sky that may pass within {@code range} (sideways) of (x, z). */
    public List<Key> near(double x, double z, int range) {
        List<Key> out = new ArrayList<>();
        int climbs = Math.min(SLOTS, p.climbs());
        int cell = p.flywayCell(), ci = (int) Math.floor(x / cell), cj = (int) Math.floor(z / cell), slack = range + REACH + 40;
        for (int axis = 0; axis < 2; axis++)
            for (int d = -1; d <= 1; d++) {
                int line = (axis == 0 ? cj : ci) + d, run = direction(axis, line);
                for (int n = -2; n <= 1; n++) {
                    // waypoints lie inside their squares: the legs that touch this one end in it or a neighbour
                    long leg = (long) (axis == 0 ? ci : cj) * run + n;
                    Key k = new Key(Kind.FLYWAY, axis, line, leg);
                    double off = Double.MAX_VALUE;
                    for (double[] w : wish(k)) off = Math.min(off, Math.max(Math.abs(w[0] - x), Math.abs(w[2] - z)));
                    if (off <= slack) out.add(k);
                    if (off <= slack + p.climbWide() + ROUND_REACH) for (int c = 0; c < climbs; c++) out.add(new Key(Kind.CLIMB, axis, line, leg * SLOTS + c));
                }
            }
        if (p.roundChance() > 0) squares(Kind.ROUND, p.roundCell(), x, z, range, out);
        return out;
    }

    /** Every stretch in the deep void that may pass within {@code range} (sideways) of (x, z). */
    public List<Key> nearDeep(double x, double z, int range) {
        List<Key> out = new ArrayList<>();
        // a loop may reach out of its square, by its own width and a little
        if (deep != null && p.undertowChance() > 0) squares(Kind.UNDERTOW, p.undertowCell(), x, z, range + 2 * p.undertowMax() + DEEP_REACH, out);
        return out;
    }

    private static void squares(Kind k, int cell, double x, double z, int range, List<Key> out) {
        for (int i = (int) Math.floor((x - range) / cell); i <= Math.floor((x + range) / cell); i++)
            for (int j = (int) Math.floor((z - range) / cell); j <= Math.floor((z + range) / cell); j++) out.add(new Key(k, 0, i, j));
    }

    /** About how far (sideways) {@code k} passes from (x, z), without planning it: for sorting. */
    public double rough(Key k, double x, double z) {
        if (k.kind() == Kind.ROUND || k.kind() == Kind.UNDERTOW) {
            int cell = k.kind() == Kind.ROUND ? p.roundCell() : p.undertowCell();
            return Math.hypot((k.line() + 0.5) * cell - x, (k.leg() + 0.5) * cell - z);
        }
        double best = Double.MAX_VALUE;
        double[][] w = wish(k.kind() == Kind.CLIMB ? joined(k) : k);
        // a climb: only its own share of the leg
        double n = Math.floorMod(k.leg(), (long) SLOTS), all = Math.max(1, p.climbs());
        for (int i = 0; i < w.length; i++) {
            double u = i / (double) (w.length - 1);
            if (k.kind() == Kind.FLYWAY || u >= n / all && u <= (n + 1) / all) best = Math.min(best, Math.hypot(w[i][0] - x, w[i][2] - z));
        }
        return best;
    }

    // ---- the clock ----

    /** A route line, without the leg: what a school keeps to for its whole journey. */
    public static Key line(Key k) {
        return k.kind().closed() ? k : new Key(k.kind(), k.axis(), k.line(), 0);
    }

    /**
     * Where the {@code n}th school of a line is: legs gone since the line's start (the whole part is the leg, the rest how
     * far along it). {@code perLeg} schools share a leg, each taking {@code ticks} over one: a function of the clock alone, so
     * they migrate on while nobody is there to see them.
     */
    public double at(Key k, long n, int perLeg, double ticks, long clock) {
        Key l = line(k);
        return n / (double) perLeg + clock / Math.max(1, ticks) + unit(l.line() * 2L + l.axis(), l.leg(), ROUND + 9 + l.kind().ordinal());
    }

    /** The first of the {@code perLeg} schools on leg {@code k} now (they follow in order). On a loop, always 0. */
    public long firstOn(Key k, int perLeg, double ticks, long clock) {
        return k.kind().closed() ? 0 : (long) Math.ceil((k.leg() - at(k, 0, perLeg, ticks, clock)) * perLeg - 1e-9);
    }
}
