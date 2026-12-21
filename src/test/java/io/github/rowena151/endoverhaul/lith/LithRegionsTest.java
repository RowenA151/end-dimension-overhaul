package io.github.rowena151.endoverhaul.lith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LithRegionsTest {
    /** About richShare of regions are rich, the same ones every time, and a rich region lifts the cap and narrows the gap. */
    @Test
    void aSeededShareOfRegionsIsRich() {
        int rich = 0, n = 0;
        for (int cx = -40; cx < 40; cx++)
            for (int cz = -40; cz < 40; cz++, n++) {
                boolean r = LithRegions.rich(7L, cx, cz, 0.25);
                assertEquals(r, LithRegions.rich(7L, cx, cz, 0.25));
                if (r) {
                    rich++;
                    assertEquals(12, LithRegions.cap(7L, cx * 512 + 5, cz * 512 + 5, 512, 4, 0.25, 12));
                    assertEquals(12, LithRegions.minGap(7L, cx * 512 + 5, cz * 512 + 5, 512, 24, 0.25, 12));
                } else {
                    assertEquals(4, LithRegions.cap(7L, cx * 512 + 5, cz * 512 + 5, 512, 4, 0.25, 12));
                    assertEquals(24, LithRegions.minGap(7L, cx * 512 + 5, cz * 512 + 5, 512, 24, 0.25, 12));
                }
            }
        double share = rich / (double) n;
        assertTrue(share > 0.22 && share < 0.28, "rich share " + share);
        assertTrue(!LithRegions.rich(7L, 3, 3, 0) && LithRegions.rich(7L, 3, 3, 1));
    }
}
