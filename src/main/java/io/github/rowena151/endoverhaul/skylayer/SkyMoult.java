package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Moult (docs/22): where the sky's dragons come to rub off their old skins. A stand of tall leaning needles, dark
 * grooves worn round them, with sloughed skins slung from one to the next: every needle wears a collar of skin at its own
 * height, and the swags between the collars can be walked. Broken needles end in a flat top the dragons sit on. Round the
 * tallest winds the Great Skin, one dragon's whole hide, hollow: in at the tail, up inside it, out between its jaws.
 *
 * <p>Pure maths like the rest of the sky: a stand is worked out once as a small volume and cached, and each chunk writes its share.
 */
public final class SkyMoult {
    private SkyMoult() {}

    /** What the layout is told of Moults (config {@code skyLayer.moult}). */
    public record Params(int cell, double chance, int radius, int needlesMin, int needlesMax, int stumps, int deckMin, int deckMax, double swags, double flags,
            double tatters, double holes, double turns, int urns, int scales) {
        public static final Params DEFAULT = new Params(1152, 0.5, 92, 9, 13, 3, 352, 368, 0.4, 0.75, 0.1, 0.2, 3.0, 2, 4);
    }

    /**
     * A needle: its axis at height {@code collar}, its foot and tip, its widest radius, how it leans (blocks sideways for each one up)
     * and bows, and whether it is the great one or a broken stump (whose tip is flat and is its collar).
     */
    public record Needle(int x, int z, int lo, int hi, double radius, double leanX, double leanZ, double bow, int collar, boolean great, boolean stump, long seed) {
        /** How thick it is at height {@code y}; 0 past its ends. */
        double thick(double y) {
            if (y < lo || y > hi) return 0;
            // a stump is the lower part of a needle that was taller
            double t = (y - lo) / (stump ? (hi - lo) * 1.75 : hi - lo);
            return radius * (t < 0.42 ? Math.pow(t / 0.42, 0.62) : Math.pow((1 - t) / 0.58, 0.8));
        }

        double axisX(double y) {
            return x + leanX * (y - collar) + bow * bend(y);
        }

        double axisZ(double y) {
            return z + leanZ * (y - collar) - bow * bend(y);
        }

        private double bend(double y) {
            return Math.sin(Math.PI * (y - collar) / 90.0) * 2;
        }
    }

    /** A skin slung from the collar of needle {@code a} to that of needle {@code b}. */
    public record Swag(int a, int b, long seed) {}

    /** A Moult: its middle, its needles (the great one first), the skins between them, the wind its rags stream on. */
    public record Moult(int x, int z, List<Needle> needles, List<Swag> swags, double wind, long seed, Params p) {
        /** The broken needles' tops, {x, y, z, radius} each: where a dragon sits. */
        public List<int[]> seats() {
            List<int[]> out = new ArrayList<>();
            for (Needle n : needles) if (n.stump()) out.add(new int[] {n.x(), n.hi(), n.z(), (int) Math.floor(n.thick(n.hi()))});
            return out;
        }

        /** Where the Great Skin is entered, {x, y, z}: the skin underfoot at its tail. */
        public int[] tail() {
            return built(this).tail;
        }

        /** The floor in the Great Skin's jaws, {x, y, z}. */
        public int[] jaws() {
            return built(this).jaws;
        }

        /** The urns in its throat, {x, y, z} each. */
        public List<int[]> urns() {
            return built(this).urns;
        }

        /** Every skin block of the stand in the chunk at block (x0, z0), {x, y, z} each: what a dragon's visit grows back. */
        public List<int[]> skins(int x0, int z0) {
            List<int[]> out = new ArrayList<>();
            new MoultShape(this).fill(x0, z0, (bx, by, bz, m) -> {
                if (m == Mat.SLOUGH) out.add(new int[] {bx, by, bz});
            });
            return out;
        }
    }

    // ---- where they stand ----

    private static final long SALT = 0x30_17_5E1FL;
    private static final Moult NONE = new Moult(0, 0, List.of(), List.of(), 0, 0, Params.DEFAULT);
    private static final ConcurrentHashMap<Long, Moult> MOULTS = new ConcurrentHashMap<>();
    /** Open sky kept round a Moult's biome: nothing else of the sky's stands nearer. */
    static final int CLEAR = 24;

    /** The Moult of cell (i, j) of the {@code cell} grid, or null. */
    public static Moult moult(ClusterLattice lattice, SkyLayout.Params sky, int i, int j) {
        long key = SkyLayout.hash(lattice.seed(), i, j, SALT ^ sky.hashCode());
        Moult m = MOULTS.get(key);
        if (m == null) {
            if (MOULTS.size() > 16384) MOULTS.clear();
            m = site(lattice, sky, i, j);
            MOULTS.putIfAbsent(key, m == null ? NONE : m);
            return m;
        }
        return m == NONE ? null : m;
    }

