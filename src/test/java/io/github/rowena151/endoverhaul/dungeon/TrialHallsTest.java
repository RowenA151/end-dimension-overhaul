package io.github.rowena151.endoverhaul.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.dungeon.TrialHalls.Chamber;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls.Exit;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls.Kind;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls.Room;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class TrialHallsTest {
    private static final TrialHalls.Rules RULES = new TrialHalls.Rules(0.25, 2, 4), CITY = new TrialHalls.Rules(0.2, 1, 3, true);

    @Test
    void theSameSeedGrowsTheSameHalls() {
        for (long s = 0; s < 50; s++) assertEquals(TrialHalls.grow(s, 2, RULES), TrialHalls.grow(s, 2, RULES));
        assertNotEquals(TrialHalls.grow(1, 0, RULES), TrialHalls.grow(2, 0, RULES));
    }

    /** One chamber as a rule, now and then two; side rooms with a lesser vault among them; every kind comes up. */
    @Test
    void mostHaveOneChamberAndAllHaveALesserVault() {
        int two = 0, n = 2000, rooms = 0, plain = 0;
        EnumSet<Chamber> chambers = EnumSet.noneOf(Chamber.class);
        EnumSet<Kind> kinds = EnumSet.noneOf(Kind.class);
        for (long s = 0; s < n; s++) {
            List<Room> halls = TrialHalls.grow(s, (int) (s % 4), RULES);
            int c = 0, vaults = 0;
            for (Room r : halls) {
                kinds.add(r.kind());
                if (r.chamber() != null) {
                    c++;
                    chambers.add(r.chamber());
                }
                if (r.kind().vault()) vaults++;
            }
            assertTrue(c == 1 || c == 2, "seed " + s + " has " + c + " chambers");
            if (c == 2) two++;
            if (vaults == 0) plain++;
            rooms += halls.size();
        }
        assertTrue(two > n * 0.12 && two < n * 0.3, two + " of " + n + " have two chambers");
        assertTrue(plain < n * 0.01, plain + " of " + n + " have no lesser vault");
        assertTrue(rooms / (double) n > 7 && rooms / (double) n < 13, rooms / (double) n + " rooms on average");
        assertEquals(EnumSet.range(Chamber.PIT, Chamber.CAVERN), chambers);
        assertEquals(EnumSet.complementOf(EnumSet.of(Kind.STAIR, Kind.ROOST, Kind.NURSERY)), kinds);
    }

    /** Under an End City: its own stair, rooms and chambers, one chamber as a rule, and nothing so high that it would reach the base floor or so far out that a neighbour could meet it. */
    @Test
    void cityUndercroftsLieUnderTheirCity() {
        int two = 0, n = 2000, rooms = 0;
        EnumSet<Chamber> chambers = EnumSet.noneOf(Chamber.class);
        EnumSet<Kind> kinds = EnumSet.noneOf(Kind.class);
        for (long s = 0; s < n; s++) {
            List<Room> halls = TrialHalls.grow(s, (int) (s % 4), CITY);
            assertEquals(Kind.STAIR, halls.get(0).kind());
            long c = halls.stream().filter(r -> r.chamber() != null).count();
            assertTrue(c == 1 || c == 2, "seed " + s + " has " + c + " chambers");
            if (c == 2) two++;
            assertTrue(halls.stream().anyMatch(r -> r.kind().vault()), "seed " + s + " has no lesser vault");
            for (int i = 0; i < halls.size(); i++) {
                Room r = halls.get(i);
                kinds.add(r.kind());
                if (r.chamber() != null) chambers.add(r.chamber());
                if (i > 0) assertTrue(r.inside().y1() <= -5, "seed " + s + ": " + r + " reaches the base floor");
                for (int j = 0; j < i; j++) assertTrue(!r.inside().near(halls.get(j).inside(), 0), "seed " + s + ": " + r + " cuts into " + halls.get(j));
            }
            rooms += halls.size();
        }
        assertTrue(two > n * 0.08 && two < n * 0.25, two + " of " + n + " have two chambers");
        assertTrue(rooms / (double) n > 5 && rooms / (double) n < 9, rooms / (double) n + " rooms on average");
        assertEquals(EnumSet.of(Chamber.HALL, Chamber.DRYDOCK, Chamber.GARDEN, Chamber.CROSSING, Chamber.PIT), chambers);
        assertEquals(EnumSet.complementOf(EnumSet.of(Kind.FLIGHT, Kind.WELL, Kind.FALLEN)), kinds);
    }

    /** No room cuts into another, and none lies farther out than a structure may reach (eight chunks from its start). */
    @Test
    void roomsKeepApartAndNear() {
        for (long s = 0; s < 2000; s++) {
            List<Room> halls = TrialHalls.grow(s, (int) (s % 4), RULES);
            for (int i = 0; i < halls.size(); i++) {
                var a = halls.get(i).inside();
                assertTrue(Math.max(Math.max(-a.x0(), a.x1()), Math.max(-a.z0(), a.z1())) < 108, "seed " + s + " reaches " + a);
                for (int j = 0; j < i; j++) assertTrue(!a.near(halls.get(j).inside(), 1) || halls.get(i).parent() == j || halls.get(j).parent() == i,
                        "seed " + s + ": " + halls.get(i) + " touches " + halls.get(j));
                if (i > 0) assertTrue(!a.near(halls.get(halls.get(i).parent()).inside(), 0), "seed " + s + ": no wall between " + halls.get(i) + " and its parent");
            }
        }
    }

    /** A side room taken out again closes its doorway, and nobody else's. */
    @Test
    void aSideRoomCanBeLeftOut() {
        for (long s = 0; s < 300; s++) {
            List<Room> halls = TrialHalls.grow(s, (int) (s % 4), RULES), left = halls;
            for (int i = halls.size() - 1; i > 0; i--) if (halls.get(i).kind().side()) left = TrialHalls.without(left, i);
            assertTrue(left.stream().noneMatch(r -> r.kind().side()), "seed " + s);
            assertEquals(left.size() - 1, left.stream().mapToInt(r -> r.exits().size()).sum(), "seed " + s + ": a doorway for every room but the first");
        }
    }

    /** From every chamber's way in, a step at a time: its core, its vault, every way out of it, and out of the bottom of it again. */
    @Test
    void everyFloorIsWalked() {
        for (Chamber c : Chamber.values())
            for (int salt = 0; salt < 200; salt++) walk(new Room(Kind.CHAMBER, c, 0, 0, 0, 0, 0, salt * 37, new ArrayList<>()));
        for (Kind k : Kind.values()) if (k != Kind.CHAMBER && k != Kind.WELL && k != Kind.STAIR) walk(new Room(k, null, 0, 0, 0, 0, 0, 5, new ArrayList<>()));
    }

    private static void walk(Room r) {
        int h = r.half(), n = r.len();
        boolean[][] seen = new boolean[2 * h + 1][n];
        ArrayDeque<int[]> open = new ArrayDeque<>();
        for (int u = -1; u <= 1; u++) {
            assertEquals(0, TrialHalls.floor(r, u, 0), r + " way in");
            seen[u + h][0] = true;
            open.add(new int[] {u, 0});
        }
        while (!open.isEmpty()) {
            int[] p = open.poll();
            int f = TrialHalls.floor(r, p[0], p[1]);
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int u = p[0] + d[0], v = p[1] + d[1], g = TrialHalls.floor(r, u, v);
                if (g == TrialHalls.ROCK || seen[u + h][v] || Math.abs(g - f) > 1) continue;
                seen[u + h][v] = true;
                open.add(new int[] {u, v});
            }
        }
        for (Exit e : TrialHalls.ways(r)) {
            int[] in = TrialHalls.turn(e.turn(), 0, -1);
            for (int k = -1; k <= 1; k++) {
                int[] along = TrialHalls.turn(e.turn(), k, 0);
                int u = e.u() + in[0] + along[0], v = e.v() + in[1] + along[1];
                assertEquals(e.y(), TrialHalls.floor(r, u, v), r + " way out " + e);
                assertTrue(seen[u + h][v], r + ": no way to " + e);
            }
        }
        for (int u = -h; u <= h; u++)
            for (int v = 0; v < n; v++) {
                int f = TrialHalls.floor(r, u, v);
                if (f == TrialHalls.ROCK) continue;
                assertTrue(f >= -r.low() && (seen[u + h][v] || r.kind() == Kind.CHAMBER && r.chamber() == Chamber.CAVERN), r + ": (" + u + ", " + v + ") is cut off");
                assertTrue(TrialHalls.ceiling(r, u, v) - f >= 4, r + ": no headroom at " + u + ", " + v);
            }
        if (r.chamber() == null) return;
        Chamber c = r.chamber();
        assertEquals(TrialHalls.coreFloor(c), TrialHalls.floor(r, 0, c.coreV()), c + " core");
        assertEquals(TrialHalls.vaultFloor(c), TrialHalls.floor(r, 0, c.vaultV()), c + " vault");
        assertTrue(seen[h][c.coreV()] && seen[h][c.vaultV()], c + ": core or vault out of reach");
        // creatures come in where there is floor within four of the core's
        int all = 0, good = 0;
        for (int u = -c.reach; u <= c.reach; u++)
            for (int w = -c.reach; w <= c.reach; w++) {
                if (Math.hypot(u, w) > c.reach || Math.hypot(u, w) < 3) continue;
                all++;
                int f = TrialHalls.floor(r, u, w + c.coreV());
                if (f != TrialHalls.ROCK && Math.abs(f - TrialHalls.coreFloor(c)) <= 4) good++;
            }
        assertTrue(good > all * 0.85, c + ": only " + good + " of " + all + " cells of its ring are floor");
    }
}
