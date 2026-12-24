package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Sink;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Great Shoals (docs/22): now and then one islet of the Starward Shoals is the whole of what the others are splinters of,
 * a hundred blocks long, nosing toward the same star, with the small ones in its lee. It is hollow behind the nose: in at
 * the mouth, and an Upfall beam on the cave's floor carries whoever steps in it out at the vent on its back. Pure maths like
 * the rest of the sky, a column at a time, inside one chunk only.
 */
public final class SkyGreat {
    private SkyGreat() {}

    /** What the layout is told of them (config {@code skyLayer.greatShoals}). */
    public record Params(int cell, double chance, int lengthMin, int lengthMax, int widthMin, int widthMax, int stones, int chorus, double moss, double blooms, int hoard) {
        public static final Params DEFAULT = new Params(640, 0.6, 46, 60, 18, 23, 4, 8, 0.3, 0.06, 4);
    }

    /**
     * A Great Shoal: its middle, the height its flanks lie at, the bearing it noses along, half its length and width, how deep
     * its belly hangs, and whether Drift Crystals work there. Its islets: {@link #stones}.
     */
    public record Great(int x, int z, int base, double head, int length, int width, int depth, long seed, boolean crystals, Params p) {
        double along(double bx, double bz) {
            return (bx - x) * Math.cos(head) + (bz - z) * Math.sin(head);
        }

        double across(double bx, double bz) {
            return (bz - z) * Math.cos(head) - (bx - x) * Math.sin(head);
        }

        /** The column {@code u} along it and {@code v} across. */
        public int[] column(double u, double v) {
            return new int[] {x + (int) Math.round(u * Math.cos(head) - v * Math.sin(head)), z + (int) Math.round(u * Math.sin(head) + v * Math.cos(head))};
        }

        /** The ground at the vent's rim, the floor of the cave under it and the mouth's sill, {x, y, z} each, for whoever goes to look. */
        public int[] vent() {
            int[] c = column(length * VENT - SHAFT - 2, 0);
            return new int[] {c[0], top(this, c[0], c[1]), c[1]};
        }

        public int[] cave() {
            int[] c = column(length * VENT, 0);
            return new int[] {c[0], floor(), c[1]};
        }

        public int[] mouth() {
            int[] c = column(length * 0.8, 0);
            return new int[] {c[0], floor(), c[1]};
        }

        /** The open flat toward the tail, where a dragon may come down: {x, y, z}. */
        public int[] flat() {
            int[] c = column(length * FLAT, 0);
            return new int[] {c[0], top(this, c[0], c[1]), c[1]};
        }

        /** The cave's floor. */
        public int floor() {
            return base - 9;
        }
    }

    // ---- where ----

    private static final long SALT = 0x6EA7_5404L;
    private static final Great NONE = new Great(0, 0, 0, 0, 0, 0, 0, 0, false, Params.DEFAULT);
    private static final ConcurrentHashMap<Long, Great> SITES = new ConcurrentHashMap<>();
    private record Laid(Great great, int gap) {}

    private static final ConcurrentHashMap<Laid, List<SkyLayout.Rock>> STONES = new ConcurrentHashMap<>();
    /** How far off its middle its stones may reach, and the open sky kept between it and the sky's other places. */
    static final int REACH = 104, CLEAR = 12;
    /** The radius {@link SkyLayout#landmarks} gives its flat: room for a nest. */
    static final int FLAT_R = 9;

    /** The Great Shoal of cell (i, j) of the {@code cell} grid, or null. */
    public static Great great(ClusterLattice lattice, SkyLayout.Params sky, int i, int j) {
        long key = SkyLayout.hash(lattice.seed(), i, j, SALT ^ sky.hashCode());
        Great g = SITES.get(key);
        if (g == null) {
            if (SITES.size() > 16384) SITES.clear();
            g = site(lattice, sky, i, j);
            SITES.putIfAbsent(key, g == null ? NONE : g);
            return g;
        }
        return g == NONE ? null : g;
    }