    private static Moult site(ClusterLattice lattice, SkyLayout.Params sky, int i, int j) {
        Params p = sky.moult();
        long h = SkyLayout.hash(lattice.seed(), i, j, SALT);
        if (SkyLayout.unit(h) >= p.chance()) return null;
        int cell = p.cell(), margin = p.radius() + CLEAR;
        if (cell <= 2 * margin) return null;
        // a few tries: a Roost or a Halo may lie on the first spot
        for (int k = 0; k < 4; k++) {
            int x = i * cell + margin + (int) (SkyLayout.unit(SkyLayout.mix(h + 1 + 10 * k)) * (cell - 2 * margin));
            int z = j * cell + margin + (int) (SkyLayout.unit(SkyLayout.mix(h + 2 + 10 * k)) * (cell - 2 * margin));
            if (SkyLayout.nearRoost(lattice, sky, x, z, margin) || haloNear(lattice, sky, x, z, margin + sky.haloRadius())) continue;
            return stand(p, x, z, SkyLayout.mix(h + 5));
        }
        return null;
    }

    private static boolean haloNear(ClusterLattice lattice, SkyLayout.Params sky, int x, int z, int r) {
        int c = sky.haloCell();
        for (int a = Math.floorDiv(x - r, c); a <= Math.floorDiv(x + r, c); a++)
            for (int b = Math.floorDiv(z - r, c); b <= Math.floorDiv(z + r, c); b++) {
                SkyLayout.Halo o = SkyLayout.halo(lattice, sky, a, b);
                if (o != null && Math.hypot(o.x() - x, o.z() - z) < r) return true;
            }
        return false;
    }

    /** The Moult whose biome (within its radius and {@code margin}, {@link #CLEAR} at most) holds End (x, z), or null. */
    public static Moult at(ClusterLattice lattice, SkyLayout.Params sky, double x, double z, int margin) {
        int cell = sky.moult().cell();
        Moult m = moult(lattice, sky, Math.floorDiv((int) Math.floor(x), cell), Math.floorDiv((int) Math.floor(z), cell));
        if (m == null) return null;
        double r = sky.moult().radius() + Math.min(CLEAR, margin), dx = x - m.x(), dz = z - m.z();
        return dx * dx + dz * dz <= r * r ? m : null;
    }

    /** Every Moult in the cells up to {@code cells} away from End (x, z), nearest first. */
    public static List<Moult> around(ClusterLattice lattice, SkyLayout.Params sky, double x, double z, int cells) {
        int cell = sky.moult().cell(), ci = Math.floorDiv((int) Math.floor(x), cell), cj = Math.floorDiv((int) Math.floor(z), cell);
        List<Moult> out = new ArrayList<>();
        for (int i = ci - cells; i <= ci + cells; i++)
            for (int j = cj - cells; j <= cj + cells; j++) {
                Moult m = moult(lattice, sky, i, j);
                if (m != null) out.add(m);
            }
        out.sort(java.util.Comparator.comparingDouble(m -> Math.hypot(m.x() - x, m.z() - z)));
        return out;
    }

    private static double u(long s, int k) {
        return SkyLayout.unit(SkyLayout.mix(s + 1000 + k * 7L));
    }

    /** How far a needle's middle may lie from the stand's: its rags still stream inside the biome. */
    private static double span(Params p) {
        return p.radius() - 26;
    }

    /** Plans a stand round (x, z): the great needle in its middle, each other one a skin's length off one already there. Public for tests. */
    public static Moult stand(Params p, int x, int z, long s) {
        int n = p.needlesMin() + (int) (u(s, 1) * (p.needlesMax() - p.needlesMin() + 1));
        int deck = p.deckMin() + (int) (u(s, 2) * (p.deckMax() - p.deckMin() + 1));
        double wind = u(s, 3) * Math.PI * 2;
        List<Needle> all = new ArrayList<>();
        List<Swag> swags = new ArrayList<>();
        all.add(new Needle(x, z, deck - 40, Math.min(432, deck + 58), 7.4, 0, 0, 0, deck, true, false, SkyLayout.mix(s + 9)));
        int fromGreat = 0;
        for (int t = 0; all.size() < n && t < n * 60; t++) {
            long h = SkyLayout.mix(s + 5000 + t);
            boolean stump = all.size() <= p.stumps();
            int from = all.size() < 4 ? 0 : (int) (u(h, 0) * all.size());
            if (from == 0 && fromGreat >= 4) continue;
            Needle by = all.get(from);
            double r = stump ? 8.4 + u(h, 1) * 1.4 : 3.6 + u(h, 1) * 2.8, a = u(h, 2) * Math.PI * 2;
            double d = by.radius() + r + 9 + u(h, 3) * 11 + (from == 0 ? 5 : 0); // the Great Skin winds round the great one
            int nx = by.x() + (int) Math.round(Math.cos(a) * d), nz = by.z() + (int) Math.round(Math.sin(a) * d);
            if (Math.hypot(nx - x, nz - z) > span(p)) continue;
            // the skin between them must climb no steeper than a step a block, sag and all
            int collar = by.collar() + (int) Math.round((u(h, 4) * 2 - 1) * d * 0.22);
            collar = Math.max(deck - 14, Math.min(deck + 14, collar));
            int lo = Math.max(314, collar - (stump ? 30 : 28) - (int) (u(h, 5) * 14)), hi = stump ? collar : Math.min(428, collar + 20 + (int) (u(h, 6) * 26));
            double lean = stump ? 0.03 : 0.05 + 0.13 * u(h, 7), la = wind + (u(h, 8) - 0.5) * 1.4; // bent over by the same wind
            Needle made = new Needle(nx, nz, lo, hi, r, Math.cos(la) * lean, Math.sin(la) * lean, stump ? 0 : u(h, 9) - 0.5, collar, false, stump, SkyLayout.mix(h + 77));
            if (!fits(all, swags, by, made)) continue;
            swags.add(new Swag(from, all.size(), SkyLayout.mix(h + 78)));
            all.add(made);
            if (from == 0) fromGreat++;
        }
        // a few more skins, closing the net into loops
        for (int a = 0; a < all.size(); a++)
            for (int b = a + 1; b < all.size(); b++) {
                Needle na = all.get(a), nb = all.get(b);
                double d = Math.hypot(na.x() - nb.x(), na.z() - nb.z()), gap = d - na.radius() - nb.radius();
                long h = SkyLayout.hash(s, a, b, 0x5A6);
                if (gap < 6 || gap > 26 || Math.abs(na.collar() - nb.collar()) > d * 0.22 || SkyLayout.unit(h) >= p.swags() || joined(swags, a, b)) continue;
                if (a == 0 && fromGreat >= 4 || !free(all, swags, na, nb)) continue;
                swags.add(new Swag(a, b, SkyLayout.mix(h + 1)));
                if (a == 0) fromGreat++;
            }
        return new Moult(x, z, List.copyOf(all), List.copyOf(swags), wind, s, p);
    }

