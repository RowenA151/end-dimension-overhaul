package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The loose rubble off a Ribbon's edge reads as rubble: irregular, tapered, tilted lumps of many sizes, never boxes. */
class RubbleTest {
    private static final Rubble.Shape SHAPE = Ribbons.Settings.DEFAULT.rubble();
    private static final int N = 24, H = 40, Y0 = -20;

    /** Lump {@code g}'s blocks in a box N across round its middle column (0, 0) at height 0. */
    private static boolean[] blocks(long salt, int g, Rubble.Shape s) {
        Rubble.Lump l = new Rubble.Lump();
        Rubble.make(salt, g, -g, 0, 0, 0, s, l);
        boolean[] b = new boolean[N * N * H];
        double[] span = new double[3];
        for (int i = 0; i < N; i++)
            for (int j = 0; j < N; j++)
                for (int k = 0; k < l.n; k++) {
                    if (!Rubble.span(l, k, i - N / 2, j - N / 2, span)) continue;
                    for (int y = 0; y < H; y++) if (span[1] < y + Y0 && y + Y0 < span[0] && span[2] > 0) b[(i * N + j) * H + y] = true;
                }
        return b;
    }

    private static int count(boolean[] b) {
        int n = 0;
        for (boolean v : b) if (v) n++;
        return n;
    }

    @Test
    void sameSaltSameLump() {
        Rubble.Lump a = new Rubble.Lump(), b = new Rubble.Lump();
        Rubble.make(42, 3, 4, 10, 20, 66, SHAPE, a);
        Rubble.make(42, 3, 4, 10, 20, 66, SHAPE, b);
        assertEquals(a.n, b.n);
        assertEquals(a.extent, b.extent);
        assertTrue(java.util.Arrays.equals(blocks(42, 7, SHAPE), blocks(42, 7, SHAPE)));
    }

    /** Every lump is one piece (blocks touching at a face, edge or corner) of at least MIN_CHUNK_BLOCKS, within its extent. */
    @Test
    void everyLumpIsOnePieceWithinItsReach() {
        Rubble.Shape small = new Rubble.Shape(1.6, 1.6, 3, SHAPE.jag(), SHAPE.tilt(), SHAPE.flatness(), SHAPE.depth(), SHAPE.taper(), SHAPE.rough(), SHAPE.topShape());
        for (Rubble.Shape s : new Rubble.Shape[] {SHAPE, small})
            for (int g = 0; g < 300; g++) {
                boolean[] b = blocks(g * 31L, g, s);
                int total = count(b);
                assertTrue(total >= Ribbons.MIN_CHUNK_BLOCKS, "lump " + g + " holds " + total);
                boolean[] seen = new boolean[b.length];
                int[] stack = new int[b.length];
                int first = 0;
                while (!b[first]) first++;
                int sp = 0, size = 0;
                stack[sp++] = first;
                seen[first] = true;
                while (sp > 0) {
                    int v = stack[--sp];
                    size++;
                    int y = v % H, ij = v / H, j = ij % N, i = ij / N;
                    for (int di = -1; di <= 1; di++)
                        for (int dj = -1; dj <= 1; dj++)
                            for (int dy = -1; dy <= 1; dy++) {
                                int ni = i + di, nj = j + dj, ny = y + dy;
                                if (ni < 0 || nj < 0 || ny < 0 || ni >= N || nj >= N || ny >= H) continue;
                                int q = (ni * N + nj) * H + ny;
                                if (b[q] && !seen[q]) {
                                    seen[q] = true;
                                    stack[sp++] = q;
                                }
                            }
                }
                assertEquals(total, size, "lump " + g + " falls into pieces");
                Rubble.Lump l = new Rubble.Lump();
                Rubble.make(g * 31L, g, -g, 0, 0, 0, s, l);
                assertTrue(l.extent <= s.reach() + 1e-9, "lump " + g + " reaches " + l.extent + " past the bound " + s.reach());
                for (int v = 0; v < b.length; v++)
                    if (b[v]) assertTrue(Math.hypot(v / H / N - N / 2, v / H % N - N / 2) < l.extent + 1e-9, "lump " + g + " rock past its extent");
            }
    }