    private static Great site(ClusterLattice lattice, SkyLayout.Params sky, int i, int j) {
        Params p = sky.great();
        long h = SkyLayout.hash(lattice.seed(), i, j, SALT);
        int cell = p.cell();
        if (SkyLayout.unit(h) >= p.chance() || cell <= 2 * REACH) return null;
        for (int k = 0; k < 4; k++) { // a few tries: another of the sky's places may lie on the first spot
            int x = i * cell + REACH + (int) (u(h, 1 + 10 * k) * (cell - 2 * REACH)), z = j * cell + REACH + (int) (u(h, 2 + 10 * k) * (cell - 2 * REACH));
            if (SkyLayout.nearRoost(lattice, sky, x, z, REACH + CLEAR) || SkyMoult.haloNear(lattice, sky, x, z, REACH + CLEAR + sky.haloRadius())
                    || SkyMoult.around(lattice, sky, x, z, 1).stream().anyMatch(m -> Math.hypot(m.x() - x, m.z() - z) < REACH + CLEAR + sky.moult().radius())) continue;
            int length = p.lengthMin() + (int) (u(h, 3) * (p.lengthMax() - p.lengthMin() + 1)), width = p.widthMin() + (int) (u(h, 4) * (p.widthMax() - p.widthMin() + 1));
            // under the Cradle's brood rocks and ways, whatever heights the config gives them
            int depth = 19 + (int) (u(h, 5) * 6), base = Math.min(sky.cradleBottom() - 39, sky.biomeBottom() + depth + 8 + (int) (u(h, 6) * 18));
            if (base - depth - 4 < sky.biomeBottom()) return null;
            return new Great(x, z, base, SkyLayout.starward(lattice, sky, x, z), length, width, depth, SkyLayout.mix(h + 7), !SkyLayout.inDomain(lattice, x, z), p);
        }
        return null;
    }

    /** The Great Shoal of the cell that holds End (x, z), if it or its stones reach within {@code margin} of there; else null. */
    public static Great at(ClusterLattice lattice, SkyLayout.Params sky, double x, double z, int margin) {
        int cell = sky.great().cell();
        for (int i = Math.floorDiv((int) Math.floor(x) - margin, cell); i <= Math.floorDiv((int) Math.floor(x) + margin, cell); i++)
            for (int j = Math.floorDiv((int) Math.floor(z) - margin, cell); j <= Math.floorDiv((int) Math.floor(z) + margin, cell); j++) {
                Great g = great(lattice, sky, i, j);
                if (g != null && near(sky, g, x, z, margin)) return g;
            }
        return null;
    }

    /** Whether (x, z) lies within {@code margin} of its rock or of one of its stones. */
    static boolean near(SkyLayout.Params sky, Great g, double x, double z, double margin) {
        if (Math.hypot(x - g.x(), z - g.z()) > REACH + margin) return false;
        double a = Math.max(0, Math.abs(g.along(x, z)) - g.length()), b = Math.max(0, Math.abs(g.across(x, z)) - g.width() * 1.15);
        if (Math.hypot(a, b) <= margin) return true;
        for (SkyLayout.Rock r : stones(sky, g)) if (Math.hypot(r.x() - x, r.z() - z) < SkyShapes.farthest(r) + margin) return true;
        return false;
    }

    /** Small islets off both its flanks and winding out behind, the ones a big shoal gathers: a way on to it for whoever comes hopping. */
    public static List<SkyLayout.Rock> stones(SkyLayout.Params sky, Great g) {
        Laid key = new Laid(g, sky.shoalGapMin());
        List<SkyLayout.Rock> s = STONES.get(key);
        if (s == null) {
            if (STONES.size() > 4096) STONES.clear();
            s = lay(sky, g);
            STONES.putIfAbsent(key, s);
        }
        return s;
    }