    private static boolean joined(List<Swag> swags, int a, int b) {
        for (Swag w : swags) if (w.a() == a && w.b() == b || w.a() == b && w.b() == a) return true;
        return false;
    }

    /** Whether a new needle {@code made} stands clear of the others and their skins, and a skin from {@code by} to it does too. */
    private static boolean fits(List<Needle> all, List<Swag> swags, Needle by, Needle made) {
        for (Needle o : all) if (Math.hypot(o.x() - made.x(), o.z() - made.z()) < o.radius() + made.radius() + (o.great() ? 14 : 8)) return false;
        for (Swag w : swags) if (off(all.get(w.a()), all.get(w.b()), made.x(), made.z()) < made.radius() + 6) return false;
        return free(all, swags, by, made);
    }

    /** Whether a skin from {@code a} to {@code b} passes every other needle and crosses no other skin. */
    private static boolean free(List<Needle> all, List<Swag> swags, Needle a, Needle b) {
        for (Needle o : all) if (o != a && o != b && off(a, b, o.x(), o.z()) < o.radius() + (o.great() ? 12 : 6)) return false;
        for (Swag w : swags) {
            Needle c = all.get(w.a()), d = all.get(w.b());
            if (c == a || c == b || d == a || d == b) {
                // from the same needle: well apart, so neither lies on the other
                Needle m = c == a || d == a ? a : b, p = m == a ? b : a, q = c == m ? d : c;
                double x1 = p.x() - m.x(), z1 = p.z() - m.z(), x2 = q.x() - m.x(), z2 = q.z() - m.z();
                if (Math.abs(Math.atan2(x1 * z2 - z1 * x2, x1 * x2 + z1 * z2)) < 0.75) return false;
            } else if (side(a, b, c) * side(a, b, d) < 0 && side(c, d, a) * side(c, d, b) < 0) return false;
        }
        return true;
    }

    private static double side(Needle a, Needle b, Needle c) {
        return Math.signum((double) (b.x() - a.x()) * (c.z() - a.z()) - (double) (b.z() - a.z()) * (c.x() - a.x()));
    }

    private static double off(Needle a, Needle b, double x, double z) {
        double dx = b.x() - a.x(), dz = b.z() - a.z();
        double t = Math.max(0, Math.min(1, ((x - a.x()) * dx + (z - a.z()) * dz) / Math.max(1, dx * dx + dz * dz)));
        return Math.hypot(x - a.x() - dx * t, z - a.z() - dz * t);
    }

    // ---- the volume ----

    /** A Moult as the feature draws it, a chunk at a time. */
    public record MoultShape(Moult m) implements SkyShapes.Shape {
        @Override
        public void fill(int x0, int z0, SkyShapes.Sink sink) {
            int[] blocks = built(m).chunks.get(key(x0 >> 4, z0 >> 4));
            if (blocks == null) return;
            for (int v : blocks) sink.set(x0 + (v & 15), LOW + (v >> 8 & 255), z0 + (v >> 4 & 15), MATS[v >> 16]);
        }
    }

    private static final Mat[] MATS = Mat.values();
    /** The volume's lowest and highest block. */
    private static final int LOW = 306, HIGH = 440, TALL = HIGH - LOW + 1;

    private static long key(int cx, int cz) {
        return (long) cx << 32 ^ cz & 0xFFFFFFFFL;
    }

    /** A finished Moult: per chunk, its blocks packed as x, z (4 bits each), y over {@link #LOW} (8) and material. */
    private record Built(Map<Long, int[]> chunks, int[] tail, int[] jaws, List<int[]> urns) {}

    private static final ConcurrentHashMap<Moult, Built> BUILT = new ConcurrentHashMap<>();

    private static Built built(Moult m) {
        Built b = BUILT.get(m);
        if (b != null) return b;
        if (BUILT.size() > 12) BUILT.clear();
        // the chunks of one stand are often made at once: one thread works it out, the others wait for it
        return BUILT.computeIfAbsent(m, k -> new Work(k).build());
    }

