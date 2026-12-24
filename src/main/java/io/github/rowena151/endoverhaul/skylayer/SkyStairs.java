package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Sink;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The way up into the Wyrm Cradle on foot (docs/22): what crumbled off a brood rock hangs in the air under it as it broke
 * away, a long coil of stones that climbs from an islet of the Shoals round and round to the nest's rim, a step and a hop
 * at a time. Pure maths like the rest of the sky, and immutable once worked out.
 */
public final class SkyStairs {
    private SkyStairs() {}

    /** What the layout is told of them (config {@code skyLayer}): the chance a nest has one, and every how many stones a wide one lies to rest on. */
    public record Params(double chance, int rest) {
        public static final Params DEFAULT = new Params(0.7, 11);
    }

    /** One stone: its middle, the block that is stood on, its half-width. */
    public record Stone(double x, int y, double z, double half, boolean rest) {}

    /** The coil from islet {@code foot} to brood rock {@code nest}, lowest stone first. */
    public record Stair(SkyLayout.Rock nest, SkyLayout.Rock foot, List<Stone> stones, long seed) {}

    private static final long SALT = 0x57A1_25L;
    private static final Stair NONE = new Stair(null, null, List.of(), 0);
    private static final ConcurrentHashMap<Long, Stair> STAIRS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, Boolean> STANDS = new ConcurrentHashMap<>();
    /** Nearest and farthest an islet may lie from the nest's middle, and how far under it, to be its foot. */
    private static final int NEAR = 18, FAR = 72, UNDER = 14;
    /** Farthest a stone lies from its nest's middle: a nest keeps 12 blocks inside its cell. */
    private static final int REACH = FAR + 8;
    /** From stone to stone, middle to middle, and the most a stone rises over the last. */
    /** The longest hop from one stone's middle column to the next's. */
    private static final double HOP = 3.7, WIDE = 3.2; // past WIDE the stone landed on is a broad one
    private static final double STRIDE = 3, RISE = 0.85;
    private static final double[] LEAVES = {0, 0.4, -0.4, 0.8, -0.8, 1.2, -1.2, 1.6, -1.6, 2, -2, 2.4, -2.4, 2.8, -2.8};

    /** The stair of the brood rock of Wyrm Cradle cell (i, j), or null if it has none. Where two would meet, only the one with the lower seed is there. */
    public static Stair stair(ClusterLattice lattice, SkyLayout.Params p, int i, int j) {
        Stair s = alone(lattice, p, i, j);
        if (s == null) return null;
        long key = SkyLayout.hash(lattice.seed(), i, j, SALT ^ p.hashCode());
        Boolean stands = STANDS.get(key);
        if (stands == null) {
            stands = true;
            int n = (2 * REACH + p.cradleCell()) / p.cradleCell();
            for (int a = i - n; a <= i + n && stands; a++)
                for (int b = j - n; b <= j + n && stands; b++) {
                    SkyLayout.Rock other = a == i && b == j ? null : SkyLayout.cradleRock(lattice, p, a, b);
                    if (other == null || off(other, s.nest()) > 2 * REACH || SkyLayout.hash(lattice.seed(), a, b, SALT) >= s.seed()) continue;
                    Stair o = alone(lattice, p, a, b);
                    stands = o == null || !meet(s, o);
                }
            if (STANDS.size() > 16384) STANDS.clear();
            STANDS.putIfAbsent(key, stands);
        }
        return stands ? s : null;
    }

    /** Whether a stone of one lies over, under or beside a stone of the other. */
    private static boolean meet(Stair a, Stair b) {
        for (Stone s : a.stones())
            for (Stone t : b.stones()) {
                double dx = s.x() - t.x(), dz = s.z() - t.z(), far = (s.half() + t.half()) * 1.2 + 1;
                if (dx * dx + dz * dz < far * far && Math.abs(s.y() - t.y()) < 10) return true;
            }
        return false;
    }

