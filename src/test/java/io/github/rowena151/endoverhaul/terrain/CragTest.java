package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class CragTest {
    private static Crag make(SplittableRandom r) {
        double a = r.nextDouble() * Math.PI * 2;
        return new Crag(r.nextDouble(), r.nextDouble(), 3.5 + r.nextDouble() * 3.5, Math.cos(a), Math.sin(a), 0.25 + r.nextDouble() * 0.4,
                Crag.Kind.values()[r.nextInt(3)], r.nextLong());
    }

    /** Nearly all of it hangs together with its sunk foot, and nothing reaches past what it says. */
    @Test
    void liesOnTheGroundWithinItsReach() {
        SplittableRandom r = new SplittableRandom(11);
        for (int i = 0; i < 150; i++) {
            Crag c = make(r);
            int n = c.reach() + 4;
            Set<Long> all = new HashSet<>(), seen = new HashSet<>();
            ArrayDeque<int[]> open = new ArrayDeque<>();
            for (int x = -n; x <= n; x++)
                for (int z = -n; z <= n; z++) {
                    boolean out = Math.abs(x + 0.5 - c.x()) > c.reach() || Math.abs(z + 0.5 - c.z()) > c.reach();
                    if (out) assertEquals(0, c.shift(x, z), "ground moved past the reach of " + c);
                    for (int y = -Crag.SUNK; y < 24; y++) {
                        if (c.at(x, y, z) == Crag.Part.NONE) continue;
                        assertTrue(!out, "a block past the reach of " + c);
                        all.add(key(x, y, z));
                        if (y <= 0 && seen.add(key(x, y, z))) open.add(new int[] {x, y, z});
                    }
                }
            while (!open.isEmpty()) {
                int[] p = open.poll();
                for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                    long k = key(p[0] + d[0], p[1] + d[1], p[2] + d[2]);
                    if (all.contains(k) && seen.add(k)) open.add(new int[] {p[0] + d[0], p[1] + d[1], p[2] + d[2]});
                }
            }
            assertEquals(all.size(), seen.size(), "blocks of " + c + " hang in the air");
        }
    }

    private static long key(int x, int y, int z) {
        return (x + 512L) << 40 | (y + 512L) << 20 | z + 512L;
    }
}
