package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.dragon.BurnPattern.Mark;
import org.junit.jupiter.api.Test;

class BurnPatternTest {
    private static final BurnPattern.Params P = BurnPattern.Params.DEFAULT;
    private static final double R = 64;

    private static Mark at(long key, int x, int z) {
        double u = Math.hypot(x + 0.5, z + 0.5) / R;
        double depth = Math.max(0, Math.min(1, (1 - u) * 5 + 0.5));
        return BurnPattern.mark(key, x + 0.5, z + 0.5, u, depth, P);
    }

    @Test
    void theCoreIsBurntAndOutsideTheZoneIsUntouched() {
        for (long key = 1; key < 20; key++) {
            int burnt = 0;
            for (int x = -4; x <= 4; x++)
                for (int z = -4; z <= 4; z++) if (at(key, x, z) == Mark.SCORCHED) burnt++;
            assertTrue(burnt > 70, "core of key " + key + ": " + burnt + "/81 scorched");
            assertEquals(Mark.NONE, BurnPattern.mark(key, 100, 0, 1.6, 0, P));
        }
    }

    @Test
    void theBurnRunsInStreaksAwayFromThePerchNotInBlotches() {
        // Walking out along rays the mark changes seldom; walking round circles it changes often.
        int along = 0, round = 0, alongSteps = 0, roundSteps = 0;
        for (long key = 1; key < 12; key++) {
            for (int k = 0; k < 64; k++) {
                double a = k * Math.PI * 2 / 64;
                Mark last = null;
                for (double d = 0.3 * R; d < 0.8 * R; d += 1) {
                    Mark m = at(key, (int) Math.floor(Math.cos(a) * d), (int) Math.floor(Math.sin(a) * d));
                    if (last != null && m != last) along++;
                    last = m;
                    alongSteps++;
                }
            }
            for (double d = 0.3 * R; d < 0.8 * R; d += 4) {
                Mark last = null;
                for (double s = 0; s < Math.PI * 2 * d; s += 1) {
                    double a = s / d;
                    Mark m = at(key, (int) Math.floor(Math.cos(a) * d), (int) Math.floor(Math.sin(a) * d));
                    if (last != null && m != last) round++;
                    last = m;
                    roundSteps++;
                }
            }
        }
        double perAlong = along / (double) alongSteps, perRound = round / (double) roundSteps;
        assertTrue(perRound > perAlong * 1.5, "changes per block: along the rays " + perAlong + ", round the circles " + perRound);
    }

    @Test
    void theRimIsBleachedAndTheFansLeaveRoomBetweenThem() {
        int rim = 0, rimN = 0, mid = 0, midN = 0;
        for (long key = 1; key < 12; key++)
            for (int k = 0; k < 360; k++) {
                double a = Math.toRadians(k);
                Mark r = at(key, (int) Math.floor(Math.cos(a) * 0.9 * R), (int) Math.floor(Math.sin(a) * 0.9 * R));
                if (r == Mark.BLEACHED) rim++;
                rimN++;
                Mark m = at(key, (int) Math.floor(Math.cos(a) * 0.5 * R), (int) Math.floor(Math.sin(a) * 0.5 * R));
                if (m == Mark.SCORCHED || m == Mark.CRUSTED) mid++;
                midN++;
            }
        assertTrue(rim > rimN * 0.4, "bleached rim " + rim + "/" + rimN);
        assertTrue(mid > midN * 0.15 && mid < midN * 0.85, "burnt at half radius " + mid + "/" + midN);
    }

    @Test
    void smoothingLeavesNoLoneBlocks() {
        long key = 7;
        BurnPattern.Field f = (x, z) -> at(key, x, z);
        int lone = 0;
        for (int x = -70; x <= 70; x++)
            for (int z = -70; z <= 70; z++) {
                Mark m = BurnPattern.smoothed(f, x, z);
                boolean alone = true;
                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                    if (BurnPattern.smoothed(f, x + d[0], z + d[1]) == m) alone = false;
                if (alone) lone++;
            }
        assertTrue(lone < 20, lone + " lone blocks");
    }

    @Test
    void aSmallNestsBurnStaysNearItAndRunsFarthestWhereItsDragonComesIn() {
        for (long key = 1; key <= 20; key++) {
            int before = 0, behind = 0;
            for (int x = -64; x <= 64; x++)
                for (int z = -64; z <= 64; z++) {
                    double u = Math.hypot(x, z) / 64;
                    if (BurnPattern.small(key, x, z, u, 1, 0, 0.5, P) == Mark.NONE) continue;
                    assertTrue(u < 0.75, "burnt at " + x + " " + z);
                    if (x > 0) before++;
                    else behind++;
                }
            assertTrue(before > behind * 1.3, before + " before, " + behind + " behind");
            assertEquals(Mark.SCORCHED, BurnPattern.small(key, 4, 0, 4 / 64.0, 1, 0, 0.5, P));
            assertEquals(Mark.NONE, BurnPattern.small(key, 4, 0, 4 / 64.0, 1, 0, 0, P));
        }
    }
}
