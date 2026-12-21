package io.github.rowena151.endoverhaul.patchbiome;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ShardCrownTest {
    /** The tallest blade is first, within the cap; the rest are shorter; the crown stays inside a feature's reach. */
    @Test
    void bladesKeepUnderTheCapAndInReach() {
        for (int i = 0; i < 400; i++) {
            List<ShardCrown.Blade> b = ShardCrown.blades(11L, i * 37, -i * 53, 15, 18, 3, 5, 0.5);
            assertEquals(b, ShardCrown.blades(11L, i * 37, -i * 53, 15, 18, 3, 5, 0.5));
            int tall = b.get(0).height();
            assertTrue(tall >= 15 && tall <= 18, "tallest " + tall);
            assertTrue(b.size() >= 4 && b.size() <= 6, "blades " + b.size());
            for (int k = 1; k < b.size(); k++) assertTrue(b.get(k).height() < tall, "an outer blade reaches the tallest");
            assertTrue(ShardCrown.reach(b) <= 15, "reach " + ShardCrown.reach(b));
            assertTrue(b.get(0).halfWidth(tall) < 0.5 && b.get(0).halfWidth(0) > 1.8);
        }
    }

    /** One chunk per square at most, and about crownChance of squares raise one. */
    @Test
    void oneChosenChunkPerSquare() {
        int squares = 0, crowns = 0;
        for (int gx = -20; gx < 20; gx++)
            for (int gz = -20; gz < 20; gz++) {
                squares++;
                int n = 0;
                for (int a = 0; a < 6; a++)
                    for (int c = 0; c < 6; c++) if (ShardCrown.chosen(5L, gx * 6 + a, gz * 6 + c, 96, 0.6)) n++;
                assertTrue(n <= 1);
                crowns += n;
            }
        double share = crowns / (double) squares;
        assertTrue(share > 0.5 && share < 0.7, "share " + share);
    }
}
