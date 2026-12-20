package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.WellRoute.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Well roads (w4 audit ticket A): the facing cone, the skip-last rule, the fallbacks and the bounds. */
class WellRouteTest {
    private static final WellRoute.Settings CFG = new WellRoute.Settings(768, 3072, 35, true, 128);
    // Minecraft yaw: 0 south (+Z), 90 west (-X), 180 north (-Z), -90 east (+X).
    private static final double EAST = -90, WEST = 90, NORTH = 180, SOUTH = 0;

    private static Optional<Point> pick(List<Point> sites, double yaw, Point last) {
        return WellRoute.pick(sites, 0, 0, yaw, last, CFG);
    }

    @Test
    void facingPicksTheWellInTheCone() {
        List<Point> sites = List.of(new Point(1500, 0), new Point(-1500, 0), new Point(0, 1500), new Point(0, -1500));
        assertEquals(new Point(1500, 0), pick(sites, EAST, null).orElseThrow());
        assertEquals(new Point(-1500, 0), pick(sites, WEST, null).orElseThrow());
        assertEquals(new Point(0, 1500), pick(sites, SOUTH, null).orElseThrow());
        assertEquals(new Point(0, -1500), pick(sites, NORTH, null).orElseThrow());
    }

    @Test
    void theCloserAngleWinsOverTheCloserWell() {
        Point near = new Point(1000, 500); // ~26.6 degrees off east
        Point far = new Point(2800, 100); // ~2 degrees off east
        assertEquals(far, pick(List.of(near, far), EAST, null).orElseThrow());
        // Same angle: the nearer.
        Point a = new Point(1000, 0), b = new Point(2000, 0);
        assertEquals(a, pick(List.of(b, a), EAST, null).orElseThrow());
    }

    @Test
    void hopsStayWithinTheBounds() {
        Point tooNear = new Point(300, 0), tooFar = new Point(5000, 0), ok = new Point(900, 600);
        // East: tooNear is short and tooFar long; ok is ~33.7 degrees off, inside the cone.
        assertEquals(ok, pick(List.of(tooNear, tooFar, ok), EAST, null).orElseThrow());
    }

    @Test
    void noWellInTheConeTakesTheNearestFarWellAnyWay() {
        Point behind = new Point(-2000, 0), side = new Point(0, 1000), near = new Point(200, 0);
        assertEquals(side, pick(List.of(behind, side, near), EAST, null).orElseThrow());
    }

    @Test
    void noFarWellFallsBackToTheNearestPastIgnoreWithin() {
        Point self = new Point(50, 0), near = new Point(300, 0), nearer = new Point(0, -200);
        assertEquals(nearer, pick(List.of(self, near, nearer), EAST, null).orElseThrow());
        assertTrue(pick(List.of(self), EAST, null).isEmpty(), "a well within ignoreWithin was taken");
        assertTrue(pick(List.of(), EAST, null).isEmpty());
    }

    @Test
    void neverStraightBackUnlessItIsTheOnlyWell() {
        Point back = new Point(-1500, 0), other = new Point(0, 2000);
        assertEquals(other, pick(List.of(back, other), WEST, back).orElseThrow(), "the road led straight back");
        assertEquals(back, pick(List.of(back), WEST, back).orElseThrow(), "the only well was refused");
        var noSkip = new WellRoute.Settings(768, 3072, 35, false, 128);
        assertEquals(back, WellRoute.pick(List.of(back, other), 0, 0, WEST, back, noSkip).orElseThrow());
    }

    @Test
    void compassWords() {
        assertEquals("north", WellRoute.COMPASS[WellRoute.compass(0, -10)]);
        assertEquals("east", WellRoute.COMPASS[WellRoute.compass(10, 0)]);
        assertEquals("south", WellRoute.COMPASS[WellRoute.compass(0, 10)]);
        assertEquals("west", WellRoute.COMPASS[WellRoute.compass(-10, 0)]);
        assertEquals("northeast", WellRoute.COMPASS[WellRoute.compass(10, -10)]);
        assertEquals("southwest", WellRoute.COMPASS[WellRoute.compass(-10, 10)]);
        assertEquals("north", WellRoute.COMPASS[WellRoute.compass(-1, -10)]);
    }

    /** On the real seeded wells: roads are long (median over roadMinHop) and a trip and its return never pick the source well. */
    @Test
    void seededRoadsGoFarAndDoNotPingPong() {
        for (long seed : new long[] {20261214L, 1L, 42L}) {
            FirstWellSites wells = new FirstWellSites(new ClusterLattice(seed, LatticeSettings.DEFAULT), 256, 6, 0.55, 256, 29_000_000);
            List<Double> hops = new ArrayList<>();
            int trips = 0;
            for (int i = -20; i <= 20; i += 2)
                for (int j = -20; j <= 20; j += 2) {
                    var a = wells.site(i, j);
                    if (a.isEmpty()) continue;
                    Point from = new Point(a.get().x(), a.get().z());
                    for (double yaw : new double[] {EAST, WEST, NORTH, SOUTH}) {
                        Optional<Point> to = road(wells, from, yaw, null);
                        if (to.isEmpty()) continue;
                        Point b = to.get();
                        hops.add(b.distance(from.x(), from.z()));
                        // Back the way they came (facing the source): never the source.
                        double back = Math.toDegrees(Math.atan2(-(from.x() - b.x()), from.z() - b.z()));
                        Optional<Point> ret = road(wells, b, back, from);
                        assertTrue(ret.isPresent(), "no road back out of " + b);
                        assertNotEquals(from, ret.get(), "seed " + seed + ": the return from " + b + " led straight back to " + from);
                        trips++;
                    }
                }
            assertTrue(trips > 100, "too few trips on seed " + seed + ": " + trips);
            hops.sort(Double::compare);
            double median = hops.get(hops.size() / 2);
            assertTrue(median >= 768 && median <= 3072, "seed " + seed + ": median hop " + median);
        }
    }

    private static Optional<Point> road(FirstWellSites wells, Point from, double yaw, Point last) {
        List<Point> pts = new ArrayList<>();
        for (var s : wells.near(from.x(), from.z(), CFG.maxHop())) pts.add(new Point(s.x(), s.z()));
        return WellRoute.pick(pts, from.x(), from.z(), yaw, last, CFG);
    }
}
