package io.github.rowena151.endoverhaul.terrain;

import java.util.function.DoubleSupplier;

/**
 * The outline and bed of a Breath Fen's tear pool, on one chunk's 16x16 columns (index {@code dx * 16 + dz}). Pure maths:
 * no Minecraft types. A pool is a lobed, stretched blob that follows the ground it lies on: it laps against the foot of a
 * higher terrace, stops short of a drop, goes round a tree's foot and may hold an islet. Every tear column has solid
 * ground or more tears on all eight sides of it, and solid ground a block under its bed, so it can never spill.
 */
public final class FenPool {
    private FenPool() {}

    public static final int NONE = Integer.MIN_VALUE;

    /**
     * What a pool may be.
     *
     * @param radiusMin, radiusMax mean radius, blocks
     * @param depth     deepest the tears stand, blocks
     * @param dig       most a column's ground may stand over the tears and still be dug away
     * @param minCells  fewest columns of tears that make a pool
     * @param islet     chance that a pool with room for one has an islet
     */
    public record Settings(double radiusMin, double radiusMax, int depth, int dig, int minCells, double islet) {}

    /** A pool: the y of its top tears, how deep they stand over each column (0: none) and how many columns hold any. */
    public record Shape(int level, int[] depth, int cells) {
        public boolean wet(int dx, int dz) {
            return dx >= 0 && dz >= 0 && dx < 16 && dz < 16 && depth[dx * 16 + dz] > 0;
        }

        /** Whether the dry column (dx, dz) lies within {@code reach} columns (sideways or cornerwise) of the tears. */
        public boolean shore(int dx, int dz, int reach) {
            if (wet(dx, dz)) return false;
            for (int i = -reach; i <= reach; i++)
                for (int j = -reach; j <= reach; j++) if (wet(dx + i, dz + j)) return true;
            return false;
        }
    }

    /**
     * A pool round or beside column (cx, cz), on that column's ground, or null where the ground has no room for one.
     *
     * @param ground the y of each column's top solid block, {@link #NONE} where no pool may touch
     * @param solid  how many blocks from that top down are solid (what a pool's bank and bed need)
     * @param foot   a column to keep dry with the ones beside it (a tree's foot), or -1
     */
    public static Shape shape(Settings s, int[] ground, int[] solid, int cx, int cz, int foot, DoubleSupplier r) {
        int here = ground[cx * 16 + cz];
        if (here == NONE) return null;
        double radius = s.radiusMin() + (s.radiusMax() - s.radiusMin()) * r.getAsDouble();
        double turn = r.getAsDouble() * Math.PI, stretch = 0.72 + 0.28 * r.getAsDouble(), a = r.getAsDouble() * 2 * Math.PI, b = r.getAsDouble() * 2 * Math.PI;
        // A wide pool's middle is moved in from the chunk's edge, or that edge would cut it straight.
        double keep = 1 + Math.min(6.5, 1.1 * radius), mx = Math.max(keep, Math.min(15 - keep, cx)), mz = Math.max(keep, Math.min(15 - keep, cz));
        boolean[] blob = new boolean[256];
        for (int dx = 1; dx < 15; dx++)
            for (int dz = 1; dz < 15; dz++) {
                double x = dx - mx, z = dz - mz, u = x * Math.cos(turn) + z * Math.sin(turn), v = (z * Math.cos(turn) - x * Math.sin(turn)) / stretch;
                double t = Math.atan2(v, u);
                blob[dx * 16 + dz] = Math.hypot(u, v) <= radius * (1 + 0.2 * Math.sin(2 * t + a) + 0.14 * Math.sin(3 * t + b))
                        && (foot < 0 || Math.max(Math.abs(dx - foot / 16), Math.abs(dz - foot % 16)) > 1);
            }
        // The level that gives the widest pool: the ground at its middle, or a step or more under it, dug down to.
        boolean[] best = null;
        int level = 0, cells = 0;
        for (int y = here; y >= here - s.dig(); y--) {
            boolean[] in = fit(s, blob, ground, solid, y);
            int n = trim(in);
            if (n > cells) {
                best = in;
                level = y;
                cells = n;
            }
        }
        if (cells < s.minCells()) return null;
        int[] shore = distance(best);
        if (r.getAsDouble() < s.islet()) {
            int at = -1;
            for (int k = 0; k < 256; k++) if (shore[k] >= 3 && ground[k] == level && (at < 0 || shore[k] > shore[at])) at = k;
            if (at >= 0) {
                boolean[] with = best.clone();
                int side = r.getAsDouble() < 0.5 ? 1 : 16;
                with[at] = false;
                if (ground[at + side] == level) with[at + side] = false;
                int n = trim(with);
                if (n >= s.minCells()) {
                    best = with;
                    cells = n;
                    shore = distance(best);
                }
            }
        }
        // Shallows along the shore, deeper by a step every two columns out.
        int[] depth = new int[256];
        for (int k = 0; k < 256; k++) if (best[k]) depth[k] = Math.max(1, Math.min(s.depth(), (shore[k] + 1) / 2));
        return new Shape(level, depth, cells);
    }

