package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The shape of a Ragwing's nest, over many seeds and every radius the config allows. */
class RagwingNestTest {
    private interface Each { void nest(RagwingNest.Plan plan, int radius); }

    private static void all(Each each) {
        for (int radius = 6; radius <= 16; radius++)
            for (long seed = 0; seed < 60; seed++) each.nest(RagwingNest.plan(seed * 7919, radius, 0.18, 5), radius);
    }

    private static boolean rim(RagwingNest.Cell c) {
        return c.kind() == RagwingNest.Kind.BOUGH || c.kind() == RagwingNest.Kind.BONE;
    }

    @Test
    void theSameSeedLaysTheSameNest() {
        assertEquals(RagwingNest.plan(5, 8, 0.18, 5), RagwingNest.plan(5, 8, 0.18, 5));
        assertNotEquals(RagwingNest.plan(5, 8, 0.18, 5), RagwingNest.plan(6, 8, 0.18, 5));
    }

    @Test
    void theMiddleIsBareAndNoCellIsLaidTwice() {
        all((plan, radius) -> {
            Set<Long> seen = new HashSet<>();
            for (var c : plan.cells()) {
                assertTrue(Math.hypot(c.x(), c.z()) > RagwingNest.BARE, "in the middle: " + c);
                assertTrue(Math.hypot(c.x(), c.z()) <= radius + RagwingNest.SPREAD && c.y() >= 0 && c.y() < 9, "far from the nest: " + c);
                assertTrue(seen.add(RagwingNest.key(c.x(), c.y(), c.z())), "twice: " + c);
            }
        });
    }

    @Test
    void theRimClosesRoundItAndIsLowOnlyAtTheWayIn() {
        all((plan, radius) -> {
            boolean[] ground = new boolean[24], high = new boolean[24];
            for (var c : plan.cells()) {
                if (!rim(c)) continue;
                double a = Math.atan2(c.z(), c.x());
                int k = (int) Math.floor((a + Math.PI) / (Math.PI * 2) * 24) % 24;
                if (c.y() == 0) ground[k] = true;
                else high[k] = true;
                assertFalse(c.y() > 0 && RagwingNest.off(a, plan.way()) < RagwingNest.WAY * 0.7, "the way in is blocked: " + c);
            }
            int low = 0, tall = 0;
            for (int k = 0; k < 24; k++) {
                if (ground[k]) low++;
                if (high[k]) tall++;
            }
            assertTrue(low >= 21, "a rim with gaps, radius " + radius + ": " + low + " of 24");
            assertTrue(tall >= 17, "a flat rim, radius " + radius + ": " + tall + " of 24");
        });
    }

    @Test
    void itHoldsWhatItCarriedHome() {
        all((plan, radius) -> assertEquals(1, plan.cells().stream().filter(c -> c.kind() == RagwingNest.Kind.URN).count(), "radius " + radius));
        assertTrue(RagwingNest.plan(3, 8, 0, 0).cells().stream().noneMatch(c -> c.kind() == RagwingNest.Kind.URN || c.kind() == RagwingNest.Kind.HOARD || c.kind() == RagwingNest.Kind.BONE));
    }

    @Test
    void itLeansWithTheHillside() {
        java.util.List<int[]> hill = new java.util.ArrayList<>();
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) if (Math.hypot(x, z) > 6) hill.add(new int[] {x, z, x / 4});
        double[] lean = RagwingNest.lean(hill);
        assertEquals(0.22, lean[0], 0.05);
        assertEquals(0, lean[1], 1e-9);
        assertEquals(0, lean[2], 1e-9);
        assertArrayEquals(new double[3], RagwingNest.lean(java.util.List.of()));
    }

    @Test
    void theFurrowsRunToTheWayInAndNeverUnderTheNest() {
        for (long seed = 0; seed < 60; seed++) {
            double way = RagwingNest.way(seed * 7919);
            assertEquals(RagwingNest.plan(seed * 7919, 8, 0.18, 5).way(), way);
            int torn = 0;
            for (int x = -40; x <= 40; x++)
                for (int z = -40; z <= 40; z++) {
                    if (!RagwingNest.furrow(way, 8, 2, x + 0.5, z + 0.5)) continue;
                    torn++;
                    assertTrue(Math.hypot(x, z) > 11 && Math.hypot(x, z) < 34, "at " + x + " " + z);
                    assertTrue(RagwingNest.off(Math.atan2(z, x), way) < 1.5, "behind the nest: " + x + " " + z);
                }
            assertTrue(torn > 80 && torn < 180, torn + " columns torn");
            assertFalse(RagwingNest.furrow(way, 8, 0, Math.cos(way) * 15, Math.sin(way) * 15));
        }
    }
}