    /** The stair cell (i, j) would have if no other stood near. */
    private static Stair alone(ClusterLattice lattice, SkyLayout.Params p, int i, int j) {
        long key = SkyLayout.hash(lattice.seed(), i, j, SALT ^ p.hashCode());
        Stair s = STAIRS.get(key);
        if (s == null) {
            if (STAIRS.size() > 16384) STAIRS.clear();
            s = find(lattice, p, i, j);
            STAIRS.putIfAbsent(key, s == null ? NONE : s);
            return s;
        }
        return s == NONE ? null : s;
    }

    private static Stair find(ClusterLattice lattice, SkyLayout.Params p, int i, int j) {
        SkyLayout.Rock nest = SkyLayout.cradleRock(lattice, p, i, j);
        long seed = SkyLayout.hash(lattice.seed(), i, j, SALT);
        if (nest == null || SkyLayout.unit(seed) >= p.stairs().chance()) return null;
        List<SkyLayout.Rock> islets = islets(lattice, p, nest.x(), nest.z(), FAR + 30), feet = new ArrayList<>(islets);
        feet.removeIf(r -> r.radius() > 7 || r.top() + UNDER > nest.top() || off(nest, r) < NEAR + r.radius() || off(nest, r) > FAR);
        feet.sort(Comparator.comparingDouble(r -> off(nest, r)));
        if (feet.isEmpty()) return null;
        Around around = new Around(lattice, p, nest, islets, i, j);
        for (SkyLayout.Rock foot : feet.subList(0, Math.min(6, feet.size())))
            for (double leave : LEAVES)
                for (int way = -1; way <= 1; way += 2) {
                    List<Stone> stones = coil(p, nest, foot, leave, SkyLayout.unit(SkyLayout.mix(seed + 1)) < 0.5 ? way : -way, seed, around);
                    if (stones != null) return new Stair(nest, foot, List.copyOf(stones), seed);
                }
        return null;
    }

    private static double off(SkyLayout.Rock a, SkyLayout.Rock b) {
        return Math.hypot(a.x() - b.x(), a.z() - b.z());
    }

    /** The islets of the Shoals whose middles lie within {@code far} of End (x, z). */
    private static List<SkyLayout.Rock> islets(ClusterLattice lattice, SkyLayout.Params p, int x, int z, int far) {
        List<SkyLayout.Rock> out = new ArrayList<>();
        int c = p.shoalCell(), reach = far + SkyLayout.CHAIN_REACH;
        for (int i = Math.floorDiv(x - reach, c); i <= Math.floorDiv(x + reach, c); i++)
            for (int j = Math.floorDiv(z - reach, c); j <= Math.floorDiv(z + reach, c); j++)
                for (SkyLayout.Rock r : SkyLayout.shoals(lattice, p, i, j)) if (Math.hypot(r.x() - x, r.z() - z) <= far) out.add(r);
        return out;
    }

