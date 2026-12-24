package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The First's causeways ({@link WellCauseways}): links between standing wells and the stones along them. */
class WellCausewaysTest {
    private static final WellCauseways.Params P = WellCauseways.Params.DEFAULT;

    private static WellCauseways make(long seed) {
        ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
        FirstWellSites w = new FirstWellSites(l, 256, 6, 0.55, 256, 29_000_000);
        double scale = l.settings().endScale();
        return new WellCauseways(seed, w.region(), P, (i, j) -> w.site(i, j).map(s -> new int[] {s.x(), s.z()}).orElse(null),
                (x, z, r) -> l.pastAnyEdge(x / scale, z / scale) * scale > r * WellCauseways.EDGE_MAX);
    }

    private static String key(WellCauseways.Link l) {
        return l.ax() + "," + l.az() + "-" + l.bx() + "," + l.bz();
    }

    @Test
    void linksAreDeterministicSymmetricShortAndFew() {
        for (long seed : new long[] {20261214L, 1, 42}) {
            WellCauseways a = make(seed), b = make(seed);
            int wells = 0, links = 0;
            for (int i = 20; i < 50; i++)
                for (int j = 20; j < 50; j++) {
                    WellCauseways.Link[] la = a.links(i, j), lb = b.links(i, j);
                    assertEquals(la.length, lb.length);
                    if (a.picks(i, j).length > 0) wells++;
                    assertTrue(a.picks(i, j).length <= P.links());
                    for (int k = 0; k < la.length; k++) {
                        WellCauseways.Link l = la[k];
                        assertEquals(key(l), key(lb[k]));
                        assertEquals(l.stones().length, lb[k].stones().length);
                        assertTrue(l.length() <= P.maxLength() + 1e-9, "link too long: " + l.length());
                        // both ends list the same link, stones and all
                        for (int[] end : new int[][] {{l.ax(), l.az()}, {l.bx(), l.bz()}}) {
                            WellCauseways.Link back = null;
                            for (WellCauseways.Link m : a.links(Math.floorDiv(end[0], 256), Math.floorDiv(end[1], 256)))
                                if (key(m).equals(key(l))) back = m;
                            assertNotNull(back, "link not seen from an end: " + key(l));
                            assertArrayEquals(l.stones(), back.stones());
                        }
                        links++;
                    }
                }
            assertTrue(wells > 60, "only " + wells + " wells");
            double perWell = links / (double) wells; // each link counted at both ends
            assertTrue(perWell > 1.5 && perWell < 3.5, "links a well " + perWell);
        }
    }

    @Test
    void stonesKeepOffTheHeartsAndOutOfDomains() {
        for (long seed : new long[] {20261214L, 1, 42}) {
            ClusterLattice lat = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            WellCauseways c = make(seed);
            double scale = lat.settings().endScale();
            for (int i = 20; i < 50; i++)
                for (int j = 20; j < 50; j++)
                    for (WellCauseways.Link l : c.links(i, j))
                        for (WellCauseways.Stone s : l.stones()) {
                            double e = s.reach();
                            assertTrue(Math.hypot(s.x() - l.ax(), s.z() - l.az()) - e >= P.courtGap() - 1e-9, "stone in a court");
                            assertTrue(Math.hypot(s.x() - l.bx(), s.z() - l.bz()) - e >= P.courtGap() - 1e-9, "stone in a court");
                            assertTrue(lat.pastAnyEdge(s.x() / scale, s.z() / scale) > 0, "stone in a domain");
                            assertTrue(s.r() <= P.radiusMax() && s.r() > 0);
                        }
        }
    }

