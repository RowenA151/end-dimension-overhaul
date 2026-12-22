package io.github.rowena151.endoverhaul.migration;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.migration.MigrationMap.Key;
import io.github.rowena151.endoverhaul.migration.MigrationMap.Kind;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkySolid;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The sky's migration routes (docs/22): open air from end to end, one long line leg after leg, the same for a seed every time. */
class MigrationMapTest {
    private static final SkyLayout.Params SKY = SkyLayout.Params.DEFAULT;
    private static final MigrationMap.Params P = MigrationMap.Params.DEFAULT;
    private static final long[] SEEDS = {1, 20261214L, -77};

    private static MigrationMap map(long seed) {
        return new MigrationMap(new ClusterLattice(seed, LatticeSettings.DEFAULT), SKY, P, bottom -> new DeepAir(deep(seed), (x, z) -> false, bottom, 8));
    }

    /** A deep layer all over an End with no islands. */
    private static DeepLayer deep(long seed) {
        return new DeepLayer(seed, DeepLayer.Settings.DEFAULT, new DeepLayer.Probe() {
            @Override
            public double islandHeight(int x, int z) {
                return -10;
            }

            @Override
            public double cover(int x, int z) {
                return 0.4;
            }
        });
    }

    /** Clear of every island by {@code room} blocks sideways, in the sky, with no climb steeper than 40 degrees. */
    private static void open(SkySolid solid, MigrationRoute r, double room, String where) {
        int steps = (int) (r.length() / 2);
        double[] was = r.point(0);
        for (int k = 1; k <= steps; k++) {
            double[] p = r.point(k / (double) steps);
            assertTrue(p[1] >= P.bottom() && p[1] <= P.top(), where + ": at height " + p[1]);
            assertTrue(solid.open(p[0], p[2], room, p[1] - 3, p[1] + 3), where + ": cuts through an island at " + (int) p[0] + " " + (int) p[1] + " " + (int) p[2]);
            double flat = Math.hypot(p[0] - was[0], p[2] - was[2]);
            assertTrue(Math.abs(p[1] - was[1]) <= flat * 0.85 + 0.05, where + ": too steep at " + (int) p[0] + " " + (int) p[1] + " " + (int) p[2]);
            was = p;
        }
    }

    @Test
    void flywaysAreOpenAirFromWaypointToWaypoint() {
        int legs = 0, halos = 0, roosts = 0;
        long spent = 0;
        double shortest = 1e9, longest = 0;
        for (long seed : SEEDS) {
            ClusterLattice lattice = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            MigrationMap m = map(seed);
            SkySolid solid = new SkySolid(lattice, SKY);
            for (int axis = 0; axis < 2; axis++)
                for (int line = -1; line <= 0; line++) {
                    MigrationRoute before = null;
                    for (long leg = -2; leg <= 1; leg++) {
                        String where = "seed " + seed + " axis " + axis + " line " + line + " leg " + leg;
                        long t = System.nanoTime();
                        MigrationRoute r = m.plan(new Key(Kind.FLYWAY, axis, line, leg));
                        spent += System.nanoTime() - t;
                        assertNotNull(r, where + ": no way through");
                        open(solid, r, 4, where);
                        legs++;
                        shortest = Math.min(shortest, r.length());
                        longest = Math.max(longest, r.length());
                        double[] end = r.points()[r.points().length - 1];
                        if (SkyLayout.haloAt(lattice, SKY, end[0], end[2], 0) != null) halos++;
                        if (SkyLayout.nearRoost(lattice, SKY, end[0], end[2], 60)) roosts++;
                        if (before != null) {
                            assertEquals(0, MigrationRoute.dist(before.points()[before.points().length - 1], r.points()[0]), 1e-6, where + " does not go on from the last");
                            double[] a = before.heading(1), b = r.heading(0);
                            assertTrue(a[0] * b[0] + a[2] * b[2] > 0.75, where + " turns sharply at its waypoint");
                        }
                        before = r;
                    }
                }
        }
        System.out.println("flyways: " + legs + " legs, " + (int) shortest + " to " + (int) longest + " blocks, " + halos + " end at a Halo, " + roosts + " at a Roost, " + spent / 1000000 / legs + " ms each");
        assertTrue(shortest > 600, "a leg only " + shortest + " blocks long is no migration");
        assertTrue(halos >= 3, "only " + halos + " of " + legs + " legs lead to a Halo"); // most of the middle is domain, where none stand
    }

