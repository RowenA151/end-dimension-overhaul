package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DomainLifeTest {
    @Test
    void bloomPowerFallsFromFifteenAtTheCentreToOneAtTheEdge() {
        assertEquals(15, DomainLife.bloomPower(0, 1000));
        assertEquals(1, DomainLife.bloomPower(1000, 1000));
        assertEquals(8, DomainLife.bloomPower(500, 1000));
        int last = 15;
        for (int d = 0; d <= 1000; d += 10) {
            int p = DomainLife.bloomPower(d, 1000);
            assertTrue(p <= last && p >= 1, "power rose or left 1..15 at " + d);
            last = p;
        }
    }

    @Test
    void bloomPowerIsNoneOutsideADomain() {
        assertEquals(0, DomainLife.bloomPower(1000.5, 1000));
        assertEquals(0, DomainLife.bloomPower(5000, 1000));
        assertEquals(0, DomainLife.bloomPower(0, 0));
    }

    @Test
    void theTideAddsUpToItsBonusAndNeverPastFifteen() {
        assertEquals(8, DomainLife.withTide(8, 0, 2));
        assertEquals(9, DomainLife.withTide(8, 0.5, 2));
        assertEquals(10, DomainLife.withTide(8, 1, 2));
        assertEquals(15, DomainLife.withTide(14, 1, 2));
        assertEquals(15, DomainLife.withTide(15, 1, 2));
        assertEquals(0, DomainLife.withTide(0, 1, 2), "the tide opened a bloom outside a domain");
        assertEquals(3, DomainLife.withTide(1, 7, 2), "the tide fraction was not clamped");
    }

    @Test
    void lushnessIsFullAtTheCentreThinAtTheEdgeAndNoneOutside() {
        assertEquals(1.0, DomainLife.lushness(0, 800, 0.35), 1e-9);
        assertEquals(0.35, DomainLife.lushness(800, 800, 0.35), 1e-9);
        assertEquals(0.675, DomainLife.lushness(400, 800, 0.35), 1e-9);
        assertEquals(0.0, DomainLife.lushness(801, 800, 0.35), 1e-9);
        assertEquals(0.0, DomainLife.lushness(10, 0, 0.35), 1e-9);
        double last = 1;
        for (int d = 0; d <= 800; d += 8) {
            double l = DomainLife.lushness(d, 800, 0.35);
            assertTrue(l <= last + 1e-12, "lushness rose away from the centre");
            last = l;
        }
    }

    @Test
    void aWildDragonReturnsOnlyAfterReturnDaysUnwatchedAndWhenOn() {
        long days7 = 7 * 24000L;
        assertTrue(DomainLife.wildReturnDue(true, days7, days7, false));
        assertTrue(!DomainLife.wildReturnDue(true, days7 - 1, days7, false), "returned before returnDays");
        assertTrue(!DomainLife.wildReturnDue(true, days7 * 2, days7, true), "returned with a player at the nest");
        assertTrue(!DomainLife.wildReturnDue(false, days7 * 2, days7, false), "returned with returns off");
        assertTrue(DomainLife.wildReturnDue(true, 0, 0, false), "returnDays 0 must return at once");
    }
}
