package io.github.rowena151.endoverhaul.chorus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ClutchBedTest {
    private static final int TRAIL = 13;

    @Test
    void oneBodyLayInItFromTheNestToTheEndOfTheTrail() {
        for (int hand : new int[] {1, -1})
            for (int i = 0; i < 32; i++) {
                double way = i * Math.PI / 16;
                int reach = ClutchBed.reach(TRAIL);
                Set<Long> trough = new HashSet<>();
                double far = 0;
                for (int x = -reach - 3; x <= reach + 3; x++)
                    for (int z = -reach - 3; z <= reach + 3; z++) {
                        ClutchBed.Part p = ClutchBed.at(x, z, way, hand, TRAIL);
                        if (p == ClutchBed.Part.NONE) continue;
                        assertTrue(x * x + z * z > 13, "the bed runs under the nest at " + x + ", " + z);
                        assertTrue(Math.abs(x) <= reach && Math.abs(z) <= reach, "past its reach at " + x + ", " + z);
                        if (p != ClutchBed.Part.TROUGH) continue;
                        trough.add(key(x, z));
                        far = Math.max(far, Math.hypot(x, z));
                    }
                assertTrue(far > TRAIL, "no trail: " + far);
                assertEquals(trough.size(), joined(trough), "the trough is broken at way " + way + ", hand " + hand);
            }
    }

    @Test
    void withoutATrailOnlyTheCoilIsLeft() {
        for (int x = -20; x <= 20; x++)
            for (int z = -20; z <= 20; z++)
                if (ClutchBed.at(x, z, 0.7, 1, 0) != ClutchBed.Part.NONE) assertTrue(Math.hypot(x, z) <= ClutchBed.INNER + ClutchBed.TURN + ClutchBed.BANK);
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    private static int joined(Set<Long> all) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<Long> next = new ArrayDeque<>();
        next.add(all.iterator().next());
        seen.add(next.peek());
        while (!next.isEmpty()) {
            long k = next.poll();
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    long to = key((int) (k >> 32) + dx, (int) k + dz);
                    if (all.contains(to) && seen.add(to)) next.add(to);
                }
        }
        return seen.size();
    }
}
