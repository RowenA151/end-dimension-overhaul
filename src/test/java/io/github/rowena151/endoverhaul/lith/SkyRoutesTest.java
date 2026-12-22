package io.github.rowena151.endoverhaul.lith;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The wandering Liths' loops (docs/22): their clock, and that each planned one is open air from end to end and calls at real islands. */
class SkyRoutesTest {
    private static final SkyLayout.Params SKY = SkyLayout.Params.DEFAULT;
    private static final SkyRoutes.Params P = new SkyRoutes.Params(448, 1, 90, 230, 5, 0.35, 304, 436, 48);

    private static LithRoute ring(int n, double r, LithRoute.Stop... stops) {
        double[][] pts = new double[n][];
        for (int i = 0; i < n; i++) pts[i] = new double[] {Math.cos(i * Math.PI * 2 / n) * r, 320, Math.sin(i * Math.PI * 2 / n) * r};
        return new LithRoute(pts, List.of(stops));
    }

    @Test
    void theClockDriftsWaitsAndComesRound() {
        LithRoute l = ring(40, 50, new LithRoute.Stop(0, 48, 322, 0), new LithRoute.Stop(20, -48, 322, 0));
        long cross = LithPath.crossTicks(l.length(), 0.2), period = l.period(0.2, 100);
        assertEquals(cross + 200, period);
        assertEquals(0, l.at(0.2, 100, 0).stop());
        assertEquals(0, l.at(0.2, 100, 99).stop());
        assertEquals(-1, l.at(0.2, 100, 101).stop());
        assertEquals(0.25, l.at(0.2, 100, 100 + cross / 4).along(), 0.01);
        assertEquals(1, l.at(0.2, 100, 100 + cross / 2 + 50).stop());
        assertEquals(0.75, l.at(0.2, 100, 200 + cross * 3 / 4).along(), 0.01);
        assertEquals(l.at(0.2, 100, 777), l.at(0.2, 100, 777 + period * 3), "it comes round");
        assertEquals(l.at(0.2, 100, 777), l.at(0.2, 100, 777 - period * 2), "a clock under zero wraps");
        double before = 0;
        for (long t = 0; t < period; t++) {
            double a = l.at(0.2, 100, t).along();
            assertTrue(a >= before && a - before < 0.01, "it jumps at tick " + t);
            before = a;
        }
        double[] p = l.point(0.25), h = l.heading(0.25);
        assertEquals(0, p[0], 0.1);
        assertEquals(50, p[2], 0.1);
        assertEquals(-1, h[0], 0.01);
        assertEquals(1, l.nearest(-40, 322, 3).x() < 0 ? 1 : 0);
        assertEquals(50, l.reach(0, 0), 0.01);
    }

