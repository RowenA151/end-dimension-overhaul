package io.github.rowena151.endoverhaul.terrain;

import java.util.SplittableRandom;

/**
 * The Hanging Waters (Rowen, 2026-12-22: "levitating water that sticks to the bottom of a lot of these islands and sometimes
 * expands out further ... sometimes lanes of water are connected to each other. And beneath that is the void") as pure shape
 * maths. Wide stretches of the deep layer carry a connected body of real water in mid air, with the bare void under it and in
 * its gaps; the rest of the deep has none.
 *
 * <ul>
 * <li><b>Lakes and lanes</b>: broad lakes joined by narrow lanes winding from shoal to shoal, flat on top, round below. The
 * surface drifts a few blocks up and down over a long way.</li>
 * <li><b>Two levels</b>: in some stretches that body sinks lower and a second net of rivers runs over it.</li>
 * <li><b>Falls</b>: thin columns of falling water from the upper rivers to the lower water, or from a lake into the void.</li>
 * <li><b>Reefs</b>: slate hung in the thick of a lake; now and then a broad one that carries a cairn of the First.</li>
 * <li><b>Reef heads</b>: rocks hung in the deep parts, with shelves standing out on every side one over another, like table coral; some
 * are a ring of rock wide enough to swim through.</li>
 * <li><b>Air bells</b>: hollow rocks hung in a lake, open below, their crowns out of the water. Air stands inside, so a swimmer
 * can come up into one, breathe and climb out on its ledge.</li>
 * </ul>
 *
 * <p>Nothing holds the water but the shape: {@link #held} is where it may stand, and {@code mixin/HeldWaterMixin} keeps it from
 * flowing out. Pure and thread safe: no Minecraft types, no level.
 */
public final class HangingWaters {
    /**
     * The waters' numbers (config section {@code deepLayer.hangingWaters}).
     *
     * @param share       share of the deep layer in reach of the waters (0: none)
     * @param scale       size of one stretch with them, blocks
     * @param level       the surface's middle height, y
     * @param levelSwing  how far the surface drifts up and down from it, blocks
     * @param lakeShare   how much of a stretch is lake (0: lanes only)
     * @param lakeScale   size of the lakes, blocks
     * @param lakeDepth   depth of a lake's middle, blocks
     * @param laneScale   how far apart the lanes run, blocks
     * @param laneWidth   half the width of a lane, blocks
     * @param laneDepth   depth of a lane's middle, blocks
     * @param upperShare  share of the deep layer where a second level may run over the first
     * @param upperRise   how high the upper level lies over {@code level}, blocks
     * @param lowerDrop   how far the main body sinks under it, blocks
     * @param upperWidth  half the width of an upper river, blocks
     * @param upperDepth  depth of an upper river's middle, blocks
     * @param fallCell    grid that may hold one fall per cell, blocks
     * @param upperFalls  chance a cell under an upper river holds one
     * @param voidFalls   chance a cell under a lake or lane holds one, into the void
     * @param reefs       how readily reefs form (0: none, 1: everywhere it is deep enough)
     * @param headCell    grid that may hold one reef head per cell, blocks
     * @param headChance  chance a cell with room for one holds it
     * @param headRadius  a reef head's middle radius, blocks
     * @param ringShare   share of the reef heads with room for it that are a ring
     * @param cairnCell   grid that may hold one cairn reef per cell, blocks
     * @param bellCell    grid that may hold one air bell per cell, blocks
     * @param bellChance  chance a cell with room for one holds it
     * @param bellRadius  an air bell's middle radius outside, blocks
     * @param bottomMin   lowest y the water reaches (the falls go on to the sea)
     * @param seaLevel    the tear sea's surface, y
     */
    public record Settings(boolean enabled, double share, double scale, int level, double levelSwing, double lakeShare, double lakeScale, double lakeDepth,
            double laneScale, double laneWidth, double laneDepth, double upperShare, double upperRise, double lowerDrop, double upperWidth, double upperDepth,
            int fallCell, double upperFalls, double voidFalls, double reefs, int headCell, double headChance,
            double headRadius, double ringShare, int cairnCell, int bellCell, double bellChance, double bellRadius, int bottomMin, int seaLevel) {
        public static final Settings DEFAULT = new Settings(true, 0.55, 420, -29, 4, 0.26, 125, 15, 140, 6, 7.5, 0.35, 8, 9, 11, 8, 26, 0.5, 0.12, 0.3, 34, 0.8, 5.5, 0.5, 160, 60, 0.8, 8, -52, -56);
    }

