package io.github.rowena151.endoverhaul.ground;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WornCrestsTest {
    /** Worn crests are a small share of the tops (about 5-10%), in lines rather than specks. */
    @Test
    void crestsAreASmallShareInLines() {
        int worn = 0, n = 0, joined = 0;
        for (int x = -2000; x < 2000; x += 3)
            for (int z = -2000; z < 2000; z += 3) {
                n++;
                if (!WornCrests.worn(9L, x, z, 48, 0.08, 0.5)) continue;
                worn++;
                if (WornCrests.worn(9L, x + 1, z, 48, 0.08, 0.5) || WornCrests.worn(9L, x, z + 1, 48, 0.08, 0.5)) joined++;
            }
        double share = worn / (double) n;
        System.out.println("worn crest share " + share + ", joined " + joined / (double) worn);
        assertTrue(share > 0.03 && share < 0.12, "worn share " + share);
        assertTrue(joined > 0.7 * worn, "worn crests are specks");
    }
}