    /**
     * The coil that leaves the foot's rim turned by {@code leave} from the straight way and goes round the nest by {@code way} (1 or
     * -1) as far as its climb needs; null if it cannot be laid clear of all that is {@code around}.
     */
    private static List<Stone> coil(SkyLayout.Params p, SkyLayout.Rock nest, SkyLayout.Rock foot, double leave, int way, long seed, Around around) {
        double in = Math.atan2(nest.z() - foot.z(), nest.x() - foot.x()) + leave, reach = SkyShapes.reach(foot, in);
        double x0 = foot.x() + Math.cos(in) * (reach + 2), z0 = foot.z() + Math.sin(in) * (reach + 2);
        int low = SkyShapes.isletTop(foot, (int) Math.round(x0 - Math.cos(in) * 2.6), (int) Math.round(z0 - Math.sin(in) * 2.6)), climb = nest.top() + 2 - low; // level with the lip woven round it
        double from = Math.atan2(z0 - nest.z(), x0 - nest.x()), far = Math.hypot(x0 - nest.x(), z0 - nest.z()), near = nest.radius() * 1.1 + 1.5;
        if (climb < UNDER || far < near + 6) return null;
        // turn by turn until the road is long enough for its climb
        double turn = 0.4, most = Math.PI * 5, need = climb / RISE * STRIDE;
        double[] pieces = road(far, near);
        if (length(pieces, most) < need) return null;
        if (length(pieces, turn) < need) {
            double less = turn;
            turn = most;
            for (int k = 0; k < 12; k++) {
                double half = (less + turn) / 2;
                if (length(pieces, half) < need) less = half;
                else turn = half;
            }
        }
        double road = length(pieces, turn);
        int n = (int) Math.round(road / STRIDE);
        List<Stone> out = new ArrayList<>(n + 1);
        double gone = 0, step = 0, px = x0, pz = z0, bx = x0, bz = z0;
        int lastX = Integer.MIN_VALUE, lastZ = 0;
        for (int k = 0, fine = 0; k <= n; k++) {
            double mark = k * road / n;
            while (fine < FINE && gone < mark) {
                fine++;
                bx = px;
                bz = pz;
                double s = fine / (double) FINE, r = out(far, near, s), a = from + way * turn * s;
                px = nest.x() + Math.cos(a) * r;
                pz = nest.z() + Math.sin(a) * r;
                gone += step = Math.hypot(px - bx, pz - bz);
            }
            // just where the mark lies between the last two fine steps, so every hop is as long as the next
            double back = step > 0 ? Math.max(0, Math.min(1, (gone - mark) / step)) : 0, x = px + (bx - px) * back, z = pz + (bz - pz) * back;
            // a stone that would come to lie a block too far on is drawn in toward the last
            for (int q = 0; q < 9 && k > 0 && Math.hypot(Math.round(x) - lastX, Math.round(z) - lastZ) > HOP; q++) {
                x += (lastX - x) * 0.1;
                z += (lastZ - z) * 0.1;
            }
            boolean broad = k > 0 && Math.hypot(Math.round(x) - lastX, Math.round(z) - lastZ) > WIDE;
            lastX = (int) Math.round(x);
            lastZ = (int) Math.round(z);
            boolean rest = p.stairs().rest() > 0 && k > 3 && k < n - 3 && k % p.stairs().rest() == 0;
            Stone stone = new Stone(x, low + (int) Math.round(climb * (k / (double) n)), z, rest ? 2.7 : k > n - 6 || broad ? 1.7 : 0.75 + 1.25 * SkyLayout.unit(SkyLayout.mix(seed + 40 + k)), rest);
            if (!around.clear(stone, foot)) return null;
            out.add(stone);
        }
        return out;
    }

    private static final int FINE = 1024;

    /** How far from the nest's middle the coil lies, {@code s} of the way up: it closes in early and slips under the rim last. */
    private static double out(double far, double near, double s) {
        double hold = near + 12; // clear of the nest's own rock and most of its cots till the last quarter
        return s < 0.75 ? hold + (far - hold) * Math.pow(1 - s / 0.75, 1.4) : near + (hold - near) * Math.sin((1 - s) / 0.25 * Math.PI / 2);
    }

    /** The coil in 64 pieces: how far each closes in, then how far each goes round for one radian of the whole turn. */
    private static double[] road(double far, double near) {
        double[] road = new double[128];
        for (int k = 0; k < 64; k++) {
            double a = out(far, near, k / 64.0), b = out(far, near, (k + 1) / 64.0);
            road[k] = a - b;
            road[64 + k] = (a + b) / 128;
        }
        return road;
    }

    private static double length(double[] road, double turn) {
        double sum = 0;
        for (int k = 0; k < 64; k++) sum += Math.sqrt(road[k] * road[k] + road[64 + k] * road[64 + k] * turn * turn);
        return sum;
    }

