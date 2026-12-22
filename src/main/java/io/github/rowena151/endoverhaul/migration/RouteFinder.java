package io.github.rowena151.endoverhaul.migration;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * Bends a wished-for line through the air until it is clear of everything solid: pure maths. At each step along the line
 * it may lie some way to the side and at some height; the cheapest run of such places that keeps its distance from what
 * is filled, never turning or climbing sharply, is the route (dynamic programming, so it finds one if there is one).
 */
public final class RouteFinder {
    /** What is filled, in boxes {@link #CELL} wide and high: bit {@code k} for the heights from {@code bottom + k * CELL}. */
    @FunctionalInterface
    public interface Filled {
        long mask(int cellX, int cellZ);
    }

    public static final int CELL = 4;
    /** Blocks between a line's points, and between the places beside it that are tried. */
    static final double STEP = 8, SIDE = 5;
    /** Most cells kept clear all round a route's middle. */
    private static final int CLEAR = 2;

    private final Filled filled;
    private final int bottom, levels, sides;
    private final Map<Long, Long> read = new HashMap<>(), grown = new HashMap<>();

    /** @param bottom, top heights it may use (at most 256 apart); @param reach how far aside of its line a route may go */
    public RouteFinder(Filled filled, int bottom, int top, int reach) {
        this.filled = filled;
        this.bottom = bottom;
        this.levels = Math.min(64, (top - bottom) / CELL);
        this.sides = (int) (reach / SIDE);
    }

    private long mask(int cx, int cz) {
        return read.computeIfAbsent((long) cx << 32 ^ cz & 0xFFFFFFFFL, k -> filled.mask(cx, cz));
    }

    private long near(int cx, int cz) {
        return grown.computeIfAbsent((long) cx << 32 ^ cz & 0xFFFFFFFFL, k -> {
            long m = 0;
            for (int i = -CLEAR; i <= CLEAR; i++) for (int j = -CLEAR; j <= CLEAR; j++) m |= mask(cx + i, cz + j);
            for (int n = 0; n < CLEAR; n++) m |= m << 1 | m >>> 1;
            return m;
        });
    }

    int level(double y) {
        return Math.clamp((int) Math.floor((y - bottom) / CELL), 1, levels - 2);
    }

    /** Whether (x, y, z) has open air all round it. */
    public boolean open(double x, double y, double z) {
        return (near(Math.floorDiv((int) Math.floor(x), CELL), Math.floorDiv((int) Math.floor(z), CELL)) >>> level(y) & 1) == 0;
    }

    /**
     * The clear route along {@code line}, or null if there is none. Its first and last points stay where they are.
     * {@code line}'s points should lie about {@link #STEP} apart.
     */
    @Nullable
    public double[][] thread(double[][] line, boolean closed) {
        int n = line.length, across = 2 * sides + 1, states = across * levels, mid = sides * levels;
        double[][] side = new double[n][];
        for (int i = 0; i < n; i++) {
            double[] a = line[i == 0 ? closed ? n - 2 : 0 : i - 1], b = line[i == n - 1 ? closed ? 1 : n - 1 : i + 1];
            double dx = b[0] - a[0], dz = b[2] - a[2], l = Math.max(1e-6, Math.hypot(dx, dz));
            side[i] = new double[] {-dz / l * SIDE, dx / l * SIDE};
        }
        float[] cost = new float[states], next = new float[states];
        byte[][] from = new byte[n][states];
        Arrays.fill(cost, Float.MAX_VALUE);
        cost[mid + level(line[0][1])] = 0;
        for (int i = 1; i < n; i++) {
            Arrays.fill(next, Float.MAX_VALUE);
            for (int s = 0; s < across; s++) {
                int o = s - sides;
                // No farther aside than it can come back from by the end.
                if (Math.abs(o) > Math.min(i, n - 1 - i)) continue;
                double x = line[i][0] + side[i][0] * o, z = line[i][2] + side[i][1] * o;
                long shut = near(Math.floorDiv((int) Math.floor(x), CELL), Math.floorDiv((int) Math.floor(z), CELL));
                double want = (line[i][1] - bottom) / CELL - 0.5;
                for (int k = 1; k < levels - 1; k++) {
                    if ((shut >>> k & 1) != 0) continue;
                    float best = Float.MAX_VALUE;
                    int by = 0;
                    for (int ds = -1; ds <= 1; ds++) {
                        int ps = s + ds;
                        if (ps < 0 || ps >= across) continue;
                        for (int dk = -1; dk <= 1; dk++) {
                            float c = cost[ps * levels + k + dk];
                            if (c == Float.MAX_VALUE) continue;
                            c += ds * ds * 0.6F + dk * dk * 0.6F;
                            if (c < best) {
                                best = c;
                                by = (ds + 1) * 3 + dk + 1;
                            }
                        }
                    }
                    if (best == Float.MAX_VALUE) continue;
                    next[s * levels + k] = best + (float) (o * o * 0.02 + Math.abs(k - want) * 0.35);
                    from[i][s * levels + k] = (byte) by;
                }
            }
            float[] t = cost;
            cost = next;
            next = t;
        }
        int at = mid + level(line[n - 1][1]);
        if (cost[at] == Float.MAX_VALUE) return null;
        double[][] out = new double[n][];
        for (int i = n - 1; i >= 0; i--) {
            int s = at / levels, k = at % levels, o = s - sides;
            out[i] = new double[] {line[i][0] + side[i][0] * o, bottom + (k + 0.5) * CELL, line[i][2] + side[i][1] * o};
            if (i == 0) break;
            int by = from[i][at];
            at = (s + by / 3 - 1) * levels + k + by % 3 - 1;
        }
        out[0][1] = line[0][1];
        out[n - 1][1] = line[n - 1][1];
        // As smooth as it can be without shaving a corner off something.
        double[][] once = smooth(out, closed), twice = smooth(once, closed);
        return clean(twice, closed) ? twice : clean(once, closed) ? once : out;
    }

