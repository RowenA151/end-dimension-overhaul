package io.github.rowena151.endoverhaul.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CityRuinTest {
    private static final long SEED = 20261214L;

    @Test
    void nothingChangesWithEveryShareZero() {
        for (int x = 0; x < 64; x += 3)
            for (int y = 60; y < 140; y += 5)
                for (int z = 0; z < 64; z += 3) assertEquals(CityRuin.Fate.KEEP, CityRuin.fate(SEED, 60, x, y, z, 0, 0, 0, 1));
    }

    @Test
    void fullCrumbleCrumblesAllThatStandsAndHolesComeInBlobs() {
        int gone = 0, alone = 0;
        for (int x = 0; x < 80; x++)
            for (int z = 0; z < 80; z++) {
                int y = 80;
                var f = CityRuin.fate(SEED, 60, x, y, z, 1, 0.07, 0, 1);
                assertTrue(f != CityRuin.Fate.KEEP);
                if (f != CityRuin.Fate.GONE) continue;
                gone++;
                int near = 0;
                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                    if (CityRuin.fate(SEED, 60, x + d[0], y, z + d[1], 1, 0.07, 0, 1) == CityRuin.Fate.GONE) near++;
                if (near == 0) alone++;
            }
        assertTrue(gone > 100, "too few holes: " + gone);
        assertTrue(alone < gone / 5, alone + " of " + gone + " holes stand alone: they should come in blobs");
    }

    @Test
    void collapseNeedsABaseAndAShareAndSparesShelteredQuarters() {
        assertFalse(CityRuin.collapsed(SEED, CityRuin.NO_BASE, 0, 300, 0, 1));
        assertFalse(CityRuin.collapsed(SEED, 60, 0, 300, 0, 0));
        int sheltered = 0, ruined = 0;
        for (int x = -2000; x < 2000; x += 37)
            for (int z = -2000; z < 2000; z += 37) {
                double d = CityRuin.district(SEED, x, z);
                assertTrue(d >= 0 && d <= 1);
                if (d < 0.2) {
                    sheltered++;
                    assertFalse(CityRuin.collapsed(SEED, 60, x, 200, z, 1), "a sheltered quarter lost its tower at " + x + " " + z);
                } else if (d > 0.95) {
                    ruined++;
                    assertTrue(CityRuin.collapsed(SEED, 60, x, 60 + 60, z, 1), "a ruined quarter kept a tower 60 up at " + x + " " + z);
                }
            }
        assertTrue(sheltered > 50 && ruined > 50, sheltered + " sheltered, " + ruined + " ruined samples");
    }
}