    /** What the waters read of the world: pure functions of the seed and position. */
    public interface Probe {
        /** Blocks from column (x, z) to the nearest thing the waters keep off (a spout, a Deep Breach, the Inverted Shelf); anything past {@link #CLEAR} counts as free. */
        double clear(int x, int z);

        /** Whether the deep layer has no rock in column (x, z). */
        boolean open(int x, int z);
    }

    /** From this far off, an obstacle no longer thins the water. */
    public static final double CLEAR = 16;
    /** No water stands at or over this y, whatever the config asks for. */
    public static final int TOP_MAX = -8;

    /** One block column: the main body and the upper level ({@code top} exclusive, {@code bottom} inclusive y; none where {@code depth} is 0), and a fall's span. */
    public static final class Column {
        public int top, bottom, upperTop, upperBottom, fallTop, fallBottom;
        /** Depth of the main body and of the upper level here, blocks (0: none). */
        public double depth, upperDepth;
        /** The cairn reef this column belongs to, or null. */
        public Cairn cairn;
        public double cairnD;
        /** The reef head this column may belong to, or null. */
        public Head head;
        /** The air bell this column belongs to, or null, and the column's distance from its middle, its wall's bumps evened out. */
        public Bell bell;
        public double bellD;
        /** The bell's air here: from {@code airBottom} up to, not at, {@code airTop} (none where they are equal). */
        public int airBottom, airTop;

        public void clear() {
            depth = upperDepth = 0;
            top = bottom = upperTop = upperBottom = fallTop = fallBottom = airBottom = airTop = 0;
            cairn = null;
            head = null;
            bell = null;
        }

        public boolean wet() {
            return depth > 0 || upperDepth > 0;
        }

        public boolean falls() {
            return fallTop > fallBottom;
        }

        /** Whether block y is the air inside a bell. */
        public boolean air(int y) {
            return y >= airBottom && y < airTop;
        }

        /** Whether block y lies in a standing body, reefs and all. */
        public boolean body(int y) {
            if (air(y)) return false;
            return depth > 0 && y >= bottom && y < top || upperDepth > 0 && y >= upperBottom && y < upperTop;
        }

        /** Whether water may stand or fall at block y. */
        public boolean held(int y) {
            return body(y) || y >= fallBottom && y < fallTop;
        }
    }

    /** A reef head: its middle, its lowest and topmost rock's y, its radius, the way it faces (radians), and whether it is a ring. */
    public record Head(int x, int z, int low, int high, double r, double turn, boolean ring, long seed) {}

    /** A cairn's reef: its middle and its floor block's y. */
    public record Cairn(int x, int z, int floor, long seed) {}

    /**
     * An air bell: its middle, its topmost rock's y, its rim's lowest y, the first y of the air in it, its radius outside, and the
     * way its door faces (radians).
     */
    public record Bell(int x, int z, int crown, int mouth, int air, double r, double door, long seed) {
        /** Radius of the rock at height y. */
        double outer(int y) {
            return y > crown || y < mouth ? 0 : dome((crown + 1.0 - y) / (crown + 1 - mouth)) * r;
        }

        /** Radius of the hollow at height y. */
        double inner(int y) {
            int top = crown - 2;
            return y > top || y < mouth ? 0 : dome((top + 1.0 - y) / (top + 1 - mouth)) * (r - BELL_WALL);
        }

        private static double dome(double t) {
            return Math.sqrt(1 - (1 - t) * (1 - t));
        }
    }

    /** An air bell's wall, how far its ledge reaches in, half its door's width (radians), and the most of it above and under the surface, blocks. */
    private static final double BELL_WALL = 2.1, BELL_LEDGE = 2, BELL_DOOR = 0.5;
    private static final int BELL_OVER = 3, BELL_UNDER = 9;

