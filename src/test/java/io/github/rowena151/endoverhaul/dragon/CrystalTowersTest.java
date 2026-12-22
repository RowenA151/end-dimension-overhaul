package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CrystalTowersTest {
    private static final int[] HEIGHTS = {22, 25, 28, 31, 34, 37, 40, 43, 46, 49};

    @Test
    void theTallestPillarIsTheWatchtower() {
        var kinds = CrystalTowers.kinds(1L, 2L, HEIGHTS, 1, 0.3);
        assertEquals(CrystalTowers.Kind.WATCHTOWER, kinds.get(9));
        assertEquals(1, kinds.stream().filter(k -> k == CrystalTowers.Kind.WATCHTOWER).count());
    }

    @Test
    void ruinsComeAtAboutTheirShare() {
        int ruined = 0, total = 0;
        for (long seed = 0; seed < 200; seed++)
            for (var k : CrystalTowers.kinds(seed, 5L, HEIGHTS, 1, 0.3)) {
                if (k == CrystalTowers.Kind.WATCHTOWER) continue;
                total++;
                if (k == CrystalTowers.Kind.RUINED_STAIR) ruined++;
            }
        double share = ruined / (double) total;
        assertTrue(share > 0.25 && share < 0.35, "ruined share " + share);
        assertTrue(CrystalTowers.kinds(9L, 5L, HEIGHTS, 0, 0.0).stream().allMatch(k -> k == CrystalTowers.Kind.CAGED_LADDER));
    }

    @Test
    void theLadderFacesThePerch() {
        assertArrayEquals(new int[] {-1, 0}, CrystalTowers.faceTowardPerch(40, 3));
        assertArrayEquals(new int[] {0, 1}, CrystalTowers.faceTowardPerch(5, -60));
    }

    @Test
    void theRingStartsOnTheFaceAndHugsTheShaft() {
        List<int[]> ring = CrystalTowers.ring(2, new int[] {1, 0});
        assertArrayEquals(new int[] {3, 0}, ring.get(0));
        for (int[] c : ring) assertTrue(!CrystalTowers.inShaft(c[0], c[1], 2) && CrystalTowers.inShaft(c[0] - Integer.signum(c[0]), c[1], 2)
                || CrystalTowers.inShaft(c[0], c[1] - Integer.signum(c[1]), 2), "a ring cell off the shaft");
    }

    @Test
    void theSpiralClimbsOneAStepToTheLedgeWithTwoHops() {
        int top = 30;
        var steps = CrystalTowers.spiral(3, new int[] {0, -1}, 2, top, 42L);
        assertEquals(top, steps.get(steps.size() - 1)[1], "the last step is not beside the ledge");
        assertEquals(top - 2 + 1, steps.size());
        int hops = 0;
        for (int i = 1; i < steps.size(); i++) {
            int[] a = steps.get(i - 1), b = steps.get(i);
            assertEquals(1, b[1] - a[1], "a rise of more than one");
            int reach = Math.max(Math.abs(b[0] - a[0]), Math.abs(b[2] - a[2]));
            assertTrue(reach <= 2, "a gap wider than a hop");
            if (reach == 2) hops++;
        }
        assertTrue(hops >= 1, "no missing steps");
    }

    @Test
    void everyMissingStepIsAHopClearOfTheShaft() {
        for (int r = 2; r <= 8; r++)
            for (int[] face : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                for (long seed = 0; seed < 50; seed++) {
                    List<int[]> ring = CrystalTowers.ring(r, face);
                    var steps = CrystalTowers.spiral(r, face, 0, 45, seed);
                    int at = 0, hops = 0;
                    for (int i = 1; i < steps.size(); i++) {
                        int[] a = steps.get(i - 1), b = steps.get(i);
                        int on = 1;
                        while (ring.get((at + on) % ring.size())[0] != b[0] || ring.get((at + on) % ring.size())[1] != b[2]) on++;
                        at += on;
                        if (on == 1) continue;
                        hops++;
                        assertEquals(2, on, "two steps missing in a row");
                        assertTrue(CrystalTowers.hops(new int[] {a[0], a[2]}, new int[] {b[0], b[2]}, r), "a hop into the shaft, radius " + r);
                    }
                    assertEquals(2, hops, "missing steps, radius " + r);
                }
    }

    @Test
    void guardsStandEitherSideOfTheLadder() {
        int[][] g = CrystalTowers.guardSpots(2, new int[] {1, 0});
        assertArrayEquals(new int[] {0, 3}, g[0]);
        assertArrayEquals(new int[] {0, -3}, g[1]);
    }

    @Test
    void aBeamEndsAtItsLandingOrACoastShort() {
        for (int rise = 4; rise <= 60; rise++) {
            int n = CrystalTowers.beamSteps(1, rise, 4, 15, 4);
            assertTrue(n > 0, "no beam for a rise to " + rise);
            int end = 1 + n * 4;
            assertTrue(end <= rise + 1 && rise - end <= 4, "a beam to " + rise + " ends at " + end);
        }
        assertEquals(0, CrystalTowers.beamSteps(1, 2, 4, 15, 4), "a beam with nothing to climb");
        assertEquals(0, CrystalTowers.beamSteps(1, 80, 4, 15, 4), "a beam that strands its rider");
    }
}