    /** One Moult under construction. */
    private static final class Work {
        private final Moult m;
        private final Params p;
        private final int r, w;
        /** Material ordinal + 1 of every block, 0 for air. */
        private final byte[] vol;
        private final double wx, wz;
        /** The way through the Great Skin: nothing is laid in it. */
        private final BitSet inside = new BitSet();
        private int[] tail, jaws;
        private final List<int[]> urns = new ArrayList<>();

        Work(Moult m) {
            this.m = m;
            p = m.p();
            r = p.radius();
            w = 2 * r + 1;
            vol = new byte[w * w * TALL];
            wx = Math.cos(m.wind());
            wz = Math.sin(m.wind());
        }

        Built build() {
            for (Needle n : m.needles()) needle(n);
            for (Needle n : m.needles()) collar(n);
            for (Swag s : m.swags()) swag(s);
            for (Needle n : m.needles()) if (!n.stump()) flags(n);
            greatSkin(m.needles().get(0));
            for (Needle n : m.needles()) if (n.stump()) seat(n);
            tatters();
            return pack();
        }

        private Built pack() {
            Map<Long, int[]> out = new HashMap<>();
            Map<Long, Integer> sizes = new HashMap<>();
            for (int x = -r; x <= r; x++)
                for (int z = -r; z <= r; z++) {
                    int at = ((x + r) * w + z + r) * TALL, bx = m.x() + x, bz = m.z() + z;
                    for (int h = 0; h < TALL; h++) {
                        int v = vol[at + h];
                        if (v == 0) continue;
                        long k = key(bx >> 4, bz >> 4);
                        int c = sizes.merge(k, 1, Integer::sum);
                        int[] list = out.computeIfAbsent(k, q -> new int[1024]);
                        if (c > list.length) out.put(k, list = Arrays.copyOf(list, list.length * 2));
                        list[c - 1] = bx & 15 | (bz & 15) << 4 | h << 8 | (v - 1) << 16;
                    }
                }
            out.replaceAll((k, list) -> Arrays.copyOf(list, sizes.get(k)));
            return new Built(Map.copyOf(out), tail, jaws, List.copyOf(urns));
        }

        // ---- laying blocks (world coordinates) ----

        private int at(int x, int y, int z) {
            int dx = x - m.x() + r, dz = z - m.z() + r;
            return dx < 0 || dx >= w || dz < 0 || dz >= w || y < LOW || y > HIGH ? -1 : (dx * w + dz) * TALL + y - LOW;
        }

        private Mat get(int x, int y, int z) {
            int i = at(x, y, z);
            return i < 0 || vol[i] == 0 ? null : MATS[vol[i] - 1];
        }

        private void set(int x, int y, int z, Mat mat) {
            int i = at(x, y, z);
            if (i >= 0) vol[i] = (byte) (mat == null ? 0 : mat.ordinal() + 1);
        }

        /** Lays skin at (x, y, z) unless something stands there. */
        private void skin(int x, int y, int z) {
            int i = at(x, y, z);
            if (i >= 0 && vol[i] == 0 && !inside.get(i)) vol[i] = (byte) (Mat.SLOUGH.ordinal() + 1);
        }

        private static int i(double v) {
            return (int) Math.round(v);
        }

        // ---- the rock ----

        /** A needle: End Stone over a Void Slate heart, a groove wound round it by dragons' flanks that lays the slate bare. */
        private void needle(Needle n) {
            long s = n.seed();
            double pitch = 11 + u(s, 1) * 5, turn = u(s, 2) < 0.5 ? 1 : -1, first = u(s, 3) * Math.PI * 2;
            int reach = (int) Math.ceil(n.radius()) + 2;
            for (int y = n.lo(); y <= n.hi(); y++) {
                double th = n.thick(y), ax = n.axisX(y), az = n.axisZ(y);
                if (th < 0.35 && y > n.hi() - 3) continue;
                for (int x = i(ax) - reach; x <= i(ax) + reach; x++)
                    for (int z = i(az) - reach; z <= i(az) + reach; z++) {
                        double dx = x - ax, dz = z - az, d = Math.hypot(dx, dz), a = Math.atan2(dz, dx);
                        // two flutes and a grain along it, so no needle is a turned post
                        double rim = th * (1 + 0.1 * Math.sin(2 * a + first + y * 0.05) + 0.16 * (SkyShapes.noise(s + 4, a * 2.5 + 20, y / 9.0) - 0.5));
                        boolean middle = d < 0.75;
                        double round = (y + turn * a / (Math.PI * 2) * pitch) / pitch, band = round - Math.floor(round);
                        boolean groove = band < 0.24 && th > 2.2 && !(n.stump() && y > n.hi() - 3);
                        if (groove) rim -= Math.min(1.3, th * 0.24);
                        if (d > rim && !middle) continue;
                        Mat mat = groove && d > rim - 1.6 ? Mat.VOID_SLATE : d < rim - 1.8 ? Mat.VOID_SLATE : Mat.END_STONE;
                        // its foot is ragged dark rock
                        if (y < n.lo() + 5 + 6 * SkyShapes.noise(s + 5, x / 2.0, z / 2.0)) mat = Mat.VOID_SLATE;
                        set(x, y, z, mat);
                    }
            }
        }

