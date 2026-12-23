package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The Hanging Waters: where they stand, that they join up, and that the void stays open round them. */
class HangingWatersTest {
    private static final HangingWaters.Settings S = HangingWaters.Settings.DEFAULT;
    private static final long[] SEEDS = {20261214L, -42L, 7L};

    private static HangingWaters.Probe free(double clear) {
        return new HangingWaters.Probe() {
            @Override public double clear(int x, int z) { return clear; }
            @Override public boolean open(int x, int z) { return true; }
        };
    }

    private static HangingWaters waters(long seed) {
        return new HangingWaters(seed, S, free(1e9));
    }

    /** Most of the deep stays open void, and every body keeps its bounds, with clear air between the levels. */
    @Test
    void theVoidStaysOpen() {
        for (long seed : SEEDS) {
            HangingWaters w = waters(seed);
            HangingWaters.Column c = new HangingWaters.Column();
            int n = 0, wet = 0, two = 0, falls = 0;
            for (int x = -3000; x < 3000; x += 11)
                for (int z = -3000; z < 3000; z += 11) {
                    n++;
                    w.column(x, z, c);
                    if (!c.wet()) continue;
                    wet++;
                    if (c.depth > 0) {
                        assertTrue(c.bottom >= S.bottomMin() && c.top > c.bottom && c.top <= w.ceiling(), "main body " + c.bottom + ".." + c.top);
                    }
                    if (c.upperDepth > 0) {
                        two++;
                        assertTrue(c.upperTop <= w.ceiling() && c.upperTop > c.upperBottom, "upper body " + c.upperBottom + ".." + c.upperTop);
                        if (c.depth > 0) assertTrue(c.upperBottom - c.top >= 3, "the levels touch: " + c.top + " and " + c.upperBottom);
                    }
                    if (c.falls()) falls++;
                }
            double share = wet / (double) n;
            assertTrue(share > 0.1 && share < 0.35, "seed " + seed + ": " + share + " of the deep is under water");
            assertTrue(two > 20 && falls > 5, "seed " + seed + ": " + two + " columns of upper water, " + falls + " of falls");
        }
    }

    /** Whatever the config asks for, no water stands over the height the fluid picker and the client look up to. */
    @Test
    void neverOverItsRoof() {
        HangingWaters.Settings s = new HangingWaters.Settings(true, 1, S.scale(), -20, 10, S.lakeShare(), S.lakeScale(), S.lakeDepth(), S.laneScale(), S.laneWidth(), S.laneDepth(), 1, 12, 0,
                S.upperWidth(), S.upperDepth(), S.fallCell(), 1, 1, S.reefs(), S.cairnCell(), S.bellCell(), S.bellChance(), S.bellRadius(), S.bottomMin(), S.seaLevel());
        HangingWaters w = new HangingWaters(7, s, free(1e9));
        HangingWaters.Column c = new HangingWaters.Column();
        int most = -99;
        for (int x = -2000; x < 2000; x += 9)
            for (int z = -2000; z < 2000; z += 9) {
                w.column(x, z, c);
                if (c.depth > 0) most = Math.max(most, c.top);
                if (c.upperDepth > 0) most = Math.max(most, c.upperTop);
            }
        assertEquals(HangingWaters.TOP_MAX, most);
        assertEquals(HangingWaters.TOP_MAX, w.ceiling());
    }

    /** The waters are lakes and lanes that join up, not puddles: the greatest body reaches far, and few columns lie in small ones. */
    @Test
    void theyJoinUp() {
        for (long seed : SEEDS) {
            HangingWaters w = waters(seed);
            HangingWaters.Column c = new HangingWaters.Column();
            int n = 600, step = 3;
            boolean[] wet = new boolean[n * n];
            int all = 0;
            for (int i = 0; i < n * n; i++) {
                w.column((i % n - n / 2) * step, (i / n - n / 2) * step, c);
                wet[i] = c.depth > 0;
                if (wet[i]) all++;
            }
            int small = 0, reach = 0;
            int[] stack = new int[n * n];
            for (int i = 0; i < n * n; i++) {
                if (!wet[i]) continue;
                int top = 0, size = 0, x0 = n, x1 = 0, z0 = n, z1 = 0;
                stack[top++] = i;
                wet[i] = false;
                while (top > 0) {
                    int at = stack[--top], x = at % n, z = at / n;
                    size++;
                    x0 = Math.min(x0, x);
                    x1 = Math.max(x1, x);
                    z0 = Math.min(z0, z);
                    z1 = Math.max(z1, z);
                    if (x > 0 && wet[at - 1]) { wet[at - 1] = false; stack[top++] = at - 1; }
                    if (x < n - 1 && wet[at + 1]) { wet[at + 1] = false; stack[top++] = at + 1; }
                    if (z > 0 && wet[at - n]) { wet[at - n] = false; stack[top++] = at - n; }
                    if (z < n - 1 && wet[at + n]) { wet[at + n] = false; stack[top++] = at + n; }
                }
                reach = Math.max(reach, Math.max(x1 - x0, z1 - z0) * step);
                if (size * step * step < 400) small += size;
            }
            assertTrue(reach > 250, "seed " + seed + ": the greatest body reaches only " + reach + " blocks");
            assertTrue(small < all * 0.06, "seed " + seed + ": " + small + " of " + all + " wet columns lie in puddles");
        }
    }

