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
     * @param cairnCell   grid that may hold one cairn reef per cell, blocks
     * @param bottomMin   lowest y the water reaches (the falls go on to the sea)
     * @param seaLevel    the tear sea's surface, y
     */
    public record Settings(boolean enabled, double share, double scale, int level, double levelSwing, double lakeShare, double lakeScale, double lakeDepth,
            double laneScale, double laneWidth, double laneDepth, double upperShare, double upperRise, double lowerDrop, double upperWidth, double upperDepth,
            int fallCell, double upperFalls, double voidFalls, double reefs, int cairnCell, int bottomMin, int seaLevel) {
        public static final Settings DEFAULT = new Settings(true, 0.55, 420, -29, 4, 0.26, 125, 15, 140, 6, 7.5, 0.35, 8, 9, 11, 8, 26, 0.5, 0.12, 0.3, 160, -52, -56);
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

        public void clear() {
            depth = upperDepth = 0;
            top = bottom = upperTop = upperBottom = fallTop = fallBottom = 0;
            cairn = null;
        }

        public boolean wet() {
            return depth > 0 || upperDepth > 0;
        }

        public boolean falls() {
            return fallTop > fallBottom;
        }

        /** Whether block y lies in a standing body, reefs and all. */
        public boolean body(int y) {
            return depth > 0 && y >= bottom && y < top || upperDepth > 0 && y >= upperBottom && y < upperTop;
        }

        /** Whether water may stand or fall at block y. */
        public boolean held(int y) {
            return body(y) || y >= fallBottom && y < fallTop;
        }
    }

    /** A cairn's reef: its middle and its floor block's y. */
    public record Cairn(int x, int z, int floor, long seed) {}

    /** The cairn reef's radius, blocks, and how far under the surface its floor lies. */
    public static final double CAIRN_R = 7.5;
    public static final int CAIRN_UNDER = 10;
    private static final double MIN_DEPTH = 2, FALL_R = 1.6;

    private final long seed;
    private final Settings s;
    private final Probe probe;
    private final Simplex region, level, warp, lake, lane, upper, two, coast, wide, reef;
    private final double regionCut, lakeCut, twoCut;
    private final CellCache<Cairn> cairns = new CellCache<>(4096, this::makeCairn);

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
        if (c.depth < CAIRN_UNDER) return;
        int i = Math.floorDiv(x, s.cairnCell()), j = Math.floorDiv(z, s.cairnCell());
        Cairn k = cairns.get(i, j);
        if (k == null) return;
        double d = Math.hypot(x - k.x(), z - k.z());
        if (d > CAIRN_R + 1) return;
        c.cairn = k;
        c.cairnD = d;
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
        if (c.depth <= 5 || y < c.bottom || y >= c.top) return false;
        if (c.cairn != null) {
            int f = c.cairn.floor();
            if (y <= f) return c.cairnD <= CAIRN_R && y > f - 1 - 3 * (1 - c.cairnD * c.cairnD / (CAIRN_R * CAIRN_R)) && y > c.bottom;
            return false; // open water over the cairn
        }
        if (s.reefs() <= 0 || y > c.top - 4 || y < c.bottom + 2) return false;
        double a = x / 11.0, b = y * 1.9 / 11, d = z / 11.0;
        double n = (reef.noise(a, d) + coast.noise(a + 7, b) + wide.noise(d - 9, b)) / 1.9;
        return n > 0.85 - s.reefs() * 1.1;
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
