package io.github.rowena151.endoverhaul.under;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CaveShapesTest {
    private static Set<List<Integer>> limb(int chunks) {
        Set<List<Integer>> out = new HashSet<>();
        for (int cx = -chunks; cx <= chunks; cx++)
            for (int cz = -chunks; cz <= chunks; cz++)
                CaveShapes.limb(new double[] {-9, 10, 3}, new double[] {2, 22, 4}, new double[] {19, 20, 12}, t -> 1.6 - 1.4 * t, cx * 16, cz * 16,
                        (x, y, z, t, d) -> out.add(List.of(x, y, z)));
        return out;
    }

    /** Blocks reached from the first by stepping to any of the 26 round each. */
    private static int joined(Set<List<Integer>> blocks) {
        Set<List<Integer>> left = new HashSet<>(blocks);
        var queue = new java.util.ArrayDeque<List<Integer>>();
        var first = blocks.iterator().next();
        queue.add(first);
        left.remove(first);
        int n = 0;
        while (!queue.isEmpty()) {
            var b = queue.poll();
            n++;
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        var q = List.of(b.get(0) + dx, b.get(1) + dy, b.get(2) + dz);
                        if (left.remove(q)) queue.add(q);
                    }
        }
        return n;
    }

    @Test
    void aLimbIsWholeAcrossChunks() {
        var all = limb(3);
        assertEquals(all.size(), joined(all), "a limb is in pieces");
        assertTrue(all.contains(List.of(-9, 10, 3)) && all.contains(List.of(19, 20, 12)), "a limb misses an end");
        for (var b : limb(0)) assertTrue(b.get(0) >= 0 && b.get(0) < 16 && b.get(2) >= 0 && b.get(2) < 16, "a limb writes outside its chunk: " + b);
    }

    @Test
    void aLeaningCrystalIsWholeAndComesToAPoint() {
        for (double lean : new double[] {0, 0.5, 1.0}) {
            var c = new CaveShapes.Crystal(3.5, 0, 9.5, Math.sin(lean), Math.cos(lean), 0, 16, 1.7, 0.3);
            Set<List<Integer>> all = new HashSet<>();
            int[] low = {0}, high = {0};
            for (int cx = -2; cx <= 2; cx++)
                for (int cz = -2; cz <= 2; cz++)
                    c.visit(0, cx * 16, cz * 16, (x, y, z, t, d) -> {
                        assertTrue(d <= 0, "skin visited with none asked for");
                        all.add(List.of(x, y, z));
                        if (t < 0.2) low[0]++;
                        if (t > 0.8) high[0]++;
                    });
            assertEquals(all.size(), joined(all), "a crystal leaning " + lean + " is in pieces");
            assertTrue(high[0] * 2 < low[0], "a crystal leaning " + lean + " has no point: " + low[0] + " at its foot, " + high[0] + " at its end");
        }
    }

    /** Seed 4's hollow at 2248 2884 (Dec 22): a slim crystal's middle ran through a block corner that was left air. */
    @Test
    void aSlimCrystalHoldsItsWholeMiddleLine() {
        var c = new CaveShapes.Crystal(2.51, 20.5, 10.21, 0.30998, 0.9497, -0.04447, 9.58, 0.775, 1.7493);
        Set<List<Integer>> all = new HashSet<>();
        for (int cx = -1; cx <= 1; cx++)
            for (int cz = -1; cz <= 1; cz++) c.visit(0, cx * 16, cz * 16, (x, y, z, t, d) -> all.add(List.of(x, y, z)));
        for (double s = 0; s <= c.length(); s += 0.05) {
            var at = List.of((int) Math.floor(c.x() + c.ux() * s), (int) Math.floor(c.y() + c.uy() * s), (int) Math.floor(c.z() + c.uz() * s));
            assertTrue(all.contains(at), "no crystal at its middle line, " + at);
        }
    }

    @Test
    void aConeNarrowsToItsTip() {
        int last = Integer.MAX_VALUE;
        for (double d = 0; d < 3; d += 0.5) {
            int h = CaveShapes.cone(d, 2.4, 8);
            assertTrue(h <= last);
            last = h;
        }
        assertEquals(8, CaveShapes.cone(0, 2.4, 8));
        assertEquals(0, CaveShapes.cone(2.4, 2.4, 8));
        assertTrue(CaveShapes.pillar(2, 0.5) < CaveShapes.pillar(2, 0) && CaveShapes.pillar(2, 0.5) < CaveShapes.pillar(2, 1));
    }
}