    /** Reefs hang inside the water, never at its faces; a cairn's reef is flat, deep, and has water all round. */
    @Test
    void reefsHangInTheWater() {
        HangingWaters w = waters(SEEDS[0]);
        HangingWaters.Column c = new HangingWaters.Column();
        int rock = 0, cairns = 0;
        for (int x = -900; x < 900; x += 5)
            for (int z = -900; z < 900; z += 5) {
                w.column(x, z, c);
                for (int y = -60; y < w.ceiling(); y++) {
                    if (!w.rock(c, x, y, z)) continue;
                    if (c.bell != null) continue;
                    rock++;
                    assertTrue(c.held(y) && y > c.bottom && y < c.top - 1, "a reef breaks the face at y " + y + " of " + c.bottom + ".." + c.top);
                }
            }
        assertTrue(rock > 200, "only " + rock + " reef blocks");
        for (int i = -12; i <= 12; i++)
            for (int j = -12; j <= 12; j++) {
                HangingWaters.Cairn k = w.cairn(i, j);
                if (k == null) continue;
                cairns++;
                for (int dx = -5; dx <= 5; dx++)
                    for (int dz = -5; dz <= 5; dz++) {
                        w.column(k.x() + dx, k.z() + dz, c);
                        assertTrue(w.rock(c, k.x() + dx, k.floor(), k.z() + dz), "no floor under the cairn at " + k);
                        assertFalse(w.rock(c, k.x() + dx, k.floor() + 1, k.z() + dz), "rock in the cairn at " + k);
                        assertTrue(c.held(k.floor() + 7), "no water over the cairn at " + k);
                    }
            }
        assertTrue(cairns > 10, "only " + cairns + " cairns in 625 cells");
    }

    /** A bell holds air over its own water, water lies all round and under it, its crown closes over the air, and its door is open. */
    @Test
    void bellsHoldAir() {
        for (long seed : SEEDS) {
            HangingWaters w = waters(seed);
            HangingWaters.Column c = new HangingWaters.Column(), n = new HangingWaters.Column();
            int bells = 0;
            for (int i = -20; i <= 20; i++)
                for (int j = -20; j <= 20; j++) {
                    HangingWaters.Bell b = w.bell(i, j);
                    if (b == null) continue;
                    bells++;
                    int air = 0, ledge = 0, reach = (int) b.r() + 4;
                    for (int dx = -reach; dx <= reach; dx++)
                        for (int dz = -reach; dz <= reach; dz++) {
                            int x = b.x() + dx, z = b.z() + dz;
                            w.column(x, z, c);
                            for (int y = c.airBottom; y < c.airTop; y++) {
                                air++;
                                assertFalse(c.held(y) || w.rock(c, x, y, z), "the air of " + b + " is filled at y " + y);
                                assertTrue(c.air(y + 1) || w.rock(c, x, y + 1, z), "no roof over the air of " + b + " at " + dx + " " + y + " " + dz);
                                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                                    w.column(x + d[0], z + d[1], n);
                                    assertTrue(n.air(y) || w.rock(n, x + d[0], y, z + d[1]), "a hole in the wall of " + b + " at " + dx + " " + y + " " + dz);
                                }
                            }
                            if (c.airTop - c.airBottom >= 2 && w.rock(c, x, c.airBottom - 1, z)) ledge++;
                        }
                    assertTrue(air > 40, "only " + air + " blocks of air in " + b);
                    assertTrue(ledge >= 6, "only " + ledge + " blocks to stand on in " + b);
                    w.column(b.x(), b.z(), c);
                    for (int y = c.bottom; y < b.air(); y++) assertTrue(c.held(y) && !w.rock(c, b.x(), y, b.z()), "no way up into " + b + " at y " + y);
                    // the door: water from the middle straight out through the wall
                    for (int k = 0; k <= b.r() + 1; k++) {
                        int x = b.x() + (int) Math.round(Math.cos(b.door()) * k), z = b.z() + (int) Math.round(Math.sin(b.door()) * k);
                        w.column(x, z, c);
                        assertTrue(c.held(b.air() - 2) && !w.rock(c, x, b.air() - 2, z), "the door of " + b + " is shut " + k + " blocks out");
                    }
                }
            assertTrue(bells > 15, "seed " + seed + ": only " + bells + " bells in 1681 cells");
        }
    }

    /** Nothing where something else needs the room; off is off; and the maths answers the same twice. */
    @Test
    void itKeepsClear() {
        HangingWaters none = new HangingWaters(7, S, free(0)), a = waters(7), b = waters(7);
        HangingWaters.Column c = new HangingWaters.Column(), d = new HangingWaters.Column();
        for (int x = -800; x < 800; x += 13)
            for (int z = -800; z < 800; z += 13) {
                none.column(x, z, c);
                assertFalse(c.wet());
                a.column(x, z, c);
                b.column(x, z, d);
                assertEquals(c.top + " " + c.bottom + " " + c.upperBottom + " " + c.fallTop, d.top + " " + d.bottom + " " + d.upperBottom + " " + d.fallTop);
            }
    }
}