    private static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | y & 0xFFF;
    }

    @Test
    void plannedLoopsAreOpenAirAndCallAtIslands() {
        long spent = 0;
        int planned = 0, tried = 0, stops = 0;
        double shortest = Double.MAX_VALUE, longest = 0;
        for (long seed : new long[] {1, 20261214L, -77}) {
            ClusterLattice lattice = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            for (int i = -2; i <= 2; i++)
                for (int j = -2; j <= 2; j++) {
                    tried++;
                    long t = System.nanoTime();
                    LithRoute l = SkyRoutes.plan(lattice, SKY, P, i, j);
                    spent += System.nanoTime() - t;
                    if (l == null) continue;
                    planned++;
                    stops += l.stops().size();
                    shortest = Math.min(shortest, l.length());
                    longest = Math.max(longest, l.length());
                    check(lattice, l, "seed " + seed + " square " + i + ", " + j);
                }
        }
        System.out.println("sky Liths: " + planned + " of " + tried + " squares, " + stops + " stops, " + (int) shortest + " to " + (int) longest + " blocks round, " + spent / 1000000 / tried + " ms each");
        assertTrue(planned >= tried * 0.5, "only " + planned + " of " + tried + " squares got a loop");
        assertTrue(shortest > 400, "a loop only " + shortest + " blocks long is no wander");
    }

    private static void check(ClusterLattice lattice, LithRoute l, String where) {
        assertTrue(l.stops().size() >= 2 && l.stops().size() <= P.stopsMax(), where + ": " + l.stops().size() + " stops");
        Set<Long> solid = new HashSet<>(), chunks = new HashSet<>();
        for (double[] p : l.points())
            for (int cx = (int) Math.floor(p[0] - 8) >> 4; cx <= (int) Math.floor(p[0] + 8) >> 4; cx++)
                for (int cz = (int) Math.floor(p[2] - 8) >> 4; cz <= (int) Math.floor(p[2] + 8) >> 4; cz++) {
                    if (!chunks.add(key(cx, 0, cz))) continue;
                    for (SkyShapes.Shape s : new ArrayList<>(SkyLayout.shapesNear(lattice, SKY, cx << 4, cz << 4)))
                        s.fill(cx << 4, cz << 4, (x, y, z, m) -> solid.add(key(x, y, z)));
                }
        // its body (4 wide, 2 high) and a sitting rider's head, all the way round
        int steps = (int) (l.length() * 2);
        double[] was = l.point(0);
        for (int k = 1; k <= steps; k++) {
            double[] p = l.point(k / (double) steps);
            assertTrue(p[1] >= P.bottom() && p[1] <= P.top() + 1, where + ": at height " + p[1]);
            double flat = Math.hypot(p[0] - was[0], p[2] - was[2]);
            assertTrue(Math.abs(p[1] - was[1]) <= Math.max(0.3, flat * 0.9), where + ": too steep at " + (int) p[0] + " " + (int) p[1] + " " + (int) p[2] + ": " + (p[1] - was[1]) + " over " + flat);
            was = p;
            for (int x = (int) Math.floor(p[0] - 2); x <= Math.floor(p[0] + 2); x++)
                for (int z = (int) Math.floor(p[2] - 2); z <= Math.floor(p[2] + 2); z++)
                    for (int y = (int) Math.floor(p[1] + 0.05); y <= Math.floor(p[1] + 3); y++)
                        assertFalse(solid.contains(key(x, y, z)), where + ": cuts through " + x + " " + y + " " + z + " at " + java.util.Arrays.toString(p));
        }
        for (LithRoute.Stop s : l.stops()) {
            int x = (int) Math.floor(s.x()), y = (int) Math.floor(s.y()), z = (int) Math.floor(s.z());
            assertTrue(solid.contains(key(x, y - 1, z)), where + ": no ground under the landing");
            for (int i = Math.floorDiv(x - 90, SKY.shoalCell()); i <= Math.floorDiv(x + 90, SKY.shoalCell()); i++)
                for (int j = Math.floorDiv(z - 90, SKY.shoalCell()); j <= Math.floorDiv(z + 90, SKY.shoalCell()); j++)
                    for (SkyLayout.Rock r : SkyLayout.shoals(lattice, SKY, i, j))
                        if (r.radius() >= 6 && Math.hypot(r.x() - x, r.z() - z) < r.radius() * 0.8 && Math.abs(y - r.top()) < 18)
                            assertTrue(Math.abs(y - 1 - r.top()) <= SkyRoutes.LANDING_OFF, where + ": a landing " + (y - 1 - r.top()) + " off its islet's top");
            assertFalse(solid.contains(key(x, y, z)) || solid.contains(key(x, y + 1, z)), where + ": no room at the landing");
            double[] b = l.points()[s.at()];
            assertTrue(Math.hypot(b[0] - s.x(), b[2] - s.z()) < 7, where + ": it waits " + Math.hypot(b[0] - s.x(), b[2] - s.z()) + " from its landing");
        }
    }

    @Test
    void sameSeedSameLoop() {
        LithRoute a = null;
        int i = 0;
        for (; a == null && i < 8; i++) a = SkyRoutes.plan(new ClusterLattice(5, LatticeSettings.DEFAULT), SKY, P, i, 0);
        assertNotNull(a);
        LithRoute b = SkyRoutes.plan(new ClusterLattice(5, LatticeSettings.DEFAULT), SKY, P, i - 1, 0);
        assertArrayEquals(a.points(), b.points());
        assertEquals(a.stops(), b.stops());
    }
}
