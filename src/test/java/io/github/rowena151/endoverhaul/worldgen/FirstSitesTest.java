package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import org.junit.jupiter.api.Test;

/** The First village's exclusion zone as {@link FirstSites} applies it: no site within 3 chunks of an End City placement. */
class FirstSitesTest {
    /** Vanilla's End City placement chunk of region (i, j) (end_cities.json: spacing 20, separation 11, triangular). */
    private static int[] city(long seed, int i, int j) {
        WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
        r.setLargeFeatureWithSalt(seed, i, j, 10387313);
        int a = (r.nextInt(9) + r.nextInt(9)) / 2, b = (r.nextInt(9) + r.nextInt(9)) / 2;
        return new int[] {i * 20 + a, j * 20 + b};
    }

    @Test
    void theExclusionZoneIsThreeChunksRoundEveryCity() {
        long seed = 20261214L;
        for (int i = -4; i <= 4; i++)
            for (int j = -4; j <= 4; j++) {
                int[] c = city(seed, i, j);
                for (int dx = -3; dx <= 3; dx++)
                    for (int dz = -3; dz <= 3; dz++) assertTrue(FirstSites.nearEndCity(seed, c[0] + dx, c[1] + dz));
                // just outside the zone: free (another city is at least 12 chunks off, so never within 3 of these)
                assertFalse(FirstSites.nearEndCity(seed, c[0] + 4, c[1]));
                assertFalse(FirstSites.nearEndCity(seed, c[0] - 4, c[1] - 4));
                assertFalse(FirstSites.nearEndCity(seed, c[0], c[1] + 4));
            }
        int free = 0;
        for (int x = 0; x < 200; x++) if (!FirstSites.nearEndCity(seed, x * 3, x * 5)) free++;
        assertTrue(free > 50 && free < 200, free + " of 200 chunks free of cities");
    }
}