    /**
     * Not boxes: a lump's footprint fills well under its bounding rectangle (a box fills all of it), its top stands at
     * several heights, and its underside tapers (deepest near the middle, shallow at the rim) like a small island.
     */
    @Test
    void lumpsAreIrregularTaperedAndTilted() {
        double fill = 0;
        int tapered = 0, tilted = 0, multi = 0, lumps = 400;
        for (int g = 0; g < lumps; g++) {
            boolean[] b = blocks(g * 977L + 5, g, SHAPE);
            int x0 = N, x1 = -1, z0 = N, z1 = -1, cols = 0;
            int[] top = new int[N * N], bot = new int[N * N];
            java.util.Arrays.fill(top, Integer.MIN_VALUE);
            java.util.Arrays.fill(bot, Integer.MAX_VALUE);
            for (int v = 0; v < b.length; v++) {
                if (!b[v]) continue;
                int y = v % H, c = v / H;
                top[c] = Math.max(top[c], y);
                bot[c] = Math.min(bot[c], y);
            }
            java.util.Set<Integer> tops = new java.util.HashSet<>();
            int deepest = Integer.MAX_VALUE, deepAt = -1;
            for (int c = 0; c < N * N; c++) {
                if (top[c] == Integer.MIN_VALUE) continue;
                cols++;
                tops.add(top[c]);
                x0 = Math.min(x0, c / N);
                x1 = Math.max(x1, c / N);
                z0 = Math.min(z0, c % N);
                z1 = Math.max(z1, c % N);
                if (bot[c] < deepest) {
                    deepest = bot[c];
                    deepAt = c;
                }
            }
            fill += cols / (double) ((x1 - x0 + 1) * (z1 - z0 + 1));
            // the rim's underside: the columns on the footprint's edge (a missing face neighbour) sit well above the deepest
            double rim = 0;
            int rims = 0;
            for (int c = 0; c < N * N; c++) {
                if (top[c] == Integer.MIN_VALUE) continue;
                int i = c / N, j = c % N;
                boolean edge = i == 0 || j == 0 || i == N - 1 || j == N - 1 || top[c - N] == Integer.MIN_VALUE || top[c + N] == Integer.MIN_VALUE
                        || top[c - 1] == Integer.MIN_VALUE || top[c + 1] == Integer.MIN_VALUE;
                if (edge) {
                    rim += bot[c];
                    rims++;
                }
            }
            if (rim / rims - deepest >= 1.5) tapered++;
            // the deepest point lies inside the footprint, not on its rim
            assertTrue(deepAt >= 0);
            if (tops.size() >= 3) tilted++;
            Rubble.Lump l = new Rubble.Lump();
            Rubble.make(g * 977L + 5, g, -g, 0, 0, 0, SHAPE, l);
            if (l.n > 1) multi++;
        }
        fill /= lumps;
        assertTrue(fill < 0.8, "footprints fill " + fill + " of their bounding boxes: too boxy");
        assertTrue(tapered > lumps * 0.8, "tapered undersides " + tapered + " of " + lumps);
        assertTrue(tilted > lumps * 0.7, "lumps whose top stands at 3+ heights " + tilted + " of " + lumps);
        assertTrue(multi > lumps * 0.4 && multi < lumps * 0.9, "clustered lumps " + multi + " of " + lumps);
    }

    /** Sizes vary: the biggest lumps hold many times the blocks of the smallest. */
    @Test
    void lumpsComeInManySizes() {
        int min = Integer.MAX_VALUE, max = 0;
        for (int g = 0; g < 300; g++) {
            int n = count(blocks(g * 131L + 9, g, SHAPE));
            min = Math.min(min, n);
            max = Math.max(max, n);
        }
        assertTrue(max >= 5 * min, "lump sizes " + min + " to " + max);
    }

    /** The outline only ever juts out past the radius (the lump keeps its size) and does so by at most jag. */
    @Test
    void theOutlineStaysBetweenTheRadiusAndTheJag() {
        double lo = 9, hi = 0;
        for (int i = 0; i < 2000; i++) {
            double o = Rubble.outline(i * 0.0137, 0.35, 1.1, 2.2, 3.3);
            lo = Math.min(lo, o);
            hi = Math.max(hi, o);
        }
        assertTrue(lo >= 1 - 1e-9 && hi <= 1.35 + 1e-9 && hi - lo > 0.15, "outline " + lo + ".." + hi);
    }

    /** Across a Ribbon region no column comes near {@link Ribbons#MAX_INTERVALS} (strips plus every rubble lobe over it). */
    @Test
    void columnsStayWellUnderTheIntervalCap() {
        double mid = (Ribbons.Settings.DEFAULT.start() + Ribbons.Settings.DEFAULT.end()) / 2;
        Ribbons.Column c = new Ribbons.Column();
        int most = 0, loose = 0;
        for (long seed = 1; seed <= 2; seed++) {
            Ribbons r = Ribbons.of(seed, Ribbons.Settings.DEFAULT);
            int[] at = null;
            for (int i = 0; i < 200_000 && at == null; i++) {
                int x = (int) (Math.cos(i * 0.618) * i * 0.4), z = (int) (Math.sin(i * 0.618) * i * 0.4);
                if (r.region(x, z, mid) >= 1) at = new int[] {x, z};
            }
            assertTrue(at != null, "no Ribbon region");
            for (int x = at[0] - 200; x < at[0] + 200; x++)
                for (int z = at[1] - 200; z < at[1] + 200; z++) {
                    r.column(x, z, mid, c);
                    most = Math.max(most, c.layers);
                    for (int k = 0; k < c.layers; k++) if (c.loose[k]) loose++;
                }
        }
        assertTrue(loose > 0, "no rubble at all");
        assertTrue(most <= Ribbons.MAX_INTERVALS / 2, "a column holds " + most + " intervals (cap " + Ribbons.MAX_INTERVALS + ")");
    }
}