    /** Whether the curve through {@code p} keeps a cell clear all round. */
    private boolean clean(double[][] p, boolean closed) {
        MigrationRoute r = new MigrationRoute(closed ? Arrays.copyOf(p, p.length - 1) : p, closed);
        int steps = (int) (r.length() / 2);
        for (int i = 0; i <= steps; i++) {
            double[] at = r.point(i / (double) steps);
            int cx = Math.floorDiv((int) Math.floor(at[0]), CELL), cz = Math.floorDiv((int) Math.floor(at[2]), CELL);
            long m = 0;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) m |= mask(cx + a, cz + b);
            if (((m | m << 1 | m >>> 1) >>> level(at[1]) & 1) != 0) return false;
        }
        return true;
    }

    /** Takes the corners off, the ends left in place. */
    private static double[][] smooth(double[][] p, boolean closed) {
        int n = p.length;
        double[][] out = new double[n][3];
        for (int i = 0; i < n; i++) {
            int w = closed ? 2 : Math.min(2, Math.min(i, n - 1 - i));
            for (int d = -w; d <= w; d++) {
                double[] q = p[closed ? Math.floorMod(i + d, n - 1) : i + d];
                for (int k = 0; k < 3; k++) out[i][k] += q[k] / (2 * w + 1);
            }
        }
        return out;
    }

    /** {@code curve} (0 to 1 in, x y z out) as a line of points about {@link #STEP} apart. */
    static double[][] sample(java.util.function.DoubleFunction<double[]> curve, int fine) {
        double[][] f = new double[fine + 1][];
        double[] upTo = new double[fine + 1];
        for (int i = 0; i <= fine; i++) {
            f[i] = curve.apply(i / (double) fine);
            if (i > 0) upTo[i] = upTo[i - 1] + MigrationRoute.dist(f[i - 1], f[i]);
        }
        int n = Math.max(4, (int) Math.round(upTo[fine] / STEP));
        double[][] out = new double[n + 1][];
        int j = 1;
        for (int i = 0; i <= n; i++) {
            double want = upTo[fine] * i / n;
            while (j < fine && upTo[j] < want) j++;
            double t = Math.clamp((want - upTo[j - 1]) / Math.max(1e-9, upTo[j] - upTo[j - 1]), 0, 1);
            out[i] = new double[] {f[j - 1][0] + (f[j][0] - f[j - 1][0]) * t, f[j - 1][1] + (f[j][1] - f[j - 1][1]) * t, f[j - 1][2] + (f[j][2] - f[j - 1][2]) * t};
        }
        return out;
    }
}
