package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class StoneRoadsTest {
    private static final WellCauseways.Params P = new WellCauseways.Params(0, 0, 17, 18, 0.15, 0.1, 6.5, 11, 0.04, 1.6, 0.25, 55);
    private static final int[] ENDS = {100, 50, 1400, 600};

    private static StoneRoads roads(long seed, WellCauseways.StoneFilter f) {
        return new StoneRoads(seed, P, 15, (i, j) -> i == 0 && j == 0 ? List.of(ENDS) : List.of(), (x, z) -> List.of(new int[] {0, 0}), (ax, az, x, z, q) -> f.allowed(x, z, q));
    }

    @Test
    void aRoadLeadsAllTheWayWithOneStopHalfway() {
        for (long seed = 0; seed < 40; seed++) {
            StoneRoads r = roads(seed, (x, z, q) -> true);
            WellCauseways.Link l = r.of(0, 0)[0];
            assertTrue(StoneRoads.widest(l) < 60, "a gap of " + StoneRoads.widest(l));
            var stops = r.spans(-200, -200, 1700, 900, 5).stream().filter(WellCauseways.Span::stop).toList();
            assertEquals(1, stops.size(), "stops");
            var s = stops.get(0).stone();
            double near = Math.hypot(s.x() - ENDS[0], s.z() - ENDS[1]), far = Math.hypot(s.x() - ENDS[2], s.z() - ENDS[3]);
            assertTrue(near / (near + far) > 0.35 && near / (near + far) < 0.65, "the stop lies " + (int) near + " and " + (int) far + " blocks from the ends");
            assertEquals(80f, r.height(s.x(), s.z(), 1, -100, null), "the stop is no plateau");
            assertEquals(-100f, r.height(ENDS[0], ENDS[1], 1, -100, null), "a stone at the gate");
        }
    }

    @Test
    void itBendsRoundWhatItKeepsOff() {
        double wide = 0, blind = 0;
        int n = 40;
        for (long seed = 0; seed < n; seed++) {
            WellCauseways.StoneFilter hole = (x, z, r) -> Math.abs(x - 750) > 56 || Math.abs(z - 325) > 56;
            WellCauseways.Link l = roads(seed, hole).of(0, 0)[0];
            assertTrue(Arrays.stream(l.stones()).allMatch(s -> hole.allowed(s.x(), s.z(), s.r())), "a stone in the way");
            wide += StoneRoads.widest(l) / n;
            blind += StoneRoads.widest(WellCauseways.chain(seed, new int[] {ENDS[0], ENDS[1]}, new int[] {ENDS[2], ENDS[3]}, 0, 0, P, hole)) / n;
        }
        assertTrue(wide < 70 && wide < blind, "widest gaps " + wide + ", with one course " + blind);
    }

    @Test
    void theDistanceToARoadIsToItsLine() {
        StoneRoads r = roads(3, (x, z, q) -> true);
        for (WellCauseways.Stone s : r.of(0, 0)[0].stones()) if (!s.pebble()) assertEquals(0, r.distance(s.x(), s.z(), 60), 1e-6);
        assertEquals(20, r.distance(ENDS[0], ENDS[1], 60) + 20, 1e-6);
        assertEquals(60, r.distance(ENDS[0] - 5000, ENDS[1], 60), 1e-6, "far from every road");
    }

    @Test
    void theSameWhoeverAsksFirst() {
        assertArrayEquals(roads(7, (x, z, r) -> true).of(0, 0)[0].stones(), roads(7, (x, z, r) -> true).of(0, 0)[0].stones());
    }
}
