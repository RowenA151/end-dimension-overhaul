package io.github.rowena151.endoverhaul.stray;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StrayLayoutTest {
    @Test
    void oneDoorOfThreeLeadsOnAndTheRestLeadBack() {
        Set<String> ways = new HashSet<>();
        for (long seed = 0; seed < 200; seed++) {
            StrayLayout.Plan p = StrayLayout.plan(seed, 12);
            StringBuilder way = new StringBuilder();
            for (int room = 0; room < StrayLayout.ARENA; room++) {
                int r = room;
                assertEquals(1, p.doors().stream().filter(d -> d.room() == r && d.to() == StrayLayout.To.ON).count());
                assertEquals(2, p.doors().stream().filter(d -> d.room() == r && d.to() == StrayLayout.To.BACK).count());
                StrayLayout.Door on = p.doors().stream().filter(d -> d.room() == r && d.to() == StrayLayout.To.ON).findFirst().orElseThrow();
                assertEquals(p.arrival(room + 1), p.leads(on));
                assertTrue(on.draws());
                way.append(on.fx()).append(on.fz());
            }
            for (StrayLayout.Door d : p.doors()) if (d.to() == StrayLayout.To.BACK) {
                assertEquals(p.arrival(0), p.leads(d));
                assertFalse(d.draws());
            }
            assertEquals(2, p.doors().stream().filter(d -> d.to() == StrayLayout.To.OUT).count(), "a way out at both ends");
            ways.add(way.toString());
        }
        assertTrue(ways.size() > 20, "the way through is nearly always the same: " + ways);
    }

    @Test
    void theArenasSideDoorsLeadToEachOther() {
        StrayLayout.Plan p = StrayLayout.plan(5, 12);
        var pair = p.doors().stream().filter(d -> d.to() == StrayLayout.To.ACROSS).toList();
        assertEquals(2, pair.size());
        assertEquals(StrayLayout.Plan.before(pair.get(1)), p.leads(pair.get(0)));
        assertEquals(StrayLayout.Plan.before(pair.get(0)), p.leads(pair.get(1)));
    }

    @Test
    void everyBlockOfADoorwayIsReadAsThatDoorway() {
        for (int arena : new int[] {8, 12, 20})
            for (long seed = 0; seed < 40; seed++) {
                StrayLayout.Plan p = StrayLayout.plan(seed, arena);
                for (StrayLayout.Door d : p.doors())
                    for (int side = -1; side <= 1; side++)
                        for (int up = 0; up < 3; up++) assertSame(d, p.doorAt(d.x() + side * d.fz(), d.y() + up, d.z() + side * d.fx()));
            }
    }

    @Test
    void platformsStandClearOfEachOtherAndArrivalsOnTheirOwn() {
        for (int arena : new int[] {8, 12, 20})
            for (long seed = 0; seed < 40; seed++) {
                StrayLayout.Plan p = StrayLayout.plan(seed, arena);
                for (int i = 0; i < StrayLayout.ROOMS; i++) {
                    StrayLayout.Room a = p.rooms().get(i);
                    StrayLayout.Spot s = p.arrival(i);
                    assertTrue(Math.hypot(s.x() - a.x(), s.z() - a.z()) < a.r() - 1);
                    assertTrue(Math.abs(a.x()) + a.r() + 3 <= 40 && a.z() + a.r() + 3 <= StrayLayout.LENGTH, "hall wider than its ground");
                    for (int j = 0; j < i; j++) {
                        StrayLayout.Room b = p.rooms().get(j);
                        assertTrue(Math.hypot(a.x() - b.x(), a.z() - b.z()) > a.r() + b.r() + 6, "platforms " + i + " and " + j + " can be jumped between");
                    }
                }
                int[] v = p.vault();
                assertTrue(Math.hypot(v[0] - p.rooms().get(3).x(), v[2] - p.rooms().get(3).z()) >= 3);
            }
    }

    @Test
    void hallsKeepToTheirOwnGroundBesideThePockets() {
        for (int spacing : new int[] {256, 512, 4096})
            for (int i : new int[] {0, 1, 7, 255, 256, 300, 700}) {
                int[] m = StrayLayout.middle(i, spacing);
                assertTrue(m[1] + StrayLayout.LENGTH < -8, "hall " + i + " reaches the pockets");
                for (int dx : new int[] {-40, 0, 40}) for (int dz : new int[] {-12, 0, StrayLayout.LENGTH}) assertEquals(i, StrayLayout.indexAt(m[0] + dx, m[1] + dz, spacing));
            }
        assertEquals(-1, StrayLayout.indexAt(8, 8, 512), "a pocket is no hall");
        assertEquals(-1, StrayLayout.indexAt(8 + 512 * 3, 8 + 256, 512));
    }
}
