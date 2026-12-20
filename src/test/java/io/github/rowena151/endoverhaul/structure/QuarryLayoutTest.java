package io.github.rowena151.endoverhaul.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class QuarryLayoutTest {
    private static QuarryLayout plan(long seed) {
        return new QuarryLayout(seed, 10, 2, 3, 3);
    }

    @Test
    void thePitIsTerracedNotABox() {
        for (long seed = 0; seed < 200; seed++) {
            QuarryLayout l = plan(seed);
            assertTrue(l.tiers >= 2 && l.tiers <= 3, "tiers " + l.tiers);
            assertEquals(l.tiers * 3, l.maxDepth);
            int[] count = new int[l.maxDepth + 1];
            for (int x = -l.span(); x <= l.span(); x++)
                for (int z = -l.span(); z <= l.span(); z++) {
                    int d = l.depth(x, z);
                    assertTrue(d >= 0 && d <= l.maxDepth, "depth " + d);
                    if (Math.abs(x) > l.radius + 1 || Math.abs(z) > l.radius + 1) assertEquals(0, d, "cut outside the footprint at " + x + "," + z);
                    if (!l.stair(x, z)) count[d]++;
                }
            // every terrace is there, each a real ledge (more than a ragged line of columns), and the floor is wide
            for (int t = 1; t <= l.tiers; t++) assertTrue(count[t * 3] >= 12, "seed " + seed + ": terrace " + t + " has " + count[t * 3] + " columns");
            assertTrue(count[l.maxDepth] >= 25, "seed " + seed + ": the floor is " + count[l.maxDepth] + " columns");
        }
    }

    @Test
    void theStairRunsFromTheRimToTheFloorABlockAStep() {
        for (long seed = 0; seed < 200; seed++) {
            QuarryLayout l = plan(seed);
            int[] o = QuarryLayout.DIRS[l.dir];
            int px = -o[1], pz = o[0];
            for (int lat = 0; lat <= 1; lat++) {
                int last = 0;
                boolean reached = false;
                for (int u = l.span(); u >= -l.span(); u--) {
                    int d = l.depth(o[0] * u + px * lat, o[1] * u + pz * lat);
                    if (d == 0 && last == 0) continue;
                    assertTrue(d - last <= 1, "seed " + seed + ": the stair drops " + (d - last) + " at u=" + u);
                    last = d;
                    if (d == l.maxDepth) reached = true;
                }
                assertTrue(reached, "seed " + seed + ": the stair never reaches the floor");
            }
        }
    }

    @Test
    void theVaultSitsInTheBottomFaceFacingTheFloor() {
        for (long seed = 0; seed < 200; seed++) {
            QuarryLayout l = plan(seed);
            int[] o = QuarryLayout.DIRS[l.dir];
            QuarryLayout.Spot v = l.vault();
            assertTrue(l.depth(v.x(), v.z()) < l.maxDepth, "seed " + seed + ": the vault's column is open");
            assertEquals(l.maxDepth, l.depth(v.x() + o[0], v.z() + o[1]), "seed " + seed + ": nothing to stand on before the vault");
            assertTrue(!l.stair(v.x(), v.z()), "the vault is on the stair");
            QuarryLayout.Spot post = l.liftPost();
            assertEquals(0, l.depth(post.x(), post.z()), "seed " + seed + ": the lift post stands in the pit");
            List<QuarryLayout.Spot> stacks = l.spots(5, 1, List.of(post));
            for (QuarryLayout.Spot s : stacks) assertTrue(!l.stair(s.x(), s.z()) && l.depth(s.x(), s.z()) < l.maxDepth, "a stack on the stair or floor");
        }
    }

    @Test
    void thePlanIsAPureFunctionOfItsSeed() {
        QuarryLayout a = plan(42), b = plan(42);
        for (int x = -a.span(); x <= a.span(); x++)
            for (int z = -a.span(); z <= a.span(); z++) assertEquals(a.depth(x, z), b.depth(x, z));
        assertEquals(a.dir, b.dir);
    }
}