    /** No line stops short: a waypoint hemmed in by islands left some legs with no way out of it. */
    @Test
    void noFlywayHasAGap() {
        MigrationMap m = map(-77);
        for (int line = -8; line <= 4; line += 6)
            for (long leg = 5; leg <= 8; leg++) assertNotNull(m.plan(new Key(Kind.FLYWAY, 1, line, leg)), "line " + line + " has no leg " + leg);
    }

    @Test
    void neighbouringFlywaysRunOppositeWays() {
        MigrationMap m = map(1);
        for (int axis = 0; axis < 2; axis++) for (int line = -3; line < 3; line++) assertEquals(-m.direction(axis, line), m.direction(axis, line + 1));
        for (int line = 0; line < 2; line++) {
            MigrationRoute r = m.plan(new Key(Kind.FLYWAY, 0, line, 0));
            double[] a = r.point(0), b = r.point(1);
            assertEquals(m.direction(0, line), Math.signum(b[0] - a[0]), "line " + line + " runs the wrong way");
        }
    }

    @Test
    void roundsAreShortOpenLoops() {
        int found = 0, tried = 0;
        double shortest = 1e9, longest = 0;
        for (long seed : SEEDS) {
            SkySolid solid = new SkySolid(new ClusterLattice(seed, LatticeSettings.DEFAULT), SKY);
            MigrationMap m = map(seed);
            for (int i = -4; i < 4; i++)
                for (int j = -4; j < 4; j++) {
                    tried++;
                    MigrationRoute r = m.plan(new Key(Kind.ROUND, 0, i, j));
                    if (r == null) continue;
                    found++;
                    assertTrue(r.closed());
                    open(solid, r, 4, "seed " + seed + " round " + i + ", " + j);
                    shortest = Math.min(shortest, r.length());
                    longest = Math.max(longest, r.length());
                }
        }
        System.out.println("rounds: " + found + " of " + tried + " squares, " + (int) shortest + " to " + (int) longest + " blocks round");
        assertTrue(found > tried * 0.45, "only " + found + " of " + tried + " squares have a round");
        assertTrue(longest < 1200, "a round of " + longest + " blocks is not short");
    }

    @Test
    void climbsRiseFromAnIsletToTheFlyway() {
        int found = 0, tried = 0;
        double shortest = 1e9, longest = 0, least = 1e9, most = 0;
        for (long seed : SEEDS) {
            SkySolid solid = new SkySolid(new ClusterLattice(seed, LatticeSettings.DEFAULT), SKY);
            MigrationMap m = map(seed);
            for (int axis = 0; axis < 2; axis++)
                for (long leg = -1; leg <= 1; leg++) {
                    MigrationRoute fly = m.plan(new Key(Kind.FLYWAY, axis, 0, leg));
                    for (int n = 0; n < P.climbs(); n++) {
                        tried++;
                        Key k = new Key(Kind.CLIMB, axis, 0, leg * MigrationMap.SLOTS + n);
                        MigrationRoute r = m.plan(k);
                        if (r == null) continue;
                        String where = "seed " + seed + " " + k;
                        found++;
                        open(solid, r, 4, where);
                        double low = 1e9;
                        double[] joint = null;
                        double off = 1e9;
                        for (double u = 0; u < 1; u += 0.005) {
                            double[] at = r.point(u);
                            low = Math.min(low, at[1]);
                            double d = fly.near(at[0], at[1], at[2]).distance();
                            if (d < off) {
                                off = d;
                                joint = new double[] {u, fly.near(at[0], at[1], at[2]).along()};
                            }
                        }
                        assertTrue(off < 6, where + " passes the flyway " + off + " blocks off");
                        double[] a = r.heading(joint[0]), b = fly.heading(joint[1]), at = r.point(joint[0]);
                        assertTrue(a[0] * b[0] + a[2] * b[2] > 0.6, where + " joins the flyway across it");
                        least = Math.min(least, at[1] - low);
                        most = Math.max(most, at[1] - low);
                        shortest = Math.min(shortest, r.length());
                        longest = Math.max(longest, r.length());
                        assertTrue(m.near(at[0] + 60, at[2] - 60, 128).contains(k), where + " is not found beside it");
                    }
                }
        }
        System.out.println("climbs: " + found + " of " + tried + ", " + (int) shortest + " to " + (int) longest + " blocks round, rising " + (int) least + " to " + (int) most);
        assertTrue(found > tried * 0.5, "only " + found + " of " + tried + " climbs");
    }

