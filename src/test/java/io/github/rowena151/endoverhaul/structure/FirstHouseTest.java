package io.github.rowena151.endoverhaul.structure;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class FirstHouseTest {
    private static List<FirstHouse> flat(long seed) {
        return FirstHouse.plan(4, i -> new SplittableRandom(seed * 31 + i).nextDouble(), List.of(), 20, (x, z) -> 0);
    }

    @Test
    void openGroundHoldsTheWholeVillageOffTheCourtAndOffEachOther() {
        for (long seed = 0; seed < 200; seed++) {
            List<FirstHouse> l = flat(seed);
            assertEquals(4, l.size(), "seed " + seed);
            for (FirstHouse h : l) {
                assertTrue(h.x() * h.dx() + h.z() * h.dz() < 0, "a door looks away from the well");
                assertEquals(h, FirstHouse.decode(h.encode(), 0));
                for (int[] c : h.cells()) {
                    double d = Math.hypot(c[0], c[1]);
                    assertTrue(d >= FirstHouse.COURT - 1 && d <= 20, "a house cell " + d + " out");
                }
                for (FirstHouse o : l)
                    if (o != h) for (int[] a : h.cells()) for (int[] b : o.cells())
                        assertTrue(Math.abs(a[0] - b[0]) > 2 || Math.abs(a[1] - b[1]) > 2, "two houses touch, seed " + seed);
            }
        }
    }

    @Test
    void noHouseStandsOnBrokenGround() {
        assertTrue(FirstHouse.plan(4, i -> 0.3, List.of(), 20, (x, z) -> x + z).isEmpty());
        assertTrue(FirstHouse.plan(4, i -> 0.3, List.of(), 20, (x, z) -> -9).isEmpty());
    }
}