    /** All that stands near a nest, for a coil to keep clear of. */
    private record Around(ClusterLattice lattice, SkyLayout.Params p, SkyLayout.Rock nest, List<SkyLayout.Rock> islets, List<SkyWays.Spot> ways, List<int[]> cots, List<SkyLayout.Rock> nests, List<SkyRuins.Ruin> ruins, List<int[]> pebbles,
                          java.util.Map<Long, Boolean> open, double[] wide) {
        Around(ClusterLattice lattice, SkyLayout.Params p, SkyLayout.Rock nest, List<SkyLayout.Rock> islets, int i, int j) {
            this(lattice, p, nest, islets, new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new java.util.HashMap<>(), islets.stream().mapToDouble(SkyShapes::farthest).toArray());
            int cells = Math.max(2, (int) Math.ceil((FAR + 30.0) / p.cradleCell()));
            for (int a = i - cells; a <= i + cells; a++)
                for (int b = j - cells; b <= j + cells; b++) {
                    for (SkyWays.Way y : SkyWays.from(lattice, p, a, b)) // only what a coil can reach
                        for (SkyWays.Spot t : y.path()) if (Math.hypot(t.x() - nest.x(), t.z() - nest.z()) < FAR + 16) ways.add(t);
                    SkyLayout.Rock r = SkyLayout.cradleRock(lattice, p, a, b);
                    if (r == null) continue;
                    cots.addAll(SkyDressing.cots(p.dressing(), r));
                    if (!r.equals(nest)) nests.add(r);
                    for (int k = 0; k < SkyShapes.PEBBLES; k++) pebbles.add(SkyShapes.pebble(r, k));
                }
            int c = p.shoalCell(), reach = FAR + SkyRuins.R + SkyLayout.CHAIN_REACH;
            for (int a = Math.floorDiv(nest.x() - reach, c); a <= Math.floorDiv(nest.x() + reach, c); a++)
                for (int b = Math.floorDiv(nest.z() - reach, c); b <= Math.floorDiv(nest.z() + reach, c); b++) {
                    SkyRuins.Ruin r = SkyRuins.ruin(lattice, p, a, b);
                    if (r != null) ruins.add(r);
                }
        }

        /** Whether the sky's great shapes and the domain's edge keep off the 4 x 4 blocks round (x, z): many coils cross the same air, so it is asked once. */
        private boolean open(int x, int z) {
            return SkyLayout.inDomain(lattice, x, z) && !SkyLayout.nearRoost(lattice, p, x, z, 15) && SkyMoult.at(lattice, p, x, z, 15) == null && SkyLayout.haloAt(lattice, p, x, z, 15) == null
                    && SkyGreat.at(lattice, p, x, z, 9) == null;
        }

        boolean clear(Stone s, SkyLayout.Rock foot) {
            int x = (int) Math.round(s.x()), z = (int) Math.round(s.z());
            double w = s.half();
            for (int[] c : cots) if (Math.hypot(c[0] - s.x(), c[2] - s.z()) < 4 + w && Math.abs(c[1] - s.y()) < 9) return false;
            for (SkyLayout.Rock r : nests) if (Math.hypot(r.x() - s.x(), r.z() - s.z()) < r.radius() * 1.2 + 4 + w && s.y() > r.top() - r.depth() - 8) return false;
            for (int[] q : pebbles) if (Math.hypot(q[0] - s.x(), q[2] - s.z()) < q[3] * 1.4 + 1 + w * 1.2 && q[1] >= s.y() - 1 && q[1] - q[3] < s.y() + 4) return false; // one below is only passed over
            for (int k = 0; k < islets.size(); k++) {
                SkyLayout.Rock r = islets.get(k);
                double d = Math.hypot(r.x() - s.x(), r.z() - s.z()), far = wide[k];
                if (r.equals(foot)) {
                    // over its own foot it may come round again, with headroom
                    if (d < far + w && SkyShapes.isletSpread(r, s.x() - r.x(), s.z() - r.z()) <= 1.05 && s.y() < r.top() + 12) return false;
                } else if (d < far + (r.radius() >= 6 ? 12 : 3) + w && s.y() > r.top() - r.depth() - 10 && s.y() < r.top() + 16) return false;
            }
            for (SkyWays.Spot t : ways) {
                double dx = t.x() - s.x(), dz = t.z() - s.z(), far = t.half() * 1.2 + 2 + w;
                if (dx * dx + dz * dz < far * far && Math.abs(t.y() - s.y()) < 9) return false;
            }
            for (SkyRuins.Ruin r : ruins) if (Math.hypot(r.x() - s.x(), r.z() - s.z()) < SkyRuins.R + 2 + w) return false;
            // under the nest's own rock only by its rim, at the very end
            if (Math.hypot(nest.x() - s.x(), nest.z() - s.z()) < nest.radius() * 1.1 + 1 + w && s.y() < nest.top() - 2) return false;
            return open.computeIfAbsent(SkyLayout.hash(0, x >> 2, z >> 2, 0), k -> open((x >> 2 << 2) + 2, (z >> 2 << 2) + 2));
        }
    }

