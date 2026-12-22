package io.github.rowena151.endoverhaul.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ArenaGroundTest {
    private static ArenaGround.Lay lay(long seed, double bearing) {
        int gx = (int) Math.round(Math.cos(bearing) * 10), gz = (int) Math.round(Math.sin(bearing) * 10);
        double len = Math.hypot(gx, gz);
        return new ArenaGround.Lay(-gx / len, -gz / len, (int) Math.round(-gx / len * 4), (int) Math.round(-gz / len * 4), gx, gz, 3, s -> new Random(seed * 31 + s * 7919L).nextDouble());
    }

    /** Every look's floor is its own, level where it must be, and walkable from the core to its every column and back. */
    @Test
    void everyFloorIsItsOwnAndCanBeWalked() {
        for (int k = 0; k < 12; k++) {
            ArenaGround.Lay l = lay(k, k * 0.57);
            Set<String> seen = new HashSet<>();
            for (ArenaStyle style : ArenaStyle.values()) {
                int[][] h = new int[31][31];
                StringBuilder all = new StringBuilder();
                int moved = 0, floor = 0;
                for (int x = -15; x <= 15; x++)
                    for (int z = -15; z <= 15; z++) {
                        h[x + 15][z + 15] = ArenaGround.at(style, x, z, l);
                        all.append(h[x + 15][z + 15]).append(',');
                        double d = Math.hypot(x, z);
                        if (d <= 9) {
                            floor++;
                            if (h[x + 15][z + 15] != 0) moved++;
                        }
                    }
                assertTrue(seen.add(all.toString()), style + " lies just as another does");
                assertTrue(moved > floor * 0.15, style + " is all but flat: " + moved + " of " + floor);
                assertEquals(0, h[15][15], style + " moves the core");
                assertEquals(0, h[15 + l.vx()][15 + l.vz()], style + " moves the vault");
                assertEquals(0, h[15 + l.gx()][15 + l.gz()], style + " moves the way in");
                // out from the core a step at a time, and only over steps that can be climbed back
                boolean[][] been = new boolean[31][31];
                java.util.ArrayDeque<int[]> next = new java.util.ArrayDeque<>();
                next.add(new int[] {15, 15});
                been[15][15] = true;
                while (!next.isEmpty()) {
                    int[] q = next.poll();
                    for (int[] s : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        int x = q[0] + s[0], z = q[1] + s[1];
                        if (x < 0 || z < 0 || x > 30 || z > 30 || been[x][z] || Math.abs(h[x][z] - h[q[0]][q[1]]) > 1) continue;
                        been[x][z] = true;
                        next.add(new int[] {x, z});
                    }
                }
                int steep = 0;
                for (int x = 0; x < 30; x++)
                    for (int z = 0; z < 30; z++) if (Math.hypot(x - 15, z - 15) <= 10) steep = Math.max(steep, Math.max(Math.abs(h[x][z] - h[x + 1][z]), Math.abs(h[x][z] - h[x][z + 1])));
                assertTrue(steep <= (style == ArenaStyle.LANTERN_CRYPT ? 2 : 1), style + " has a wall " + steep + " high");
                int lost = 0;
                for (int x = 0; x < 31; x++) for (int z = 0; z < 31; z++) if (!been[x][z] && Math.hypot(x - 15, z - 15) <= 10) lost++;
                assertEquals(0, lost, style + " has places nobody can walk out of (bearing " + k + ")");
            }
        }
    }
}