    /** The blob's columns that can hold tears at {@code y}: little to dig, and a bank or bed all round them. */
    private static boolean[] fit(Settings s, boolean[] blob, int[] ground, int[] solid, int y) {
        boolean[] in = new boolean[256];
        for (int dx = 1; dx < 15; dx++)
            for (int dz = 1; dz < 15; dz++) {
                int k = dx * 16 + dz;
                if (!blob[k] || ground[k] - y > s.dig()) continue;
                boolean held = true;
                for (int i = -1; i <= 1 && held; i++)
                    for (int j = -1; j <= 1 && held; j++) {
                        int q = k + i * 16 + j;
                        held = ground[q] != NONE && ground[q] >= y && ground[q] - solid[q] < y - s.depth() - 1;
                    }
                in[k] = held;
            }
        return in;
    }

    /** Takes off one-wide spurs, then all but the largest joined piece. Returns its size. */
    private static int trim(boolean[] in) {
        for (int pass = 0; pass < 2; pass++) {
            boolean[] was = in.clone();
            for (int k = 0; k < 256; k++) if (was[k] && beside(was, k) < 2) in[k] = false;
        }
        int[] piece = new int[256], open = new int[256];
        int best = 0, size = 0, pieces = 0;
        for (int k = 0; k < 256; k++) {
            if (!in[k] || piece[k] != 0) continue;
            int head = 0, tail = 0;
            piece[k] = ++pieces;
            open[tail++] = k;
            while (head < tail) {
                int c = open[head++];
                for (int d : new int[] {1, -1, 16, -16}) {
                    int q = c + d; // never off the chunk: no tears on its edge columns
                    if (in[q] && piece[q] == 0) {
                        piece[q] = pieces;
                        open[tail++] = q;
                    }
                }
            }
            if (tail > size) {
                size = tail;
                best = pieces;
            }
        }
        for (int k = 0; k < 256; k++) if (piece[k] != best) in[k] = false;
        return size;
    }

    private static int beside(boolean[] in, int k) {
        return (in[k + 1] ? 1 : 0) + (in[k - 1] ? 1 : 0) + (in[k + 16] ? 1 : 0) + (in[k - 16] ? 1 : 0);
    }

    /** Steps from each column of tears to the nearest dry one, sideways: 1 at the shore, 0 on dry ground. */
    private static int[] distance(boolean[] in) {
        int[] d = new int[256];
        for (int k = 0; k < 256; k++) d[k] = in[k] ? 99 : 0;
        for (int step = 1; step < 9; step++)
            for (int k = 0; k < 256; k++)
                if (d[k] == 99 && (d[k + 1] == step - 1 || d[k - 1] == step - 1 || d[k + 16] == step - 1 || d[k - 16] == step - 1)) d[k] = step;
        return d;
    }
}