    @Test
    void undertowsRunLowAndCallAtAShoal() {
        int found = 0, tried = 0, deep = 0;
        double shortest = 1e9, longest = 0, spent = 0;
        for (long seed : SEEDS) {
            DeepLayer layer = deep(seed);
            MigrationMap m = map(seed);
            DeepLayer.Column c = new DeepLayer.Column();
            for (int i = -3; i < 3; i++)
                for (int j = -3; j < 3; j++) {
                    tried++;
                    Key k = new Key(Kind.UNDERTOW, 0, i, j);
                    long t = System.nanoTime();
                    MigrationRoute r = m.plan(k);
                    spent += System.nanoTime() - t;
                    if (r == null) continue;
                    found++;
                    double over = 1e9, low = 1e9;
                    for (double d = 0; d < r.length(); d += 2) {
                        double[] at = r.point(d / r.length());
                        layer.column((int) Math.floor(at[0]), (int) Math.floor(at[2]), c);
                        for (int y = -3; y <= 3; y++) assertTrue(layer.density(c, (int) at[1] + y) <= 0, "seed " + seed + " undertow " + i + ", " + j + " cuts through rock at " + at[0] + " " + at[1] + " " + at[2]);
                        assertTrue(at[1] > -50, "it runs in the sea at " + at[1]);
                        low = Math.min(low, at[1]);
                        double top = c.top();
                        if (!Double.isNaN(top) && at[1] > top) over = Math.min(over, at[1] - top);
                    }
                    assertTrue(over < 21, "seed " + seed + " undertow " + i + ", " + j + " passes no shoal nearer than " + over + " blocks under it");
                    if (low < -30) deep++;
                    double[] mid = r.point(0.5);
                    assertTrue(m.nearDeep(mid[0], mid[2], 32).contains(k));
                    shortest = Math.min(shortest, r.length());
                    longest = Math.max(longest, r.length());
                }
        }
        System.out.println("undertows: " + found + " of " + tried + " squares, " + deep + " run under -30, " + (int) shortest + " to " + (int) longest + " blocks round, " + (int) (spent / 1e6 / tried) + " ms each");
        assertTrue(found > tried * 0.5, "only " + found + " of " + tried + " squares have an undertow");
        assertTrue(deep > found * 0.8, "only " + deep + " of " + found + " run low");
    }

    @Test
    void nearFindsEveryRouteThatPasses() {
        MigrationMap m = map(20261214L);
        Key k = new Key(Kind.FLYWAY, 1, 1, -1);
        MigrationRoute r = m.plan(k);
        for (double u = 0; u <= 1; u += 0.05) {
            double[] at = r.point(u);
            assertTrue(m.near(at[0] + 90, at[2] - 90, 128).contains(k), "not found " + u + " along it");
        }
        MigrationRoute.Near n = r.near(r.point(0.37)[0], r.point(0.37)[1] + 5, r.point(0.37)[2]);
        assertEquals(0.37, n.along(), 0.003);
        assertEquals(5, n.distance(), 0.8);
    }

    @Test
    void schoolsKeepTheirDistanceAndCrossFromLegToLeg() {
        MigrationMap m = map(5);
        for (long clock : new long[] {0, 777, 123456789L})
            for (long leg = -3; leg < 3; leg++) {
                Key k = new Key(Kind.FLYWAY, 0, 2, leg);
                long first = m.firstOn(k, 5, 7680, clock);
                for (int n = 0; n < 5; n++) assertEquals(leg, (long) Math.floor(m.at(k, first + n, 5, 7680, clock) + 1e-9), "school " + n);
                assertTrue(m.at(k, first - 1, 5, 7680, clock) < leg);
                assertEquals(0.2, m.at(k, first + 1, 5, 7680, clock) - m.at(k, first, 5, 7680, clock), 1e-6);
            }
        Key round = new Key(Kind.ROUND, 0, 3, 4);
        assertEquals(0.5, m.at(round, 0, 1, 4000, 6000) - m.at(round, 0, 1, 4000, 4000), 1e-9);
    }

    @Test
    void sameSeedSameRoutes() {
        for (Key k : List.of(new Key(Kind.FLYWAY, 0, 0, 0), new Key(Kind.FLYWAY, 1, -1, 1)))
            assertArrayEquals(map(9).plan(k).points(), map(9).plan(k).points());
    }
}