        /** What a dragon leaves where it sits: crumpled skin along the rim and a scale or two, the middle kept clear. */
        private void seat(Needle n) {
            double th = n.thick(n.hi());
            int laid = 0;
            for (int x = i(n.x() - th - 1); x <= n.x() + th + 1; x++)
                for (int z = i(n.z() - th - 1); z <= n.z() + th + 1; z++) {
                    if (get(x, n.hi(), z) != Mat.END_STONE && get(x, n.hi(), z) != Mat.VOID_SLATE || get(x, n.hi() + 1, z) != null) continue;
                    double d = Math.hypot(x - n.x(), z - n.z()) / th;
                    double heap = SkyShapes.noise(n.seed() + 8, x / 2.6, z / 2.6);
                    if (d > 0.62 && heap > 0.66) {
                        skin(x, n.hi() + 1, z);
                        if (heap > 0.86) skin(x, n.hi() + 2, z);
                    } else if (d > 0.3 && laid < p.scales() / 2 && SkyLayout.unit(SkyLayout.hash(n.seed(), x, z, 0x5CA1E)) < 0.05) {
                        set(x, n.hi() + 1, z, Mat.SCALE_PILE);
                        laid++;
                    }
                }
        }

        // ---- the skins ----

        /** How far a needle's collar stands out from its rock. */
        private static double ledge(Needle n) {
            return n.great() ? 3.2 : n.stump() ? 1.6 : 2.6;
        }

        /** The skin round a needle at its collar: a ledge to walk round it on. */
        private void collar(Needle n) {
            double th = n.thick(n.collar()), ax = n.axisX(n.collar()), az = n.axisZ(n.collar());
            double wide = ledge(n);
            for (int x = i(ax - th - 5); x <= ax + th + 5; x++)
                for (int z = i(az - th - 5); z <= az + th + 5; z++) {
                    double d = Math.hypot(x - ax, z - az), a = Math.atan2(z - az, x - ax);
                    double edge = th + wide + 0.9 * SkyShapes.wobble(n.seed() + 6, a);
                    if (d <= edge) skin(x, n.collar(), z);
                    // it hangs over its own edge here and there
                    if (d <= edge + 0.2 && d > edge - 1 && SkyShapes.noise(n.seed() + 7, a * 3 + 30, 0.5) > 0.5) skin(x, n.collar() - 1, z);
                }
        }

        /** A skin slung between two collars: gathered at its ends, broad and sagging in the middle, its edges curling up. */
        private void swag(Swag s) {
            Needle a = m.needles().get(s.a()), b = m.needles().get(s.b());
            double ax = a.axisX(a.collar()), az = a.axisZ(a.collar()), bx = b.axisX(b.collar()), bz = b.axisZ(b.collar());
            double len = Math.hypot(bx - ax, bz - az), ux = (bx - ax) / len, uz = (bz - az) / len;
            double s0 = a.thick(a.collar()) + ledge(a) - 0.6, s1 = len - b.thick(b.collar()) - ledge(b) + 0.6, run = s1 - s0;
            // a skin that also climbs sags less, or its upper end would be too steep to walk
            double sag = Math.min(run * (0.09 + 0.07 * u(s.seed(), 1)), Math.max(0, 0.8 * run - Math.abs(b.collar() - a.collar())) / 4), broad = 1.8 + 1.5 * u(s.seed(), 2);
            int reach = (int) Math.ceil(broad + 3);
            for (int x = i(Math.min(ax, bx)) - reach; x <= Math.max(ax, bx) + reach; x++)
                for (int z = i(Math.min(az, bz)) - reach; z <= Math.max(az, bz) + reach; z++) {
                    double along = (x - ax) * ux + (z - az) * uz, off = -(x - ax) * uz + (z - az) * ux;
                    if (along < s0 || along > s1) continue;
                    double t = (along - s0) / run, half = 1.35 + broad * Math.sin(Math.PI * t) + 0.8 * (SkyShapes.noise(s.seed() + 3, along / 2.4, off > 0 ? 0.5 : 9.5) - 0.5);
                    double q = Math.abs(off) / half;
                    if (q > 1) continue;
                    // worn through in places, never along the middle
                    if (Math.abs(off) > 1.5 && SkyShapes.noise(s.seed() + 4, x / 2.2, z / 2.2) > 1 - p.holes()) continue;
                    double y = a.collar() + (b.collar() - a.collar()) * t - sag * 4 * t * (1 - t) + (Math.abs(off) > 1.5 ? 1.2 * q * q : 0);
                    skin(x, i(y), z);
                }
        }

        /** Torn sheets caught on a needle's upper half, streaming down the wind. */
        private void flags(Needle n) {
            int most = n.great() ? 3 : 2;
            for (int k = 0; k < most; k++) {
                long s = SkyLayout.mix(n.seed() + 40 + k);
                if (SkyLayout.unit(s) >= p.flags()) continue;
                double from = n.collar() + (n.great() ? 36 : 8), room = n.hi() - 2 - from;
                if (room < 4) continue;
                double top = from + room * (k + 0.35 + 0.6 * u(s, 1)) / most, drop = 4 + u(s, 2) * 5, len = 7 + u(s, 3) * 9;
                double ax = n.axisX(top), az = n.axisZ(top), th = n.thick(top), ph = u(s, 4) * 6.28;
                for (double g = th * 0.6; g < th + len; g += 0.45) {
                    double t = Math.max(0, (g - th) / len), wave = t * 2.2 * Math.sin(g * 0.42 + ph);
                    double fall = 3.5 * t * t, deep = drop * (1 - 0.65 * t) * (0.72 + 0.56 * SkyShapes.noise(s + 5, g / 1.7, 0.5));
                    int x = i(ax + wx * g - wz * wave), z = i(az + wz * g + wx * wave);
                    for (int y = i(top - fall); y > top - fall - deep; y--)
                        if (t < 0.25 || SkyShapes.noise(s + 6, g / 2.0, y / 2.0) < 1 - p.holes()) skin(x, y, z);
                }
            }
        }