    /** Adds every stair with a stone in the chunk at block (x0, z0). */
    static void addNear(List<SkyShapes.Shape> out, ClusterLattice lattice, SkyLayout.Params p, int x0, int z0) {
        int cell = p.cradleCell(), reach = REACH;
        for (int i = Math.floorDiv(x0 - reach, cell); i <= Math.floorDiv(x0 + 15 + reach, cell); i++)
            for (int j = Math.floorDiv(z0 - reach, cell); j <= Math.floorDiv(z0 + 15 + reach, cell); j++) {
                Stair s = stair(lattice, p, i, j);
                if (s != null && s.stones().stream().anyMatch(t -> t.x() > x0 - 5 && t.x() < x0 + 20 && t.z() > z0 - 5 && t.z() < z0 + 20)) out.add(new StairShape(s, p.dressing()));
            }
    }

    /** A stair as the feature draws it. */
    public record StairShape(Stair s, SkyDressing.Params dress) implements SkyShapes.Shape {
        /** Whether stone {@code k} may reach the column (x, z). */
        private boolean meets(int k, int x, int z) {
            if (k < 0 || k >= s.stones().size()) return false;
            Stone t = s.stones().get(k);
            return Math.hypot(x - t.x(), z - t.z()) < t.half() * 1.2 + 1;
        }

        @Override
        public void fill(int x0, int z0, Sink sink) {
            for (int k = 0; k < s.stones().size(); k++) {
                Stone t = s.stones().get(k);
                int cx = (int) Math.round(t.x()), cz = (int) Math.round(t.z());
                if (cx < x0 - 4 || cx > x0 + 19 || cz < z0 - 4 || cz > z0 + 19) continue;
                long q = SkyLayout.mix(s.seed() + 300 + k);
                for (int x = Math.max(x0, cx - 4); x <= Math.min(x0 + 15, cx + 4); x++)
                    for (int z = Math.max(z0, cz - 4); z <= Math.min(z0 + 15, cz + 4); z++) {
                        double d = Math.hypot(x - t.x(), z - t.z()) / (t.half() * (0.9 + 0.3 * SkyShapes.noise(q, x / 2.0, z / 2.0)));
                        if (d > 1 && (x != cx || z != cz)) continue;
                        boolean own = t.rest() && !(meets(k - 1, x, z) || meets(k + 1, x, z)); // what grows keeps off where the next stone lies
                        boolean moss = own && SkyLayout.unit(SkyLayout.hash(q, x, z, 1)) < 0.4;
                        sink.set(x, t.y(), z, moss ? Mat.BREATH_MOSS : Mat.END_STONE);
                        // the broken underside, a point where it tore off
                        int under = (int) Math.round((1 - Math.min(1, d)) * (t.rest() ? 4.5 : 2.6) + 0.8 * SkyLayout.unit(SkyLayout.hash(q, x, z, 2)));
                        for (int y = 1; y <= under; y++) sink.set(x, t.y() - y, z, y == 1 && t.rest() ? Mat.END_STONE : Mat.VOID_SLATE);
                        if (moss && SkyLayout.unit(SkyLayout.hash(q, x, z, 3)) < 0.1) sink.set(x, t.y() + 1, z, Mat.BREATHBLOOM);
                        if (own) SkyDressing.vine(dress, s.seed(), x, z, t.y() - under, dress.vines() * 2, sink);
                    }
            }
        }
    }
}