    /** The cairn reef's radius, blocks, and how far under the surface its floor lies. */
    public static final double CAIRN_R = 7.5;
    public static final int CAIRN_UNDER = 10;
    /** The least height of a reef head and of a ring, and the most a head's shelves reach past its radius, blocks. */
    private static final int HEAD_LEAST = 5, RING_LEAST = 8, HEAD_REACH = 2;
    private static final double MIN_DEPTH = 2, FALL_R = 1.6;

    private final long seed;
    private final Settings s;
    private final Probe probe;
    private final Simplex region, level, warp, lake, lane, upper, two, coast, wide, reef;
    private final double regionCut, lakeCut, twoCut;
    private final CellCache<Cairn> cairns = new CellCache<>(4096, this::makeCairn);
    private final CellCache<Head> heads = new CellCache<>(16384, this::makeHead);
    private final CellCache<Bell> bells = new CellCache<>(4096, this::makeBell);

    public HangingWaters(long seed, Settings s, Probe probe) {
        this.seed = seed;
        this.s = s;
        this.probe = probe;
        Simplex[] n = new Simplex[10];
        for (int i = 0; i < n.length; i++) n[i] = new Simplex(mix(seed ^ 0x4CF5AD432745937FL + i * 0x9E3779B97F4A7C15L));
        region = n[0];
        level = n[1];
        warp = n[2];
        lake = n[3];
        lane = n[4];
        upper = n[5];
        two = n[6];
        coast = n[7];
        wide = n[8];
        reef = n[9];
        double[] v = new double[4096];
        SplittableRandom r = new SplittableRandom(0x13579BDF2468ACE0L);
        for (int i = 0; i < v.length; i++) v[i] = coast.noise(r.nextDouble() * 4096 - 2048, r.nextDouble() * 4096 - 2048);
        java.util.Arrays.sort(v);
        regionCut = cut(v, s.share());
        lakeCut = cut(v, s.lakeShare());
        twoCut = cut(v, s.upperShare());
    }

    /** The noise value that {@code share} of the plane lies over. */
    private static double cut(double[] sorted, double share) {
        return share <= 0 ? 9 : share >= 1 ? -9 : sorted[(int) ((1 - share) * (sorted.length - 1))];
    }

    public Settings settings() {
        return s;
    }