        /**
         * The Great Skin: a dragon's whole hide wound up the great needle, hollow. It starts in the widest gap between the
         * swags, climbs quickly clear of the collar, then winds on up; its wings lie spread like awnings; at the end the
         * empty head leans out from the rock, its jaws open.
         */
        private void greatSkin(Needle n) {
            long s = SkyLayout.mix(n.seed() + 90);
            List<Double> in = new ArrayList<>();
            for (Swag w : m.swags())
                if (w.a() == 0 || w.b() == 0) {
                    Needle o = m.needles().get(w.a() == 0 ? w.b() : w.a());
                    in.add(Math.atan2(o.z() - n.z(), o.x() - n.x()));
                }
            in.sort(null);
            double start = 0, widest = -1;
            for (int k = 0; k < in.size(); k++) {
                double next = k + 1 < in.size() ? in.get(k + 1) : in.get(0) + Math.PI * 2;
                if (next - in.get(k) > widest) {
                    widest = next - in.get(k);
                    start = in.get(k);
                }
            }
            double a0 = start + 0.55, end = p.turns() * Math.PI * 2;
            int floor0 = n.collar();
            // the middle line, a step at a time: {x, floor y, z, radius}
            List<double[]> line = new ArrayList<>();
            double a = 0, rise = 0;
            while (a <= end) {
                double t = a / end, rad = bulk(t), fy = floor0 + rise;
                double out = n.thick(fy + rad) + rad + 0.6;
                line.add(new double[] {n.x() + Math.cos(a0 + a) * out, fy, n.z() + Math.sin(a0 + a) * out, rad});
                double step = 0.4 / out;
                a += step;
                // up off the collar first, then a winding a skin's height apart
                rise += rise < 6 ? 0.4 * 0.3 : step / (Math.PI * 2) * 10.6;
            }
            double[] last = line.get(line.size() - 1);
            double dirX = -Math.sin(a0 + a), dirZ = Math.cos(a0 + a);
            // it leaves the rock: the neck runs straight out, a little up
            double ox = Math.cos(a0 + a), oz = Math.sin(a0 + a);
            double hx = dirX * 0.85 + ox * 0.5, hz = dirZ * 0.85 + oz * 0.5, hl = Math.hypot(hx, hz);
            hx /= hl;
            hz /= hl;
            for (double g = 0.4; g <= 7; g += 0.4) line.add(new double[] {last[0] + hx * g, last[1] + g * 0.12, last[2] + hz * g, last[3]});
            tube(line, s);
            crest(n, line);
            wings(n, line, s);
            double[] neck = line.get(line.size() - 1);
            head(neck, hx, hz);
            tail = new int[] {i(line.get(2)[0]), i(line.get(2)[1]), i(line.get(2)[2])};
            // what was laid in its throat, against the walls: the way between stays open
            for (int k = line.size() - 4, sd = 1; k > line.size() / 2 && urns.size() < p.urns(); k -= 10, sd = -sd) {
                double[] c = line.get(k);
                stow(i(c[0] - hz * 1.45 * sd), i(c[1]), i(c[2] + hx * 1.45 * sd), Mat.MOULT_URN);
            }
            for (int k = 0; k < (p.scales() + 1) / 2; k++) {
                double[] c = line.get((int) (line.size() * (0.35 + 0.18 * k + 0.1 * u(s, 60 + k))) % line.size());
                stow(i(c[0]), i(c[1]), i(c[2]), k == 0 ? Mat.SCALE_HEAP : Mat.SCALE_PILE);
            }
        }

        /** Sets {@code mat} on the Great Skin's floor at (x, ~y, z), if there is one. */
        private void stow(int x, int y, int z, Mat mat) {
            for (int h = y + 2; h >= y - 1; h--) {
                if (get(x, h, z) != Mat.SLOUGH || !inside.get(Math.max(0, at(x, h + 1, z)))) continue;
                set(x, h + 1, z, mat);
                if (mat == Mat.MOULT_URN) urns.add(new int[] {x, h + 1, z});
                return;
            }
        }

        /** The hide's radius {@code t} of the way from tail to neck: a man's height at the tail, full at the belly, slim at the neck. */
        private static double bulk(double t) {
            return t < 0.55 ? 2.5 + 1.1 * Math.sin(Math.PI * 0.5 * t / 0.55) : 3.6 - 0.9 * Math.pow((t - 0.55) / 0.45, 1.5);
        }

