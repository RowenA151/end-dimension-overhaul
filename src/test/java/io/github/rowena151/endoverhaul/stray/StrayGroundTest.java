package io.github.rowena151.endoverhaul.stray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayDeque;
import org.junit.jupiter.api.Test;

class StrayGroundTest {
    /** At every size and setting: level where it must be, a step at a time, and every column walkable from the core and back. */
    @Test
    void everyHallsFloorIsItsOwnAndCanBeWalked() {
        for (int r : new int[] {8, 12, 16, 20})
            for (int most = 0; most <= 3; most++)
                for (long seed = 0; seed < 25; seed++)
                    for (StrayGround.Lie lie : StrayGround.Lie.values()) check(lie, r, most, seed);
    }

    private static void check(StrayGround.Lie lie, int r, int most, long seed) {
        String what = lie + " of radius " + r + " at " + most + ", seed " + seed;
        int n = 2 * r + 1, moved = 0, floor = 0;
        int[][] h = new int[n][n];
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                h[x + r][z + r] = StrayGround.at(lie, x, z, r, most, seed);
                assertTrue(Math.abs(h[x + r][z + r]) <= most, what);
                if (Math.hypot(x, z) > r * 0.75) continue;
                floor++;
                if (h[x + r][z + r] != 0) moved++;
            }
        if (most == 0) assertEquals(0, moved, what);
        else if (r >= 12) assertTrue(moved > floor * 0.2, what + " is all but flat: " + moved + " of " + floor);
        StrayLayout.Plan p = StrayLayout.plan(seed, new StrayLayout.Shape(r, 3, 1, 1));
        StrayLayout.Room a = p.rooms().get(p.arena());
        int[] v = p.vault(p.arena());
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) {
                assertEquals(0, h[r + x][r + z], what + " moves the core");
                assertEquals(0, h[r + v[0] - a.x() + x][r + v[2] - a.z() + z], what + " moves the vault");
            }
        for (int z = -r; z <= 0; z++) assertEquals(0, h[r][r + z], what + " moves the way in");
        for (StrayLayout.Door d : p.doors()) if (d.room() == p.arena())
            for (int side = -1; side <= 1; side++)
                for (int out = 0; out <= 2; out++) assertEquals(0, h[r + d.x() - a.x() + d.fx() * out + d.fz() * side][r + d.z() - a.z() + d.fz() * out + d.fx() * side], what + " moves a door's ground");
        for (int i = 0; i < 8; i++) {
            double t = (i + 0.5) * Math.PI / 4, d = r - 2.2;
            assertEquals(0, h[r + (int) Math.round(Math.cos(t) * d)][r + (int) Math.round(Math.sin(t) * d)], what + " moves a pillar's foot");
        }
        boolean[][] been = new boolean[n][n];
        ArrayDeque<int[]> next = new ArrayDeque<>();
        next.add(new int[] {r, r});
        been[r][r] = true;
        while (!next.isEmpty()) {
            int[] q = next.poll();
            for (int[] s : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = q[0] + s[0], z = q[1] + s[1];
                if (x < 0 || z < 0 || x >= n || z >= n) continue;
                assertTrue(Math.abs(h[x][z] - h[q[0]][q[1]]) <= 1, what + " has a wall at " + (x - r) + " " + (z - r));
                if (been[x][z]) continue;
                been[x][z] = true;
                next.add(new int[] {x, z});
            }
        }
    }

    /** Tears one deep stand only where every column beside them is higher or the same pool: nothing to run into. */
    @Test
    void tearsStandStillInTheirBasins() {
        int pools = 0;
        for (int r = 8; r <= 20; r++)
            for (long seed = 0; seed < 60; seed++) {
                int n = 2 * r + 7;
                int[][] lies = new int[n][n];
                for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) lies[i][j] = StrayGround.at(StrayGround.Lie.BASINS, i - r - 3, j - r - 3, r, 3, seed);
                boolean[][] wet = StrayDressing.basins(lies);
                for (int i = 1; i < n - 1; i++)
                    for (int j = 1; j < n - 1; j++) {
                        if (!wet[i][j]) continue;
                        pools++;
                        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                            org.junit.jupiter.api.Assertions.assertTrue(wet[i + d[0]][j + d[1]] && lies[i + d[0]][j + d[1]] == lies[i][j] || lies[i + d[0]][j + d[1]] > lies[i][j], "r " + r + " seed " + seed);
                    }
            }
        org.junit.jupiter.api.Assertions.assertTrue(pools > 1000);
    }
}