    /** The first y over everything the waters reach. */
    public int ceiling() {
        return Math.min(TOP_MAX, (int) Math.ceil(s.level() + s.levelSwing() + Math.max(0, s.upperRise())) + 1);
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** Blocks past the line where a noise crosses {@code cut} (negative on the low side), good near the line. */
    private static double edge(Simplex n, double x, double z, double scale, double cut) {
        double h = 2, c = n.noise(x / scale, z / scale) - cut;
        double gx = (n.noise((x + h) / scale, z / scale) - cut - c) / h, gz = (n.noise(x / scale, (z + h) / scale) - cut - c) / h;
        return c / Math.max(0.35 / scale, Math.sqrt(gx * gx + gz * gz));
    }

    /** A river's depth share across it: {@code e} 0 in the middle, 1 at the bank. */
    private static double lens(double e) {
        return e >= 1 ? 0 : Math.pow(1 - e * e, 0.55);
    }

    /** Whether the stretch round (x, z) has any waters: a cheap no for most of the deep. */
    public boolean inReach(double x, double z) {
        return s.enabled() && region.noise(x / s.scale(), z / s.scale()) > regionCut;
    }

    /** Fills {@code c} for block column (x, z). */
    public void column(int x, int z, Column c) {
        bodies(x, z, c);
        if (!c.wet()) return;
        fall(x, z, c);
        if (c.depth > 0) inBell(x, z, c);
        if (c.bell != null) return;
        if (c.depth > 5) {
            Head h = head(Math.floorDiv(x, s.headCell()), Math.floorDiv(z, s.headCell()));
            if (h != null && Math.hypot(x - h.x(), z - h.z()) <= h.r() + HEAD_REACH) c.head = h;
        }
        if (c.depth < CAIRN_UNDER) return;
        int i = Math.floorDiv(x, s.cairnCell()), j = Math.floorDiv(z, s.cairnCell());
        Cairn k = cairns.get(i, j);
        if (k == null) return;
        double d = Math.hypot(x - k.x(), z - k.z());
        if (d > CAIRN_R + 1) return;
        c.cairn = k;
        c.cairnD = d;
    }

    private void inBell(int x, int z, Column c) {
        Bell b = bell(Math.floorDiv(x, s.bellCell()), Math.floorDiv(z, s.bellCell()));
        if (b == null) return;
        double d = Math.hypot(x - b.x(), z - b.z());
        if (d > b.r() + 3) return;
        c.bell = b;
        c.bellD = d / (1 + 0.1 * coast.noise(x / 8.0 + 90, z / 8.0));
        int y = b.air();
        while (c.bellD < b.inner(y)) y++;
        c.airBottom = b.air();
        c.airTop = y;
    }

    private void bodies(int x, int z, Column c) {
        c.clear();
        if (!s.enabled()) return;
        double px = x + 0.5, pz = z + 0.5;
        // the stretch thins out toward its own coast
        double in = (region.noise(px / s.scale(), pz / s.scale()) - regionCut) / 0.12;
        if (in <= 0) return;
        double free = probe.clear(x, z);
        if (free <= 0) return;
        double thin = Math.sqrt(smooth(in) * smooth(free / CLEAR));
        double wx = px + 16 * warp.noise(px / 60, pz / 60), wz = pz + 16 * warp.noise(px / 60 + 40, pz / 60 - 40);
        double rag = 1 + 0.3 * coast.noise(px / 14, pz / 14) + 0.12 * coast.noise(px / 5 + 60, pz / 5), broad = 1 + 0.35 * wide.noise(px / 85, pz / 85);
        double drift = s.level() + s.levelSwing() * level.noise(px / 220, pz / 220);
        double m = s.upperShare() <= 0 ? 0 : smooth((two.noise(px / 260, pz / 260) - twoCut) / 0.3);
        // the main body: a lake where it is one, a lane where one runs, sinking where the upper level runs over it
        double lk = edge(lake, wx, wz, s.lakeScale(), lakeCut);
        double depth = lk <= 0 ? 0 : s.lakeDepth() * Math.sqrt(Math.min(1, lk / (16 * rag))) * (1 - 0.3 * m);
        depth = Math.max(depth, s.laneDepth() * lens(Math.abs(edge(lane, wx, wz, s.laneScale(), 0)) / (s.laneWidth() * rag))) * thin;
        int top = Math.min(TOP_MAX, (int) Math.round(drift - s.lowerDrop() * m));
        depth = Math.min(depth, top - s.bottomMin());
        if (depth >= MIN_DEPTH) {
            c.depth = depth;
            c.top = top;
            c.bottom = (int) Math.ceil(top - depth);
        }
        if (m <= 0) return;
        double up = s.upperDepth() * lens(Math.abs(edge(upper, wx, wz, s.laneScale() * 1.15, 0)) / (s.upperWidth() * rag * broad)) * Math.sqrt(m) * thin;
        int upTop = Math.min(TOP_MAX, (int) Math.round(drift + s.upperRise() * m));
        // always clear air between the two, or no upper level at all
        up = Math.min(up, upTop - (c.depth > 0 ? c.top : top) - 4);
        if (up < MIN_DEPTH) return;
        c.upperDepth = up;
        c.upperTop = upTop;
        c.upperBottom = (int) Math.ceil(upTop - up);
    }

    /** A fall through this column, from the water over it down to the next water or the sea. */
    private void fall(int x, int z, Column c) {
        int q = s.fallCell(), i = Math.floorDiv(x, q), j = Math.floorDiv(z, q);
        long h = mix(seed ^ 0x38495AB5C2B2AE3DL ^ mix(((long) i << 32) ^ (j & 0xFFFFFFFFL)));
        double fx = i * q + 3 + ((h >>> 8) & 0xFFF) / 4096.0 * (q - 6), fz = j * q + 3 + ((h >>> 20) & 0xFFF) / 4096.0 * (q - 6);
        double roll = ((h >>> 32) & 0xFFFFF) / (double) 0x100000, rad = FALL_R * (0.6 + 0.4 * (((h >>> 52) & 0xFF) / 255.0));
        double dx = x + 0.5 - fx, dz = z + 0.5 - fz;
        if (dx * dx + dz * dz > rad * rad) return;
        if (c.upperDepth >= 3) {
            if (roll >= s.upperFalls()) return;
            c.fallTop = c.upperBottom;
            c.fallBottom = c.depth > 0 ? c.top : s.seaLevel();
        } else if (c.upperDepth == 0 && c.depth >= 3 && roll < s.voidFalls()) {
            c.fallTop = c.bottom;
            c.fallBottom = s.seaLevel();
        }
    }

    /** Whether block (x, y, z) of a column is a reef's rock. */
    public boolean rock(Column c, int x, int y, int z) {
        if (c.bell != null) return bellRock(c, x, y, z);
        if (c.depth <= 5 || y < c.bottom || y >= c.top) return false;
        if (c.cairn != null) {
            int f = c.cairn.floor();
            if (y <= f) return c.cairnD <= CAIRN_R && y > f - 1 - 3 * (1 - c.cairnD * c.cairnD / (CAIRN_R * CAIRN_R)) && y > c.bottom;
            return false; // open water over the cairn
        }
        if (y > c.top - 3 || y < c.bottom + 2) return false;
        if (c.head != null && headRock(c.head, x, y, z)) return true;
        if (s.reefs() <= 0) return false;
        double a = x / 16.0, b = y * 1.6 / 16, d = z / 16.0;
        double n = (reef.noise(a, d) + coast.noise(a + 7, b) + wide.noise(d - 9, b)) / 1.9;
        // round off toward the water's faces instead of cut flat there
        double mid = Math.abs((y + 0.5 - c.bottom) / (c.top - c.bottom) * 2 - 1);
        // and thin out toward a head, so its shape shows
        double room = c.head == null ? 0 : 1.6 * (1 - Math.hypot(x - c.head.x(), z - c.head.z()) / (c.head.r() + HEAD_REACH));
        return n > 0.85 - s.reefs() * 1.1 + 0.35 * mid * mid * mid + room;
    }

    /** A reef head's rock: shelves round a stem, each off to its own side, broad above and drawn in below; or a ring standing on edge. */
    private boolean headRock(Head h, int x, int y, int z) {
        if (y < h.low() || y > h.high()) return false;
        double dx = x - h.x(), dz = z - h.z(), rag = 1 + 0.25 * coast.noise(x / 5.0 + 30, z / 5.0 + y * 0.12);
        if (h.ring()) {
            double along = dx * Math.cos(h.turn()) + dz * Math.sin(h.turn()), off = dz * Math.cos(h.turn()) - dx * Math.sin(h.turn());
            double half = (h.high() - h.low() + 1) / 2.0, up = y + 0.5 - (h.low() + half), w = Math.max(2.8, Math.min(h.r(), half * 1.2) - 1), a = Math.atan2(up, along);
            // thick at its foot, thin and worn at the crown
            double thick = (1.5 - 0.35 * Math.sin(a)) * rag;
            return Math.hypot(Math.hypot(along * (half - 1) / w, up) - (half - 1), off) < thick;
        }
        int tiers = Math.max(2, (h.high() - h.low() + 1) / 3);
        double stem = (1.3 + 0.12 * (h.high() - y)) * rag;
        if (dx * dx + dz * dz < stem * stem) return true;
        for (int k = 0; k < tiers; k++) {
            long m = mix(h.seed() + k * 0x9E3779B97F4A7C15L);
            double t = h.turn() + k * 2.4, side = h.r() * 0.3, rad = Math.min(h.r() * (0.6 + 0.4 * ((m >>> 11 & 0xFF) / 255.0)) * rag, h.r() * 0.7 + HEAD_REACH);
            double d = Math.hypot(dx - Math.cos(t) * side, dz - Math.sin(t) * side) / rad;
            // the lowest keeps room for its taper
            int top = k == 0 ? h.high() : Math.max(h.low() + 2, h.high() - k * 3 - (int) (m >>> 21 & 1));
            if (d < 1 && y <= top && y > top - 1 - 2.2 * (1 - d)) return true;
        }
        return false;
    }

    /** A bell's rock: a rough dome with a hollow in it, a door on one side of its rim and a ledge at the water inside. */
    private static boolean bellRock(Column c, int x, int y, int z) {
        Bell b = c.bell;
        // a ragged rim
        int rim = b.mouth() + (int) Math.floorMod(mix(b.seed() ^ (x * 31L + z)) >>> 7, 3L);
        if (y < rim || y > b.crown() || c.bellD >= b.outer(y)) return false;
        double turn = Math.abs(Math.IEEEremainder(Math.atan2(z - b.z(), x - b.x()) - b.door(), Math.PI * 2));
        if (y < b.air() - 1 && turn < BELL_DOOR) return false;
        double in = b.inner(y);
        if (y < b.air() && y >= b.air() - 2 && turn > BELL_DOOR * 2) in -= BELL_LEDGE;
        return c.bellD >= in;
    }

    /** Whether water may stand or fall at block (x, y, z). */
    public boolean held(int x, int y, int z, Column scratch) {
        if (!s.enabled() || y >= ceiling() || y < s.seaLevel()) return false;
        column(x, z, scratch);
        return scratch.held(y);
    }

    /** The cairn reef of grid cell (i, j), or null: in the middle of a deep lake, clear of the shoals. */
    public Cairn cairn(int i, int j) {
        return s.enabled() ? cairns.get(i, j) : null;
    }

    /** The air bell of grid cell (i, j), or null. */
    public Bell bell(int i, int j) {
        return s.enabled() && s.bellChance() > 0 ? bells.get(i, j) : null;
    }

    /** The reef head of grid cell (i, j), or null. */
    public Head head(int i, int j) {
        return s.enabled() && s.headChance() > 0 ? heads.get(i, j) : null;
    }

    private Head makeHead(int i, int j) {
        long h = mix(seed ^ 0x71C9A3E5D4B82F6DL ^ mix(((long) i << 32) ^ (j & 0xFFFFFFFFL)));
        SplittableRandom r = new SplittableRandom(h);
        if (r.nextDouble() >= s.headChance()) return null;
        double rad = s.headRadius() * (0.75 + 0.5 * r.nextDouble()), turn = r.nextDouble() * Math.PI * 2, kind = r.nextDouble();
        int q = s.headCell(), pad = (int) Math.ceil(rad) + HEAD_REACH;
        if (q <= 2 * pad) return null;
        Column c = new Column();
        tries:
        for (int t = 0; t < 10; t++) {
            int x = i * q + pad + r.nextInt(q - 2 * pad), z = j * q + pad + r.nextInt(q - 2 * pad), low = Integer.MIN_VALUE, high = Integer.MAX_VALUE;
            for (int k = 0; k <= 24; k++) {
                double a = k * Math.PI / 6, d = k == 24 ? 0 : k < 12 ? rad + 1 : rad * 0.55;
                int ax = x + (int) Math.round(Math.cos(a) * d), az = z + (int) Math.round(Math.sin(a) * d);
                bodies(ax, az, c);
                if (c.depth <= 5 || !probe.open(ax, az)) continue tries;
                low = Math.max(low, c.bottom + 2);
                high = Math.min(high, c.top - 3);
            }
            if (high - low + 1 < HEAD_LEAST) continue;
            if (s.cairnCell() > 0 && nearCairn(x, z, rad + HEAD_REACH) || nearBell(x, z, rad + HEAD_REACH)) continue;
            boolean ring = high - low + 1 >= RING_LEAST && kind < s.ringShare();
            // a head keeps a little water over it, more in deep lakes
            if (!ring) high -= r.nextInt(Math.max(1, high - low + 2 - HEAD_LEAST) / 2 + 1);
            return new Head(x, z, low, high, rad, turn, ring, h);
        }
        return null;
    }

    private boolean nearCairn(int x, int z, double r) {
        for (int e = -1; e <= 1; e++)
            for (int f = -1; f <= 1; f++) {
                Cairn k = cairns.get(Math.floorDiv(x, s.cairnCell()) + e, Math.floorDiv(z, s.cairnCell()) + f);
                if (k != null && Math.hypot(k.x() - x, k.z() - z) < CAIRN_R + r + 4) return true;
            }
        return false;
    }

    private boolean nearBell(int x, int z, double r) {
        for (int e = -1; e <= 1; e++)
            for (int f = -1; f <= 1; f++) {
                Bell b = bell(Math.floorDiv(x, s.bellCell()) + e, Math.floorDiv(z, s.bellCell()) + f);
                if (b != null && Math.hypot(b.x() - x, b.z() - z) < b.r() + r + 4) return true;
            }
        return false;
    }

    private Bell makeBell(int i, int j) {
        long h = mix(seed ^ 0x2545F4914F6CDD1DL ^ mix(((long) i << 32) ^ (j & 0xFFFFFFFFL)));
        SplittableRandom r = new SplittableRandom(h);
        if (r.nextDouble() >= s.bellChance()) return null;
        double rad = s.bellRadius() * (0.8 + 0.4 * r.nextDouble()), door = r.nextDouble() * Math.PI * 2;
        int q = s.bellCell(), pad = (int) rad + 4;
        if (q <= 2 * pad) return null;
        Column c = new Column();
        tries:
        for (int t = 0; t < 24; t++) {
            int x = i * q + pad + r.nextInt(q - 2 * pad), z = j * q + pad + r.nextInt(q - 2 * pad);
            bodies(x, z, c);
            int under = Math.min(BELL_UNDER, (int) c.depth - 3), top = c.top;
            if (under < 7 || c.upperDepth > 0 || top + BELL_OVER >= ceiling() || !probe.open(x, z)) continue;
            for (int k = 0; k < 16; k++) {
                double a = k * Math.PI / 8;
                int ax = x + (int) Math.round(Math.cos(a) * (rad + 1)), az = z + (int) Math.round(Math.sin(a) * (rad + 1));
                bodies(ax, az, c);
                // water all round it, down past its rim
                if (c.depth < under || c.upperDepth > 0 || Math.abs(c.top - top) > 1 || !probe.open(ax, az)) continue tries;
            }
            if (s.cairnCell() > 0)
                for (int e = -1; e <= 1; e++)
                    for (int f = -1; f <= 1; f++) {
                        Cairn k = cairns.get(Math.floorDiv(x, s.cairnCell()) + e, Math.floorDiv(z, s.cairnCell()) + f);
                        if (k != null && Math.hypot(k.x() - x, k.z() - z) < CAIRN_R + rad + 6) continue tries;
                    }
            return new Bell(x, z, top + BELL_OVER - 1, top - under, top - under + 4, rad, door, h);
        }
        return null;
    }

    private Cairn makeCairn(int i, int j) {
        long h = mix(seed ^ 0x52DCE729DA3ED6E1L ^ mix(((long) i << 32) ^ (j & 0xFFFFFFFFL)));
        SplittableRandom r = new SplittableRandom(h);
        int q = s.cairnCell(), pad = (int) CAIRN_R + 3;
        Column c = new Column();
        tries:
        for (int t = 0; t < 48; t++) {
            int x = i * q + pad + r.nextInt(Math.max(1, q - 2 * pad)), z = j * q + pad + r.nextInt(Math.max(1, q - 2 * pad));
            bodies(x, z, c);
            if (c.depth < CAIRN_UNDER + 3 || c.upperDepth > 0 || !probe.open(x, z)) continue;
            int top = c.top;
            for (int k = 0; k < 24; k++) {
                double a = k * Math.PI / 8, q2 = k < 16 ? CAIRN_R : CAIRN_R * 0.6;
                int ax = x + (int) Math.round(Math.cos(a) * q2), az = z + (int) Math.round(Math.sin(a) * q2);
                bodies(ax, az, c);
                if (c.depth < CAIRN_UNDER + 2 || Math.abs(c.top - top) > 1 || !probe.open(ax, az)) continue tries;
            }
            return new Cairn(x, z, top - CAIRN_UNDER, h);
        }
        return null;
    }
}
