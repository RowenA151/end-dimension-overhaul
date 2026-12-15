package io.github.rowena151.endoverhaul.first;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ColonyRuleTest {
    @Test
    void noneBeforeTheirDaysThenOneMorePerDayUpToTheCap() {
        assertEquals(0, ColonyRule.allowed(3 * ColonyRule.DAY - 1, 3, 4));
        assertEquals(1, ColonyRule.allowed(3 * ColonyRule.DAY, 3, 4));
        assertEquals(3, ColonyRule.allowed(5 * ColonyRule.DAY, 3, 4));
        assertEquals(4, ColonyRule.allowed(100 * ColonyRule.DAY, 3, 4));
        assertEquals(0, ColonyRule.allowed(100 * ColonyRule.DAY, 3, 0));
    }
}