    private static List<SkyLayout.Rock> lay(SkyLayout.Params sky, Great g) {
        List<SkyLayout.Rock> out = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) {
            SkyLayout.Rock last = null;
            double x = 0, z = 0;
            for (int k = 0; k < g.p().stones(); k++) {
                long q = SkyLayout.mix(g.seed() + 700 + k * 2 + side);
                double a = g.head() + side * (Math.PI / 2 + 0.35 + 0.9 * SkyLayout.unit(q)), gap = sky.shoalGapMin() + 2 * u(q, 1);
                int r = 3 + (int) (u(q, 2) * 3), want = (int) Math.round((k == 0 ? g.base() - 2 : last.top()) + (u(q, 3) - 0.55) * 4);
                if (last == null) {
                    int[] rim = g.column(-g.length() * (0.15 + 0.2 * u(q, 4)), 0);
                    x = rim[0];
                    z = rim[1];
                } else {
                    x = last.x();
                    z = last.z();
                }
                SkyLayout.Rock next = null;
                double[] rim = null;
                for (int d = 0; d < 80 && next == null; d++) {
                    x += Math.cos(a);
                    z += Math.sin(a);
                    SkyLayout.Rock t = new SkyLayout.Rock((int) Math.round(x), (int) Math.round(z), want, r, r + 3, false, g.crystals() && k % 2 == 1 ? 1 : 0, g.head(), SkyLayout.mix(q + 9));
                    if (last != null && Math.hypot(t.x() - last.x(), t.z() - last.z()) < 0.8 * (last.radius() + r) + gap) continue; // plainly too near, and the hop is dear to work out
                    if (rim == null) rim = rim(t);
                    if (off(g, t.x(), t.z(), rim, gap) >= gap && (last == null || SkyShapes.hop(last, t)[0] >= gap)) next = t;
                }
                if (next == null || Math.hypot(next.x() - g.x(), next.z() - g.z()) + SkyShapes.farthest(next) > REACH) break;
                boolean clear = true;
                for (SkyLayout.Rock o : out) clear &= Math.hypot(o.x() - next.x(), o.z() - next.z()) > (o == last ? 0 : SkyShapes.farthest(o) + SkyShapes.farthest(next));
                if (!clear) break;
                out.add(next);
                last = next;
            }
        }
        return List.copyOf(out);
    }

    /** The open air between islet {@code r} and the great one's rim, blocks: right up to {@code most}, no more than "nearer" or "farther" past that. */
    static double off(Great g, SkyLayout.Rock r, double most) {
        return off(g, r.x(), r.z(), rim(r), most);
    }

    /** How far islet {@code r} reaches each of 24 ways; the same wherever it lies. */
    private static double[] rim(SkyLayout.Rock r) {
        double[] out = new double[24];
        for (int k = 0; k < 24; k++) out[k] = SkyShapes.reach(r, k * Math.PI / 12);
        return out;
    }

    private static double off(Great g, int x, int z, double[] rim, double most) {
        if (spread(g, x, z) <= 1) return 0;
        double best = most + 1;
        for (int k = 0; k < 24; k++) {
            double a = k * Math.PI / 12, reach = rim[k], c = Math.cos(a), s = Math.sin(a);
            for (double d = 0; d < best; d++) if (spread(g, x + c * (reach + d), z + s * (reach + d)) <= 1) {
                if (d < most - 1) return d;
                best = d;
            }
        }
        return best;
    }

    // ---- what ----

    /** Where the vent, the fin, the pool, the chorus and the flat lie along it, as shares of half its length from its middle. */
    public static final double VENT = 0.42, FIN = 0.08, POOL = -0.12, FLAT = -0.6;
    private static final double SHAFT = 3;
    /** The Upfall beam's length in steps of four: from the cave's floor to a little over the vent. */
    public static final int BEAM = 6;

    private static double u(long s, int k) {
        return SkyLayout.unit(SkyLayout.mix(s + 1000 + k * 7L));
    }

    /** How far out (x, z) lies: 0 its middle line, 1 the rim. Blunt ahead, drawn out and torn off behind. */
    static double spread(Great g, double x, double z) {
        double a = g.along(x, z), s = a / g.length();
        if (s >= 1 || s <= -1 - 0.1 * SkyShapes.noise(g.seed() + 1, g.across(x, z) / 2.5, 0.5)) return 9;
        double w = s > 0.25 ? Math.sqrt(1 - Math.pow((s - 0.25) / 0.75, 2)) : 1 - 0.76 * Math.pow((0.25 - s) / 1.25, 1.5);
        double b = g.across(x, z);
        w *= 0.8 + 0.4 * SkyShapes.noise(g.seed() + (b > 0 ? 2 : 3), a / 11, 0.5) + 0.12 * (SkyShapes.noise(g.seed() + 4, x / 2.5, z / 2.5) - 0.5);
        return Math.abs(b) / (g.width() * w);
    }

    /** Its ground at (x, z), whatever is cut into it: a hump over the cave, a long back, the tail let down. */
    static int top(Great g, int x, int z) {
        double s = g.along(x, z) / g.length(), t = Math.min(1, spread(g, x, z)), b = g.across(x, z);
        double hump = 11 * Math.exp(-Math.pow((s - 0.4) / 0.33, 2)) * (1 - 0.8 * t * t);
        // its weather side stands in ledges, its lee runs down smooth
        if (b * lee(g) < 0) {
            double step = hump / 3;
            hump = 3 * (Math.floor(step) + Math.min(1, Math.max(0, (step - Math.floor(step)) * 3 - 1)));
        }
        double flat = Math.max(0, 1 - Math.pow((s - FLAT) / 0.2, 2)); // no lumps where a dragon lies down
        double rough = 5 * (SkyShapes.noise(g.seed() + 10, x / 13.0, z / 13.0) - 0.5) + 1.6 * (SkyShapes.noise(g.seed() + 11, x / 4.0, z / 4.0) - 0.5);
        return g.base() + (int) Math.round(hump + rough * (1 - flat) - 5 * Math.pow(Math.max(0, -s - 0.55) / 0.45, 1.5) - 2.6 * Math.pow(t, 5));
    }

    /** Which side of it lies out of the wind: 1 or -1. */
    private static int lee(Great g) {
        return u(g.seed(), 20) < 0.5 ? 1 : -1;
    }

    private static int bottom(Great g, int x, int z, double t, int top) {
        double s = g.along(x, z) / g.length(), b = g.across(x, z);
        double deep = g.depth() * (0.3 + 0.7 * Math.exp(-Math.pow((s - 0.25) / 0.55, 2))) * Math.pow(1 - t * t, 0.6);
        // long furrows down its belly from the nose, cut by the wind it lies in
        if (s > -0.25 && Math.floorMod((int) Math.floor(b + 0.8 * SkyShapes.noise(g.seed() + 13, g.along(x, z) / 9, 0.5)), 5) == 0) deep -= 2.2;
        deep += 2.4 * (SkyShapes.noise(g.seed() + 14, x / 5.0, z / 5.0) - 0.5);
        return Math.min(top - 2, g.base() - Math.max(1, (int) Math.round(deep)));
    }

    /** Whether the cave behind its nose, the way in or the vent over it takes the block {@code a} along and {@code b} across, at height {@code y} under ground at {@code top}. */
    private static boolean hollow(Great g, double a, double b, int y, int top) {
        double vent = g.length() * VENT, d = Math.hypot(a - vent, b);
        int floor = g.floor();
        if (y > floor + 4 && d < SHAFT + 0.7 * (SkyShapes.noise(g.seed() + 26, a, b) - 0.5)) return true;
        if (y <= floor || y > top - 3) return false; // a roof everywhere but at the vent
        // the floor climbs to the walls in a step or two, all but the way in
        if (d > 5 && a < vent + 2 && y <= floor + (d > 6.5 ? 2 : 1) * SkyShapes.noise(g.seed() + 27, a / 3, b / 3) * 1.6) return false;
        double rough = 1.4 * (SkyShapes.noise(g.seed() + 15, (a + b) / 3, y / 3.0 + b / 4) - 0.5);
        if (d < 9 && Math.hypot(d / (8.5 + rough), (y - floor - 1) / (8.0 + rough)) < 1) return true;
        return a > vent && Math.hypot(b / (5.2 + rough), (y - floor - 1) / (6.2 + rough)) < 1;
    }

    /** Which of three slits in its flanks behind the cave (x, z) lies in; -1 for none. */
    private static int gill(Great g, double a) {
        for (int k = 0; k < 3; k++) if (Math.abs(a - g.length() * (0.16 - 0.1 * k)) < 1) return k;
        return -1;
    }

    /** The pool on its back: how far (x, z) lies out in it, 1 its bank. */
    private static double pool(Great g, int x, int z) {
        double a = g.along(x, z) - g.length() * POOL, b = g.across(x, z) - lee(g) * g.width() * 0.22, w = Math.atan2(b, a);
        return Math.hypot(a / 6.5, b / 5) / (1 + 0.2 * SkyShapes.wobble(g.seed() + 21, w));
    }

    private static int poolLevel(Great g) {
        int[] c = g.column(g.length() * POOL, lee(g) * g.width() * 0.22);
        int low = Integer.MAX_VALUE;
        for (int dx = -9; dx <= 9; dx++)
            for (int dz = -9; dz <= 9; dz++) {
                double t = pool(g, c[0] + dx, c[1] + dz);
                if (t > 1 && t < 1.35) low = Math.min(low, top(g, c[0] + dx, c[1] + dz));
            }
        return low;
    }

    /** The ground as it lies, the pool's bank and the vent taken in: where chorus and stones may stand. */
    private static int land(Great g, int x, int z, int level) {
        int top = top(g, x, z);
        return pool(g, x, z) < 1.35 ? Math.min(top, level + (pool(g, x, z) > 1.15 ? 1 : 0)) : top;
    }

    /** The chorus toward its tail, each stalk whole inside its chunk. */
    private static List<SkyDressing.Stalk> chorus(Great g) {
        List<SkyDressing.Stalk> out = new ArrayList<>();
        for (int k = 0; k < g.p().chorus() * 2 && out.size() < g.p().chorus(); k++) {
            int[] c = g.column(g.length() * (-0.28 - 0.17 * u(g.seed(), 30 + k)), g.width() * 1.1 * (u(g.seed(), 60 + k) - 0.5));
            SkyDressing.Stalk s = SkyDressing.sprout(out, c[0], c[1], g.seed() + 90 + k);
            if (s != null && spread(g, s.x(), s.z()) < 0.8 && pool(g, s.x(), s.z()) > 1.7) out.add(s);
        }
        return out;
    }

    /** A Great Shoal as the feature draws it. */
    public record GreatShape(Great g, SkyDressing.Params dress) implements SkyShapes.Shape {
        @Override
        public void fill(int x0, int z0, Sink sink) {
            int level = poolLevel(g), floor = g.floor();
            double wide = g.width() * 1.3;
            List<SkyDressing.Stalk> chorus = chorus(g);
            for (int x = x0; x < x0 + 16; x++)
                for (int z = z0; z < z0 + 16; z++) {
                    double a = g.along(x, z), b = g.across(x, z);
                    if (Math.abs(a) > g.length() * 1.1 || Math.abs(b) > wide) continue;
                    double t = spread(g, x, z);
                    if (t <= 1) column(x, z, a, b, t, level, floor, chorus, sink);
                }
            fin(level, x0, z0, sink);
            java.util.function.IntBinaryOperator land = (x, z) -> land(g, x, z, level);
            for (SkyDressing.Stalk s : chorus) SkyDressing.stalk(s, land, x0, z0, sink);
            int[] cave = g.cave(), nose = g.column(g.length() * 0.93, 0);
            if (in(cave[0], cave[2], x0, z0)) sink.set(cave[0], floor + 1, cave[2], Mat.UPFALL_BEAM);
            if (in(nose[0], nose[1], x0, z0)) sink.set(nose[0], top(g, nose[0], nose[1]) + 1, nose[1], Mat.END_ROD);
        }

        private void column(int x, int z, double a, double b, double t, int level, int floor, List<SkyDressing.Stalk> chorus, Sink sink) {
            int ground = top(g, x, z), top = land(g, x, z, level), bottom = bottom(g, x, z, t, ground), under = Integer.MIN_VALUE;
            double pool = pool(g, x, z);
            if (pool < 1.35) bottom = Math.min(bottom, level - 5);
            if (pool <= 1) top = level - 1 - (int) Math.round(2 * (1 - pool * pool));
            int slate = g.base() - 5 - (int) Math.round(g.depth() * 0.3 * SkyShapes.noise(g.seed() + 16, x / 6.0, z / 6.0) + 2 * SkyShapes.noise(g.seed() + 17, x / 2.0, z / 2.0));
            int gill = t < 1 && pool > 1.7 ? gill(g, a) : -1; // none in the pool's bank
            double in = g.width() * (t < 0.01 ? 1 : Math.abs(b) / t / g.width()) - Math.abs(b); // blocks in from the rim
            boolean moss = pool > 1.35 && t < 0.85 && b * lee(g) > -2 && a < g.length() * 0.3 && SkyShapes.noise(g.seed() + 18, x / 5.0, z / 5.0) > 1 - g.p().moss()
                    && chorus.stream().noneMatch(s -> s.x() == x && s.z() == z); // chorus roots in End Stone
            // the cave is End Stone all round, with moss under the light that falls in at the vent
            int[] cave = g.cave();
            double round = g.length() * VENT - 12, off = Math.hypot(x - cave[0], z - cave[2]);
            boolean den = off > 0.5 && off < 2.2 + 3 * SkyShapes.noise(g.seed() + 28, x / 2.5, z / 2.5) && bottom < floor;
            for (int y = bottom; y <= top; y++) {
                if (hollow(g, a, b, y, ground)) {
                    if (y == floor + 1 && y > bottom && den && Math.hypot(x - cave[0], z - cave[2]) > 1.5 && SkyLayout.unit(SkyLayout.hash(g.seed(), x, z, 0xB101)) < 0.12) sink.set(x, y, z, Mat.BREATHBLOOM);
                    continue;
                }
                if (gill >= 0 && in < 6 && y > g.base() - 9 - gill && y < Math.min(g.base(), top) - 2) {
                    if (in >= 5) sink.set(x, y, z, Mat.SHELF_CRYSTAL);
                    continue;
                }
                Mat m = y == top && moss || y == floor && den ? Mat.BREATH_MOSS : y < slate && !(y >= floor && a > round) ? Mat.VOID_SLATE : Mat.END_STONE;
                if (hoard(x, y, z, a, b, floor)) m = Mat.HOARD;
                if (under == Integer.MIN_VALUE) under = y;
                sink.set(x, y, z, m);
            }
            if (pool <= 1) for (int y = top + 1; y <= level; y++) sink.set(x, y, z, Mat.TEARS);
            else if (moss && !bladed(a, b) && !hollow(g, a, b, top, ground) && SkyLayout.unit(SkyLayout.hash(g.seed(), x, z, 0xB100)) < g.p().blooms()) sink.set(x, top + 1, z, Mat.BREATHBLOOM);
            if (t < 0.8 && under == bottom) SkyDressing.vine(dress, g.seed(), x, z, bottom, dress.vines() / 2, sink);
        }

        /** Hoard Crystal in the cave's walls, a few veins that show. */
        private boolean hoard(int x, int y, int z, double a, double b, int floor) {
            double vent = g.length() * VENT, d = Math.hypot(a - vent, b);
            if (y <= floor || y > floor + 7 || d < 6 || d > 11) return false;
            for (int k = 0; k < g.p().hoard(); k++) {
                double w = Math.PI / 2 + (k + 0.6 * u(g.seed(), 80 + k)) * Math.PI / Math.max(1, g.p().hoard()); // never over the way in
                double dx = a - vent - Math.cos(w) * 8.5, dy = y - floor - 2 - 3 * u(g.seed(), 85 + k), dz = b - Math.sin(w) * 8.5;
                if (dx * dx + dy * dy + dz * dz < 4.4 && SkyLayout.unit(SkyLayout.hash(g.seed() + y, x, z, 0x40A2)) < 0.65) return true;
            }
            return false;
        }

        /** The one tall thing on it: blades of rock behind the vent, bent over by the wind and broken off, seen from far away. */
        private void fin(int level, int x0, int z0, Sink sink) {
            double foot = g.length() * FIN, side = -lee(g) * g.width() * 0.2;
            int tall = 14 + (int) (u(g.seed(), 22) * 5);
            blade(foot, side, 8, tall, level, x0, z0, sink);
            blade(foot - 9, side - lee(g) * 3, 4.5, tall / 2, level, x0, z0, sink);
            blade(foot + 6, side - lee(g) * 4, 3.5, tall / 3, level, x0, z0, sink);
        }

        /** Whether a blade's foot may stand here: no bloom under one. */
        private boolean bladed(double a, double b) {
            return Math.abs(a - g.length() * FIN + 6) < 18 && b * lee(g) < 5 - g.width() * 0.2;
        }

        private void blade(double foot, double side, double wide, int tall, int level, int x0, int z0, Sink sink) {
            int[] c = g.column(foot, side);
            int stand = top(g, c[0], c[1]);
            for (int x = x0; x < x0 + 16; x++)
                for (int z = z0; z < z0 + 16; z++) {
                    double a = g.along(x, z) - foot, b = g.across(x, z) - side;
                    if (a < -wide - 9 || a > wide + 1 || Math.abs(b) > 4) continue;
                    double broken = tall * (0.72 + 0.28 * SkyShapes.noise(g.seed() + 24, a / 2.2, foot));
                    for (int h = Math.min(0, land(g, x, z, level) - stand); h <= broken; h++) {
                        double f = Math.max(0, h) / (double) tall, mid = -7 * f * f, len = wide * (1 - 0.72 * f) * (0.85 + 0.3 * SkyShapes.noise(g.seed() + 25, h / 2.5, foot)),
                                thick = 2.6 * (1 - 0.6 * f) + 1.2 * (SkyShapes.noise(g.seed() + 19, a / 4, h / 3.0) - 0.5);
                        if (Math.hypot((a - mid) / len, b / thick) <= 1) sink.set(x, stand + h, z, Mat.END_STONE);
                    }
                }
        }
    }

    private static boolean in(int x, int z, int x0, int z0) {
        return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16;
    }
}
