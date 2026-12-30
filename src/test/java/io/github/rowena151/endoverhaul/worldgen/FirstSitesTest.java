package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import org.junit.jupiter.api.Test;

/**
 * The First's sites for the biome layer ({@link FirstSites}): the wells of {@code FirstWellSites} less those the well set's
 * exclusion zone keeps off (an End City placement within 3 chunks), each ringed by a First Margin.
 */
class FirstSitesTest {
    /** The End City placement chunk of region (i, j) (our end_cities.json: spacing 28, separation 15, triangular). */
    private static int[] city(long seed, int i, int j) {
        WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
        r.setLargeFeatureWithSalt(seed, i, j, 10387313);
        int a = (r.nextInt(13) + r.nextInt(13)) / 2, b = (r.nextInt(13) + r.nextInt(13)) / 2;
        return new int[] {i * 28 + a, j * 28 + b};
    }

    @Test
    void theExclusionZoneIsThreeChunksRoundEveryCity() {
        long seed = 20261214L;
        for (int i = -4; i <= 4; i++)
            for (int j = -4; j <= 4; j++) {
                int[] c = city(seed, i, j);
                for (int dx = -3; dx <= 3; dx++)
                    for (int dz = -3; dz <= 3; dz++) assertTrue(FirstSites.nearEndCity(seed, c[0] + dx, c[1] + dz));
                // just outside the zone: free (another city is at least 16 chunks off, so never within 3 of these)
                assertFalse(FirstSites.nearEndCity(seed, c[0] + 4, c[1]));
                assertFalse(FirstSites.nearEndCity(seed, c[0] - 4, c[1] - 4));
                assertFalse(FirstSites.nearEndCity(seed, c[0], c[1] + 4));
            }
        int free = 0;
        for (int x = 0; x < 200; x++) if (!FirstSites.nearEndCity(seed, x * 3, x * 5)) free++;
        assertTrue(free > 50 && free < 200, free + " of 200 chunks free of cities");
    }

    @Test
    void everyStandingWellHasItsMarginAndNoOtherDoes() {
        var l = new io.github.rowena151.endoverhaul.lattice.ClusterLattice(20261214L, io.github.rowena151.endoverhaul.lattice.LatticeSettings.DEFAULT);
        var rules = io.github.rowena151.endoverhaul.lattice.EndZones.Rules.DEFAULT;
        var wells = FirstSites.wells(l);
        int standing = 0, kept = 0;
        for (int i = 0; i <= 150; i += 2)
            for (int j = 0; j <= 150; j += 2) {
                var s = wells.site(i, j);
                if (s.isEmpty()) continue;
                boolean stands = FirstSites.stands(l.seed(), s.get());
                assertEquals(stands, FirstSites.standing(l, i, j).isPresent());
                var zone = io.github.rowena151.endoverhaul.lattice.EndZones.zone(l, s.get().x() + 0.5, s.get().z() + 0.5, rules, FirstSites.of(l));
                if (stands) {
                    standing++;
                    assertEquals(io.github.rowena151.endoverhaul.lattice.EndZones.Zone.MARGIN, zone, "well " + s.get());
                    assertEquals(0, FirstSites.nearest(l, s.get().x(), s.get().z(), 10), 1e-9);
                } else {
                    kept++;
                    assertTrue(FirstSites.nearest(l, s.get().x(), s.get().z(), 1) > 1, "a kept-off site still counts at " + s.get());
                }
            }
        assertTrue(standing > 10, standing + " standing wells");
        assertTrue(kept > 0, "no site kept off by an End City in the sample");
    }
}
