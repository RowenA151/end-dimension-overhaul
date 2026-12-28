package io.github.rowena151.endoverhaul.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

/** The side rooms of a Threshold Stronghold: whatever the seed, they fit round the hall and each other. */
class StrongholdPlanTest {
    /** The hall's outer walls: x0, z0, x1, z1. */
    private static final int[][] HALL = {{9, 0, 13, 20}, {3, 21, 19, 31}, {6, 31, 16, 37}, {4, 37, 18, 49}};

    /** Whether two boxes share more than a wall. */
    private static boolean overlap(int[] a, int[] b) {
        return a[0] < b[2] && b[0] < a[2] && a[1] < b[3] && b[1] < a[3];
    }

    @Test
    void everyPlanFits() {
        for (StrongholdKind kind : StrongholdKind.values()) {
            Set<List<StrongholdPlan.Placed>> plans = new HashSet<>();
            for (long seed = 0; seed < 20_000; seed++) {
                List<StrongholdPlan.Placed> rooms = StrongholdPlan.of(seed, kind, 0.8, 2);
                String what = kind + " " + seed + ": " + rooms;
                assertTrue(rooms.size() >= 2 && rooms.size() <= 4, what);
                assertEquals(rooms.size(), rooms.stream().map(StrongholdPlan.Placed::room).distinct().count(), what);
                StrongholdPlan.Room needed = StrongholdPlan.needed(kind);
                assertTrue(needed == null || rooms.stream().anyMatch(p -> p.room() == needed), what);
                assertTrue(rooms.stream().filter(p -> p.slot() == StrongholdPlan.Slot.STOREROOM).count() <= 1, what);
                for (StrongholdPlan.Placed p : rooms) {
                    int[] w = p.walls(), flat = {w[0], w[2], w[3], w[5]};
                    for (int[] h : HALL) assertFalse(overlap(flat, h), what);
                    // its passage ends at its own near wall and the hall's, in a row both have open
                    int[] way = p.passage();
                    assertEquals(p.east() ? w[0] : w[3], p.east() ? way[1] : way[0], what);
                    assertTrue(p.door() > w[2] && p.door() < w[5] && p.slot().opens(p.door()), what);
                    int[] walk = {way[0], p.door() - 1, way[1], p.door() + 1};
                    for (StrongholdPlan.Placed o : rooms) {
                        if (o == p) continue;
                        int[] v = o.walls();
                        assertFalse(overlap(flat, new int[] {v[0], v[2], v[3], v[5]}), what);
                        assertFalse(overlap(walk, new int[] {v[0], v[2], v[3], v[5]}), what);
                    }
                    for (int[] h : HALL) assertFalse(overlap(walk, h), what);
                    assertTrue(w[0] >= -14 && w[3] <= 36 && w[2] >= 0 && w[5] <= 49, what); // inside the piece's box, its rock skin too
                }
                assertEquals(rooms, StrongholdPlan.load(StrongholdPlan.save(rooms)), what);
                plans.add(rooms);
            }
            assertTrue(plans.size() > 200, kind + ": only " + plans.size() + " different plans");
        }
        assertEquals(StrongholdPlan.of(7, StrongholdKind.CAMP, 0.8, 2), StrongholdPlan.of(7, StrongholdKind.CAMP, 0.8, 2));
    }

    @Test
    void roomsAreLeftOutOnlyAsFarAsAsked() {
        for (long seed = 0; seed < 500; seed++) {
            assertEquals(4, StrongholdPlan.of(seed, StrongholdKind.CAMP, 1, 0).size());
            assertEquals(0, StrongholdPlan.of(seed, StrongholdKind.CAMP, 0, 0).size());
            assertEquals(3, StrongholdPlan.of(seed, StrongholdKind.HOLD, 0, 3).size());
            assertEquals(List.of(StrongholdPlan.Room.CELLS), StrongholdPlan.of(seed, StrongholdKind.STUDY, 0, 0).stream().map(StrongholdPlan.Placed::room).toList());
        }
    }

    @Test
    void kindsComeByTheirShares() {
        Map<StrongholdKind, Integer> n = new EnumMap<>(StrongholdKind.class);
        SplittableRandom r = new SplittableRandom(1);
        for (int i = 0; i < 100_000; i++) n.merge(StrongholdKind.pick(r.nextDouble(), 40, 25, 25, 10), 1, Integer::sum);
        assertEquals(40_000, n.get(StrongholdKind.CAMP), 800);
        assertEquals(25_000, n.get(StrongholdKind.SEALED), 800);
        assertEquals(25_000, n.get(StrongholdKind.HOLD), 800);
        assertEquals(10_000, n.get(StrongholdKind.STUDY), 800);
        assertEquals(StrongholdKind.CAMP, StrongholdKind.pick(0.5, 0, 0, 0, 0));
        assertEquals(StrongholdKind.STUDY, StrongholdKind.pick(0.999, 0, 0, 0, 1));
        assertEquals(StrongholdKind.HOLD, StrongholdKind.pick(0, 1, 0, 1, 1));
    }
}