        /** The hollow hide along {@code line}: a shell one block thick with a level floor, ridged, worn through here and there. */
        private void tube(List<double[]> line, long s) {
            // hollow it first, all along, so no turn of it leaves a wall across the way
            for (double[] c : line) {
                int q = (int) Math.ceil(c[3]) + 1, floor = i(c[1]);
                double cy = c[1] + c[3] - 0.6;
                for (int x = i(c[0]) - q; x <= i(c[0]) + q; x++)
                    for (int z = i(c[2]) - q; z <= i(c[2]) + q; z++)
                        for (int y = floor + 1; y <= cy + q; y++) {
                            double dx = x - c[0], dz = z - c[2], dy = y - cy;
                            if (dx * dx + dz * dz + dy * dy <= (c[3] - 0.75) * (c[3] - 0.75) && at(x, y, z) >= 0) inside.set(at(x, y, z));
                        }
            }
            for (int k = 0; k < line.size(); k++) {
                double[] c = line.get(k);
                int q = (int) Math.ceil(c[3]) + 2, floor = i(c[1]);
                double cy = c[1] + c[3] - 0.6;
                // the folds of its throat and belly stand out every few blocks
                double full = c[3] + (k / 10 % 2 == 0 ? 0.35 : 0);
                boolean mouth = k < 5; // the tail is torn off: its end stands open
                for (int x = i(c[0]) - q; x <= i(c[0]) + q; x++)
                    for (int z = i(c[2]) - q; z <= i(c[2]) + q; z++)
                        for (int y = floor; y <= cy + q; y++) {
                            int at = at(x, y, z);
                            if (at < 0 || inside.get(at) || vol[at] != 0) continue;
                            double dx = x - c[0], dz = z - c[2], dy = Math.max(y, floor + 1) - cy, d = Math.sqrt(dx * dx + dz * dz + dy * dy);
                            if (d > full || mouth && y > floor) continue;
                            if (y > floor + 1 && SkyShapes.noise(s + 11, (x + z) / 2.7, (y + x * 0.5) / 2.3) > 1 - p.holes() * 0.8) continue;
                            vol[at] = (byte) (Mat.SLOUGH.ordinal() + 1);
                        }
            }
            // where a hollow ran into rock, the rock goes; the floor under it stays
            for (int at = inside.nextSetBit(0); at >= 0; at = inside.nextSetBit(at + 1)) vol[at] = 0;
            for (double[] c : line) {
                int x = i(c[0]), z = i(c[2]), y = i(c[1]);
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (get(x + dx, y + 1, z + dz) == null) skin(x + dx, y, z + dz);
            }
        }

        /** A row of fins along its spine, tallest over the shoulders. */
        private void crest(Needle n, List<double[]> line) {
            for (int k = 14; k < line.size() - 12; k += 7) {
                double[] c = line.get(k);
                double ox = c[0] - n.x(), oz = c[2] - n.z(), o = Math.hypot(ox, oz), t = k / (double) line.size();
                int x = i(c[0] + ox / o * c[3] * 0.35), z = i(c[2] + oz / o * c[3] * 0.35), y = i(c[1] + c[3] * 2 - 1.6);
                while (get(x, y, z) == Mat.SLOUGH) y++;
                int tall = 1 + (int) Math.round(1.6 * Math.sin(Math.PI * t));
                for (int h = 0; h < tall; h++) if (get(x, y - 1 + h, z) == Mat.SLOUGH) skin(x, y + h, z);
            }
        }

        /** Its wings, spread from either flank like awnings: five fingers fanned out and drooping, the sheet cut back between them. */
        private void wings(Needle n, List<double[]> line, long s) {
            double[] fingers = {-1.25, -0.62, -0.08, 0.5, 1.12}, reach = {15, 21, 24, 20, 14};
            for (int side = 0; side < 2; side++) {
                double[] c = line.get(Math.min(line.size() - 1, (int) (line.size() * (0.5 + 0.17 * side))));
                double ca = Math.atan2(c[2] - n.z(), c[0] - n.x()), big = 0.85 + 0.2 * u(s, 20 + side), y0 = c[1] + c[3] * 1.4;
                for (double a = fingers[0]; a <= fingers[4] + 1e-6; a += 0.02) {
                    int f = 0;
                    while (f < 3 && a > fingers[f + 1]) f++;
                    double v = Math.min(1, (a - fingers[f]) / (fingers[f + 1] - fingers[f])), bow = Math.sin(Math.PI * v);
                    double len = big * (reach[f] + (reach[f + 1] - reach[f]) * v) * (1 - 0.38 * Math.sqrt(bow));
                    for (double g = 1; g <= len; g += 0.5) {
                        double t = g / (24 * big), y = y0 + 5.5 * Math.sin(Math.PI * 0.62 * t) - 8 * t * t * t - 1.1 * bow * Math.min(1, t * 2);
                        int x = i(c[0] + Math.cos(ca + a) * g), z = i(c[2] + Math.sin(ca + a) * g);
                        boolean finger = v < 0.02 / 0.6 || v > 1 - 0.02 / 0.6;
                        // worn through between the fingers
                        if (!finger && t > 0.35 && SkyShapes.noise(s + 21 + side, x / 2.3, z / 2.3) > 1 - p.holes()) continue;
                        skin(x, i(y), z);
                        if (finger) skin(x, i(y) + 1, z);
                    }
                }
            }
        }

