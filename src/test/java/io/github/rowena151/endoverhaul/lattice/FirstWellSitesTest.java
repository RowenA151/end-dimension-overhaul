package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FirstWellSitesTest {
    private static FirstWellSites wells(long seed) {
        ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
        return new FirstWellSites(l, 256, 6, 0.55, 256, 29_000_000);
    }

    @Test
    void wellsStandInTheWastesInTheirRegionAtAChunksMiddle() {
        for (long seed : new long[] {1, 77, 20261214L, -42}) {
            FirstWellSites w = wells(seed);
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            int found = 0;
            for (int ri = -40; ri <= 40; ri++)
                for (int rj = -40; rj <= 40; rj++) {
                    var s = w.site(ri, rj);
                    if (s.isEmpty()) continue;
                    found++;
                    var x = s.get();
                    assertEquals(ri, Math.floorDiv(x.x(), 256));
                    assertEquals(rj, Math.floorDiv(x.z(), 256));
                    assertEquals(8, Math.floorMod(x.x(), 16));
                    assertEquals(8, Math.floorMod(x.z(), 16));
                    assertTrue(FirstWellSites.inWastes(l, x.x(), x.z(), 256), "a well inside or beside a domain: " + x);
                    assertTrue(w.siteInChunk(x.chunkX(), x.chunkZ()).isPresent());
                    assertTrue(w.siteInChunk(x.chunkX() + 1, x.chunkZ()).isEmpty());
                }
            assertTrue(found > 20, "only " + found + " wells near the origin (seed " + seed + ")");
        }
    }

    @Test
    void nearFindsWellsNearestFirstAndTheSameSeedAgrees() {
        FirstWellSites a = wells(9001), b = wells(9001);
        for (int ri = -5; ri <= 5; ri++)
            for (int rj = -5; rj <= 5; rj++) assertEquals(a.site(ri, rj), b.site(ri, rj));
        var n = a.near(3000, -2000, 6000);
        assertFalse(n.isEmpty());
        for (int k = 1; k < n.size(); k++) assertTrue(n.get(k - 1).distance(3000, -2000) <= n.get(k).distance(3000, -2000));
        var first = n.get(0);
        assertEquals(first, a.nearest(3000, -2000, 6000, 0).orElseThrow());
        assertNotEquals(first, a.nearest(first.x(), first.z(), 6000, 1).orElseThrow(), "ignoreWithin skips a well's own site");
        assertEquals(first.distance(3000, -2000), a.distanceToNearest(3000, -2000, 6000), 1e-9);
    }

    @Test
    void startersAreOneToThreeSpreadAroundTheWellAndTheFirstIsATotem() {
        FirstWellSites w = wells(5);
        var site = w.near(0, 0, 100000).get(0);
        int n = FirstWellSites.starterCount(5, site, 3);
        assertTrue(n >= 1 && n <= 3);
        var st = FirstWellSites.starters(5, site, n, 5, 9);
        assertEquals(n, st.size());
        assertEquals(FirstWellSites.TOTEM, st.get(0).kind());
        for (var s : st) {
            double r = Math.hypot(s.dx(), s.dz());
            assertTrue(r >= 4 && r <= 10, "starter at " + r);
            assertTrue(s.height() >= 2 && s.height() <= 3);
        }
        assertEquals(st, FirstWellSites.starters(5, site, n, 5, 9));
    }

    @Test
    void plotsAreDistinctColumnsInTheirRingAndSeeded() {
        var site = wells(5).near(0, 0, 100000).get(0);
        var plots = FirstWellSites.plots(5, site, 24, 3.5, 11);
        assertTrue(plots.size() >= 12, "only " + plots.size() + " plots");
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int[] p : plots) {
            double d = Math.hypot(p[0], p[1]);
            assertTrue(d >= 3 && d <= 11.5, "plot at " + d);
            assertTrue(seen.add(p[0] + "," + p[1]), "a plot twice");
        }
        var again = FirstWellSites.plots(5, site, 24, 3.5, 11);
        assertEquals(plots.size(), again.size());
        for (int i = 0; i < plots.size(); i++) assertArrayEquals(plots.get(i), again.get(i));
    }

    @Test
    void anArrivalCourtsWideSearchFindsAWellFromEverySatellite() {
        // The court's Wayfinder stone looks out to 12,288 (arrivalCourt.wellSearch): from (nearly) every satellite a well
        // lies in reach, though many have none within the Wayfinder's own 4,096.
        int sats = 0, nearMiss = 0, none = 0;
        for (long seed : new long[] {1L, 20261214L, -42L}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            FirstWellSites w = wells(seed);
            int e = l.settings().endScale();
            for (int i = -1; i <= 1; i++)
                for (int j = -1; j <= 1; j++)
                    for (Satellite s : l.cluster(i, j).satellites()) {
                        double x = s.x() * (double) e, z = s.z() * (double) e;
                        sats++;
                        if (w.near(x, z, 4096).isEmpty()) nearMiss++;
                        var found = w.nearestOutward(x, z, 4096, 12288);
                        if (found.isEmpty()) none++;
                        else {
                            assertTrue(found.get().distance(x, z) <= 12288);
                            assertEquals(w.near(x, z, 12288).get(0), found.get(), "not the nearest");
                        }
                    }
        }
        assertTrue(nearMiss > 0, "every satellite already had a well in 4096: the wide search is moot");
        assertTrue(none <= sats / 50, none + " of " + sats + " satellites find no well even in 12288");
        // A well within the first radius is found there without the wide search.
        FirstWellSites w = wells(77);
        var any = w.near(0, 0, 100000).get(0);
        assertEquals(any, w.nearestOutward(any.x() + 10, any.z(), 64, 128).orElseThrow());
        assertTrue(w.nearestOutward(any.x(), any.z(), 0, 0).isEmpty());
        assertEquals(any, w.nearestOutward(any.x() + 10, any.z(), 0, 128).orElseThrow());
    }
    // ---- ages (w5 ticket C) ----

    /** {border, common, old} counts over the standing sites of a 40 x 40 km box round the origin, default config. */
    private static int[] ageCensus(long seed) {
        ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
        FirstWellSites w = new FirstWellSites(l, 256, 6, 0.55, 256, 29_000_000);
        int[] n = new int[3];
        for (int ri = -78; ri < 78; ri++)
            for (int rj = -78; rj < 78; rj++) w.site(ri, rj).ifPresent(s -> n[w.age(s, FirstWellSites.Ages.DEFAULT).ordinal()]++);
        return n;
    }

    @Test
    void wellAgesSplitRoughlyTwelveFiftyThreeThirtyFive() {
        for (long seed : new long[] {20261214L, 1, 42}) {
            int[] n = ageCensus(seed);
            double all = n[0] + n[1] + n[2];
            double border = n[0] / all * 100, common = n[1] / all * 100, old = n[2] / all * 100;
            System.out.printf("seed %d: %d wells, border %.1f%%, common %.1f%%, old %.1f%%%n", seed, (int) all, border, common, old);
            assertTrue(all > 1000, "few wells: " + all);
            // The seeds differ in how much deep Wastes a 40 km box holds (old 30-40%): the mean is what was tuned.
            assertEquals(12, border, 4, "border share, seed " + seed);
            assertEquals(53, common, 6, "common share, seed " + seed);
            assertEquals(35, old, 6, "old share, seed " + seed);
        }
    }

    @Test
    void wellAgesAreDeterministicAndBorderNeverLiesDeep() {
        var a = FirstWellSites.Ages.DEFAULT;
        ClusterLattice l1 = new ClusterLattice(77, LatticeSettings.DEFAULT), l2 = new ClusterLattice(77, LatticeSettings.DEFAULT);
        FirstWellSites w = new FirstWellSites(l1, 256, 6, 0.55, 256, 29_000_000);
        double e = l1.settings().endScale();
        int seen = 0;
        for (int ri = -40; ri < 40; ri++)
            for (int rj = -40; rj < 40; rj++) {
                var s = w.site(ri, rj);
                if (s.isEmpty()) continue;
                seen++;
                var site = s.get();
                FirstWellSites.Age age = w.age(site, a);
                assertEquals(age, FirstWellSites.age(l2, site.x(), site.z(), a), "the same seed gives the same age");
                double past = l1.pastAnyEdge(site.x() / e, site.z() / e) * e;
                if (age == FirstWellSites.Age.BORDER) assertTrue(past < a.borderPast() + a.jitter() / 2, "a border well " + past + " past the edge");
                if (age == FirstWellSites.Age.OLD) assertTrue(past >= a.oldPast() - a.jitter() / 2, "an old well only " + past + " past the edge");
            }
        assertTrue(seen > 100);
        assertEquals(FirstWellSites.Age.BORDER, FirstWellSites.ageOf(0, a));
        assertEquals(FirstWellSites.Age.COMMON, FirstWellSites.ageOf(a.borderPast(), a));
        assertEquals(FirstWellSites.Age.OLD, FirstWellSites.ageOf(a.oldPast(), a));
    }
}