    /** The census: along a link's straight line, the longest run of void between land drops to a few tens of blocks. */
    @Test
    void theVoidBetweenWellsIsBrokenIntoHops() {
        for (long seed : new long[] {20261214L, 1, 42}) {
            WellCauseways c = make(seed);
            List<Integer> runs = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (int i = 20; i < 70; i++)
                for (int j = 20; j < 70; j++)
                    for (WellCauseways.Link l : c.links(i, j)) {
                        if (!seen.add(key(l))) continue;
                        double len = l.length();
                        // start and end at the islets (radius 12) round the Hearts
                        int run = 0, worst = 0;
                        for (double t = 12; t <= len - 12; t += 1) {
                            double x = l.ax() + (l.bx() - l.ax()) * t / len, z = l.az() + (l.bz() - l.az()) * t / len;
                            // the chain bows, so look across a little: the nearest stone a player would aim for
                            boolean land = false;
                            for (double s = -40; s <= 40 && !land; s += 4) {
                                double nx = -(l.bz() - l.az()) / len, nz = (l.bx() - l.ax()) / len;
                                land = c.height(x + nx * s, z + nz * s, 1.0, -100f, null) > 0;
                            }
                            run = land ? 0 : run + 1;
                            worst = Math.max(worst, run);
                        }
                        runs.add(worst);
                    }
            runs.sort(null);
            int median = runs.get(runs.size() / 2);
            System.out.println("causeway census seed " + seed + ": links " + runs.size() + ", longest void run median " + median + ", p90 " + runs.get(runs.size() * 9 / 10));
            assertTrue(median <= 32, "median longest void run " + median + " (seed " + seed + ")");
        }
    }

    /** The stones are looked up by square: a column must get what a walk over every stone there is gives it. */
    @Test
    void heightCountsEveryStoneInReach() {
        WellCauseways c = make(20261214L);
        List<WellCauseways.Stone> all = new ArrayList<>();
        for (int i = -46; i < -30; i++) for (int j = 30; j < 46; j++) for (WellCauseways.Link l : c.links(i, j)) all.addAll(List.of(l.stones()));
        int land = 0;
        for (int x = -42 * 256; x < -34 * 256; x += 5)
            for (int z = 34 * 256; z < 42 * 256; z += 5) {
                double edge = 0.7 + 0.6 * ((x * 31 + z * 17 & 63) / 63.0);
                float want = -100f;
                for (WellCauseways.Stone s : all) {
                    double dx = x - s.x(), dz = z - s.z();
                    if (Math.abs(dx) < 40 && Math.abs(dz) < 40) want = Math.max(want, dx * dx + dz * dz < Math.pow(s.r() * s.k() * edge, 2) ? s.at(dx, dz, edge) : -100f);
                }
                assertEquals(want, c.height(x, z, edge, -100f, null), "at " + x + ", " + z);
                if (want > 0) land++;
            }
        assertTrue(land > 200, "only " + land + " columns on a stone");
    }

    @Test
    void heightIsTheIslandProfileAndReportsTheRadius() {
        WellCauseways c = make(20261214L);
        for (int i = 20; i < 40; i++)
            for (int j = 20; j < 40; j++)
                for (WellCauseways.Link l : c.links(i, j))
                    for (WellCauseways.Stone s : l.stones()) {
                        double[] r = {0};
                        assertTrue(c.height(s.x(), s.z(), 1.0, -100f, r) >= s.peak() - 1e-3);
                        assertTrue(s.peak() >= P.peakMin() && s.peak() <= 80);
                        assertTrue(r[0] > 0 && r[0] <= P.radiusMax(), "radius " + r[0]);
                        // just past the ragged edge the stone gives nothing, and a higher floor is kept
                        assertEquals(-100f, WellCauseways.island(s.r() * 2.1, s.r()));
                        assertEquals(80f, c.height(s.x(), s.z(), 1.0, 80f, null));
                        return;
                    }
        fail("no stones near the origin");
    }

    @Test
    void noWellsNoLinks() {
        WellCauseways c = new WellCauseways(1, 256, P, (i, j) -> null, (x, z, r) -> true);
        assertEquals(0, c.links(0, 0).length);
        assertEquals(-100f, c.height(5, 5, 1.0, -100f, null));
    }
}
