package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class YoungSitesTest {
    private static final YoungSites.Rules RULES = new YoungSites.Rules(50, 0.95, 1.2, 1.05, 24);
    private static final YoungSites.Circle PARENT = new YoungSites.Circle(0, 0, 150);

    @Test
    void youngSettleAtTheRimAwayFromOtherDragons() {
        // a big domain to the east: the young go west
        List<YoungSites.Circle> others = List.of(new YoungSites.Circle(1000, 0, 700));
        var sites = YoungSites.pick(PARENT, others, 2, RULES, 42L, (x, z) -> true);
        assertEquals(2, sites.size());
        for (double[] s : sites) {
            double d = Math.hypot(s[0], s[1]);
            assertTrue(d >= 150 * 0.95 - 1e-6 && d <= 150 * 1.2 + 1e-6, "not at the rim: " + d);
            assertTrue(s[0] < 0, "not on the side away from the other dragon: " + s[0]);
        }
    }

    @Test
    void aYoungDomainNeverOverlapsAnotherDragonsOrEachOther() {
        List<YoungSites.Circle> others = List.of(new YoungSites.Circle(330, 0, 150), new YoungSites.Circle(-330, 0, 150),
                new YoungSites.Circle(0, 320, 150));
        for (long seed = 0; seed < 200; seed++) {
            var sites = YoungSites.pick(PARENT, others, 2, RULES, seed, (x, z) -> true);
            for (double[] s : sites) {
                for (var o : others) assertTrue(Math.hypot(s[0] - o.x(), s[1] - o.z()) >= 50 + o.radius(), "overlaps a domain");
                for (double[] t : sites) if (t != s) assertTrue(Math.hypot(s[0] - t[0], s[1] - t[1]) >= 100, "two young overlap");
            }
        }
    }

    @Test
    void noGroundOrNoRoomMeansNoYoung() {
        assertTrue(YoungSites.pick(PARENT, List.of(), 2, RULES, 1L, (x, z) -> false).isEmpty());
        // ringed in on every side
        List<YoungSites.Circle> ring = new java.util.ArrayList<>();
        for (int i = 0; i < 16; i++) ring.add(new YoungSites.Circle(Math.cos(i * Math.PI / 8) * 260, Math.sin(i * Math.PI / 8) * 260, 120));
        assertTrue(YoungSites.pick(PARENT, ring, 2, RULES, 1L, (x, z) -> true).isEmpty());
    }

    @Test
    void groundOnlyOnOneSideIsFound() {
        var sites = YoungSites.pick(PARENT, List.of(new YoungSites.Circle(-1000, 0, 700)), 1, RULES, 3L, (x, z) -> z < -100);
        assertEquals(1, sites.size());
        assertTrue(sites.get(0)[1] < -100);
    }

    @Test
    void severalDistancesOnABearingFindANarrowIsland() {
        // ground only in the outer 30% of the rim band: four evenly spread distances always reach it on one bearing
        double lo = 150 * (0.95 + 0.25 * 0.7);
        var rules = new YoungSites.Rules(50, 0.95, 1.2, 1.05, 1, 4);
        for (long seed = 0; seed < 100; seed++) {
            var sites = YoungSites.pick(PARENT, List.of(), 1, rules, seed, (x, z) -> Math.hypot(x, z) >= lo);
            assertEquals(1, sites.size(), "seed " + seed);
        }
    }

    @Test
    void anOldNestWantsOneOrTwo() {
        for (long s = 0; s < 100; s++) {
            int n = YoungSites.count(s, 2);
            assertTrue(n == 1 || n == 2);
        }
        assertEquals(0, YoungSites.count(5, 0));
    }
}