        /** The empty head: a domed skull with wide eye holes under a heavy brow, a long muzzle over a dropped jaw, four fangs, the horns swept back. */
        private void head(double[] c, double hx, double hz) {
            double fy = c[1];
            for (double g = 0; g <= 16; g += 0.5)
                for (double k = -6; k <= 6; k += 0.5) {
                    double ak = Math.abs(k), t = Math.max(0, (g - 7) / 9); // t: along the muzzle
                    double wide = g < 7 ? 3.2 + 1.3 * Math.sin(Math.PI * Math.min(1, (g + 1.5) / 8.5)) : 3.3 - 0.9 * t + (g > 13.5 ? 0.5 : 0);
                    if (ak > wide) continue;
                    int x = i(c[0] + hx * g - hz * k), z = i(c[2] + hz * g + hx * k);
                    boolean wall = ak > wide - 0.9;
                    // the jaw: the floor, falling away toward its tip, a low lip along its sides
                    int low = i(fy - 0.36 * Math.max(0, g - 6));
                    if (g < 15 && ak < wide - (g > 7 ? 0.4 : 0)) skin(x, low, z);
                    if (g > 7 && g < 15 && wall) skin(x, low + 1, z);
                    // the skull, domed across, dropping to the muzzle; that lifts a little and ends in a nose
                    double top = g < 7 ? fy + 7.6 - 0.09 * (g - 2.5) * (g - 2.5) - 0.09 * k * k : fy + 5.2 + 0.7 * t - 0.12 * k * k + (g > 14 ? 0.8 : 0);
                    skin(x, i(top), z);
                    if (g < 7 && wall || g >= 6.5 && g <= 7.5)
                        for (int y = low + 1; y < top; y++) {
                            boolean way = g >= 6.5 && (!wall && y < fy + 5); // out over the tongue
                            if (!way) skin(x, y, z);
                        }
                    else if (g > 7.5 && wall) skin(x, i(top) - 1, z);
                }
            for (int side = -1; side <= 1; side += 2) {
                // the eye holes, right through the hide, and a brow over each
                for (double g = 3; g <= 5.6; g += 0.4)
                    for (double k = 3; k <= 5; k += 0.4)
                        for (int y = i(fy + 3.4); y <= i(fy + 4.9); y++) {
                            int x = i(c[0] + hx * g - hz * side * k), z = i(c[2] + hz * g + hx * side * k);
                            if (get(x, y, z) == Mat.SLOUGH) set(x, y, z, null);
                        }
                for (double g = 2.5; g <= 7; g += 0.5) skin(i(c[0] + hx * g - hz * side * 4.6), i(fy + 6.1), i(c[2] + hz * g + hx * side * 4.6));
                // two fangs above on either side, the long one in front
                for (int f = 0; f < 2; f++) {
                    double g = f == 0 ? 14.5 : 10.5, k = side * (f == 0 ? 2.3 : 2.6);
                    int x = i(c[0] + hx * g - hz * k), z = i(c[2] + hz * g + hx * k), y = i(fy + 5.2 + 0.7 * (g - 7) / 9 - 0.12 * k * k);
                    while (get(x, y, z) == Mat.SLOUGH) y--;
                    for (int d = 0; d < 2 - f; d++) if (get(x, y - d, z) == null) set(x, y - d, z, Mat.BONE);
                    if (get(x, y - 2 + f, z) == null) set(x, y - 2 + f, z, Mat.BRICK_POST);
                }
                // the horns, thick where they leave the skull
                for (double t = 0; t <= 1; t += 0.03) {
                    double g = 1.5 - 11 * t, k = side * (2.8 + 3.4 * Math.sin(Math.PI * 0.6 * t)), y = fy + 6.8 + 1.5 * t + 4 * t * t;
                    Mat m = t > 0.8 ? Mat.BONE : Math.abs(hx) > Math.abs(hz) ? Mat.BONE_X : Mat.BONE_Z;
                    for (int w = 0; w < (t < 0.4 ? 2 : 1); w++) set(i(c[0] + hx * g - hz * (k - side * w)), i(y), i(c[2] + hz * g + hx * (k - side * w)), m);
                }
            }
            jaws = new int[] {i(c[0] + hx * 9), i(fy - 0.36 * 3), i(c[2] + hz * 9)};
        }

        /** Rags hanging from the skins' undersides, longest at the edges. */
        private void tatters() {
            long s = SkyLayout.mix(m.seed() + 70);
            for (int x = m.x() - r + 1; x < m.x() + r; x++)
                for (int z = m.z() - r + 1; z < m.z() + r; z++)
                    for (int y = LOW + 8; y <= HIGH; y++) {
                        if (get(x, y, z) != Mat.SLOUGH || get(x, y - 1, z) != null) continue;
                        long h = SkyLayout.hash(s, x * 31L + y, z, 0x7A77);
                        if (SkyLayout.unit(h) >= p.tatters()) continue;
                        int open = 0;
                        while (open < 9 && get(x, y - 1 - open, z) == null && y - 1 - open > LOW) open++;
                        // never down to a floor someone walks on
                        int rag = Math.min(1 + (int) (4.5 * SkyLayout.unit(SkyLayout.mix(h)) * SkyLayout.unit(SkyLayout.mix(h + 1)) + 0.6), open - 4);
                        for (int k = 1; k <= rag; k++) set(x, y - k, z, k == rag ? Mat.TATTERS_TIP : Mat.TATTERS);
                    }
        }
    }
}
