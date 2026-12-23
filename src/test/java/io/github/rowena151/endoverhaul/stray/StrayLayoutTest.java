package io.github.rowena151.endoverhaul.stray;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StrayLayoutTest {
    /** Halls of every shape there is, at the least, usual and greatest arena. */
    private static List<StrayLayout.Plan> plans(int seeds) {
        List<StrayLayout.Plan> out = new ArrayList<>();
        for (int arena : new int[] {8, 12, 20})
            for (int ways = 1; ways <= StrayLayout.Shape.WAYS; ways++)
                for (int sides = 0; sides <= StrayLayout.Shape.SIDES; sides++)
                    for (int arenas = 1; arenas <= StrayLayout.Shape.ARENAS; arenas++)
                        for (long seed = 0; seed < seeds; seed++) out.add(StrayLayout.plan(seed, new StrayLayout.Shape(arena, ways, sides, arenas)));
        return out;
    }

    @Test
    void oneDoorOfThreeLeadsOnAndTheStillOnesBackOrAside() {
        Set<String> ways = new HashSet<>();
        for (StrayLayout.Plan p : plans(30)) {
            StringBuilder way = new StringBuilder();
            for (int room = 0; room < p.arena(); room++) {
                int r = room;
                assertEquals(1, p.doors().stream().filter(d -> d.room() == r && d.to() == StrayLayout.To.ON).count());
                assertEquals(2, p.doors().stream().filter(d -> d.room() == r && !d.draws()).count());
                StrayLayout.Door on = p.doors().stream().filter(d -> d.room() == r && d.to() == StrayLayout.To.ON).findFirst().orElseThrow();
                assertEquals(p.arrival(room + 1), p.leads(on));
                way.append(on.fx()).append(on.fz()).append(p.rooms().get(room).kind());
            }
            for (StrayLayout.Door d : p.doors()) if (d.to() == StrayLayout.To.BACK) assertEquals(p.arrival(0), p.leads(d));
            assertEquals(2, p.doors().stream().filter(d -> d.to() == StrayLayout.To.OUT).count(), "a way out at both ends");
            assertTrue(p.doors().stream().anyMatch(d -> d.room() == p.lastArena() && d.to() == StrayLayout.To.OUT));
            ways.add(way.toString());
        }
        assertTrue(ways.size() > 60, "the way through is nearly always the same: " + ways.size());
    }

    /** Each side room is behind one still door, and its only door leads back before that one. */
    @Test
    void aSideRoomLeadsBackToTheDoorItCameBy() {
        for (StrayLayout.Plan p : plans(20)) {
            assertEquals(p.shape().sides(), p.rooms().stream().filter(r -> r.kind() == StrayLayout.Kind.STORE).count());
            for (int room = p.lastArena() + 1; room < p.rooms().size(); room++) {
                int r = room;
                assertEquals(StrayLayout.Kind.STORE, p.rooms().get(r).kind());
                var in = p.doors().stream().filter(d -> d.to() == StrayLayout.To.ASIDE && d.into() == r).toList();
                assertEquals(1, in.size());
                assertFalse(in.get(0).draws());
                assertEquals(p.arrival(r), p.leads(in.get(0)));
                var out = p.doors().stream().filter(d -> d.room() == r).toList();
                assertEquals(1, out.size());
                assertEquals(StrayLayout.Plan.before(in.get(0)), p.leads(out.get(0)));
            }
        }
    }

    @Test
    void anArenasSideDoorsLeadToEachOther() {
        for (StrayLayout.Plan p : plans(3))
            for (int room = p.arena(); room <= p.lastArena(); room++) {
                int r = room;
                var pair = p.doors().stream().filter(d -> d.room() == r && d.to() == StrayLayout.To.ACROSS).toList();
                assertEquals(2, pair.size());
                assertEquals(StrayLayout.Plan.before(pair.get(1)), p.leads(pair.get(0)));
                assertEquals(StrayLayout.Plan.before(pair.get(0)), p.leads(pair.get(1)));
            }
    }

    @Test
    void everyBlockOfADoorwayIsReadAsThatDoorway() {
        for (StrayLayout.Plan p : plans(10))
            for (StrayLayout.Door d : p.doors())
                for (int side = -1; side <= 1; side++)
                    for (int up = 0; up < 3; up++) assertSame(d, p.doorAt(d.x() + side * d.fz(), d.y() + up, d.z() + side * d.fx()));
    }

    @Test
    void platformsStandClearOfEachOtherOnTheHallsOwnGround() {
        for (StrayLayout.Plan p : plans(40))
            for (int i = 0; i < p.rooms().size(); i++) {
                StrayLayout.Room a = p.rooms().get(i);
                assertTrue(Math.abs(a.x()) + a.r() + 3 <= StrayLayout.WIDTH && a.z() - a.r() - 3 >= -12 && a.z() + a.r() + 3 <= StrayLayout.LENGTH, "hall wider than its ground: " + a);
                for (int j = 0; j < i; j++) {
                    StrayLayout.Room b = p.rooms().get(j);
                    assertTrue(Math.hypot(a.x() - b.x(), a.z() - b.z()) > a.r() + b.r() + 6, "platforms " + a + " and " + b + " can be jumped between");
                }
            }
    }

    /** On every kind of platform: arrival, doors, lamps, pillars and vault stand on it, and one can walk from the arrival to each door, up a block at most. */
    @Test
    void everyPlatformCanBeWalkedFromWhereOneArrivesToItsDoors() {
        Set<StrayLayout.Kind> seen = new HashSet<>();
        for (StrayLayout.Plan p : plans(20))
            for (int i = 0; i < p.rooms().size(); i++) {
                StrayLayout.Room r = p.rooms().get(i);
                if (r.kind() == StrayLayout.Kind.ARENA) continue; // StrayGroundTest walks those
                seen.add(r.kind());
                Set<Long> walls = new HashSet<>();
                for (int[] c : StrayLayout.pillars(r.kind())) {
                    assertTrue(StrayLayout.in(r.kind(), r.r(), c[0], c[1]) > 0.8, r.kind() + " has a pillar over nothing");
                    walls.add(key(c[0], c[1]));
                }
                for (int[] c : StrayLayout.lamps(r.kind())) assertTrue(StrayLayout.in(r.kind(), r.r(), c[0], c[1]) > 0.9 && !walls.contains(key(c[0], c[1])), r.kind() + " has a lamp over nothing");
                StrayLayout.Spot s = p.arrival(i);
                int x = (int) Math.floor(s.x()) - r.x(), z = (int) Math.floor(s.z()) - r.z();
                assertEquals(0, StrayLayout.lie(r.kind(), x, z), "arrives in the floor of " + r.kind());
                assertTrue(sure(r, x, z), "arrives over nothing on " + r.kind());
                Set<Long> been = new HashSet<>(Set.of(key(x, z)));
                ArrayDeque<int[]> next = new ArrayDeque<>(List.of(new int[] {x, z}));
                while (!next.isEmpty()) {
                    int[] q = next.poll();
                    for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        int a = q[0] + d[0], b = q[1] + d[1];
                        if (!sure(r, a, b) || walls.contains(key(a, b)) || Math.abs(StrayLayout.lie(r.kind(), a, b) - StrayLayout.lie(r.kind(), q[0], q[1])) > 1 || !been.add(key(a, b))) continue;
                        next.add(new int[] {a, b});
                    }
                }
                for (StrayLayout.Door d : p.doors()) if (d.room() == i) {
                    int a = d.x() - r.x() + d.fx() * 2, b = d.z() - r.z() + d.fz() * 2;
                    assertEquals(d.y(), r.y() + 1 + StrayLayout.lie(r.kind(), a, b), "a door of " + r.kind() + " stands off its floor");
                    assertTrue(been.contains(key(a, b)), "no way to a door of " + r.kind() + " at " + a + " " + b);
                }
            }
        assertEquals(StrayLayout.Kind.values().length - 1, seen.size(), "kinds seen: " + seen);
    }

    /** Whether a column has floor however ragged the edge. */
    private static boolean sure(StrayLayout.Room r, int x, int z) {
        return StrayLayout.neck(r.kind(), x, z) || StrayLayout.in(r.kind(), r.r(), x, z) > (r.kind() == StrayLayout.Kind.RING || r.kind() == StrayLayout.Kind.SPAN ? 0.9 : 1.8);
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    @Test
    void shapesKeepToTheirSettings() {
        Set<StrayLayout.Shape> seen = new HashSet<>();
        int twice = 0;
        for (long seed = 0; seed < 2000; seed++) {
            StrayLayout.Shape s = StrayLayout.Shape.roll(seed, 12, 2, 3, 1, 2, 0.2);
            assertTrue(s.ways() >= 2 && s.ways() <= 3 && s.sides() >= 1 && s.sides() <= 2);
            if (s.arenas() == 2) twice++;
            seen.add(s);
        }
        assertEquals(8, seen.size());
        assertTrue(twice > 300 && twice < 500, twice + " of 2000 have a second arena");
    }

    @Test
    void hallsKeepToTheirOwnGroundBesideThePockets() {
        for (int spacing : new int[] {256, 512, 4096})
            for (int i : new int[] {0, 1, 7, 255, 256, 300, 700}) {
                int[] m = StrayLayout.middle(i, spacing);
                assertTrue(m[1] + StrayLayout.LENGTH < -8, "hall " + i + " reaches the pockets");
                for (int dx : new int[] {-StrayLayout.WIDTH, 0, StrayLayout.WIDTH})
                    for (int dz : new int[] {-12, 0, StrayLayout.LENGTH}) assertEquals(i, StrayLayout.indexAt(m[0] + dx, m[1] + dz, spacing));
            }
        assertEquals(-1, StrayLayout.indexAt(8, 8, 512), "a pocket is no hall");
        assertEquals(-1, StrayLayout.indexAt(8 + 512 * 3, 8 + 256, 512));
    }

    /** What a platform kept of the one hall it was stands where no door needs the ground, so it is really there. */
    @Test
    void whatIsLeftOfTheHallHasGroundToStandOn() {
        for (long seed = 0; seed < 200; seed++) {
            StrayLayout.Plan p = StrayLayout.plan(seed, new StrayLayout.Shape(13, 3, 2, 1));
            for (int i = 0; i < p.rooms().size(); i++) {
                StrayLayout.Room r = p.rooms().get(i);
                List<int[]> at = new ArrayList<>();
                switch (r.kind()) {
                    case STEPS -> at.addAll(List.of(StrayRooms.SEATS));
                    case SPAN -> at.addAll(List.of(StrayRooms.FALLEN, new int[] {-StrayRooms.FALLEN[0], StrayRooms.FALLEN[1]}));
                    case ROUND -> {
                        for (int[] q : StrayLayout.pillars(r.kind())) {
                            at.add(new int[] {q[0] + Integer.signum(q[0]), q[1]});
                            at.add(new int[] {q[0], q[1] + Integer.signum(q[1])});
                        }
                    }
                    default -> {}
                }
                for (int[] c : at) {
                    assertFalse(StrayDressing.kept(p, i, c[0], c[1]), r + " keeps " + c[0] + ", " + c[1] + " for a door");
                    assertTrue(StrayLayout.in(r.kind(), r.r(), c[0], c[1]) > 0, r + " has no floor at " + c[0] + ", " + c[1]);
                }
            }
        }
    }
}
