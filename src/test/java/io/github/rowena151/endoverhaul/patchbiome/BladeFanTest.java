package io.github.rowena151.endoverhaul.patchbiome;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The shard fans and crystal clusters (Dec 22). */
class BladeFanTest {
    private static Set<List<Integer>> blocks(ShardCrown.Blade b, int[] tip) {
        Set<List<Integer>> out = new HashSet<>();
        BladeFan.draw(b, 0, 0, 0, 2, tip, (x, y, z) -> out.add(List.of(x, y, z)));
        return out;
    }

    @Test
    void theSameRollGrowsTheSameBlades() {
        assertEquals(BladeFan.row(7, 1, 4, 12, 3, 6, 0.4), BladeFan.row(7, 1, 4, 12, 3, 6, 0.4));
        assertEquals(BladeFan.cluster(7, 5, 14, 2, 5, 0.6), BladeFan.cluster(7, 5, 14, 2, 5, 0.6));
    }

    @Test
    void everyBladeIsOnePieceAndStaysInReach() {
        for (int i = 0; i < 300; i++) {
            List<ShardCrown.Blade> fan = i % 2 == 0 ? BladeFan.row(i, i * 0.37, 4, 14, 3, 6, 0.4) : BladeFan.cluster(i, 5, 16, 2, 5, 0.6);
            assertTrue(BladeFan.reach(fan) <= 16, "reach " + BladeFan.reach(fan));
            for (ShardCrown.Blade b : fan) {
                int[] tip = new int[2];
                Set<List<Integer>> all = blocks(b, tip);
                List<Integer> top = List.of(tip[0], 1 + b.height(), tip[1]);
                assertTrue(all.contains(top));
                var open = new java.util.ArrayDeque<>(List.of(top));
                Set<List<Integer>> seen = new HashSet<>(open);
                while (!open.isEmpty()) {
                    var p = open.pop();
                    int[][] d = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
                    for (int[] s : d) {
                        var q = List.of(p.get(0) + s[0], p.get(1) + s[1], p.get(2) + s[2]);
                        if (all.contains(q) && seen.add(q)) open.push(q);
                    }
                }
                assertEquals(all.size(), seen.size(), "a blade in pieces, roll " + i);
            }
        }
    }

    @Test
    void bladesPastTheRimAreLeftOut() {
        ShardCrown.Blade here = new ShardCrown.Blade(0, 0, 6, 0.2, 0, 1), past = new ShardCrown.Blade(4, 0, 6, 0.2, 0, 1);
        BladeFan.Put island = (x, y, z) -> x < 3 && y <= 10; // its rim at x 3
        assertTrue(BladeFan.grounded(here, 0, 10, 0, island));
        assertTrue(!BladeFan.grounded(past, 0, 10, 0, island));
        assertTrue(BladeFan.grounded(past, 0, 10, 0, (x, y, z) -> y <= 7), "a slope down is still ground");
    }
}
