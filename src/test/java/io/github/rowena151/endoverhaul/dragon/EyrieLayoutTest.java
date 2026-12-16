package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EyrieLayoutTest {
    @Test
    void nestIsACircleRoundThePerch() {
        assertTrue(EyrieLayout.inNest(10, 66, 0, 56, 26));
        assertFalse(EyrieLayout.inNest(0, 20, 0, 56, 26));
        assertFalse(EyrieLayout.inNest(0, 56, 0, 56, 0));
    }

    @Test
    void spireStandsBetweenPortalAndPerch() {
        int[] s = EyrieLayout.spire(100, 200, 18);
        assertArrayEquals(new int[] {100, 218}, s);
    }

    @Test
    void enhancedGroveDoublesOnlyOnTheEyrieIsland() {
        assertEquals(2.0, EyrieLayout.groveFactor(50, 0, 0, 0, 180, 2.0));
        assertEquals(1.0, EyrieLayout.groveFactor(500, 0, 0, 0, 180, 2.0));
        assertEquals(0.5, EyrieLayout.boost(0.25, 2.0), 1e-9);
        assertEquals(1.0, EyrieLayout.boost(0.8, 2.0), 1e-9);
    }

    @Test
    void theEnhancedGroveDrawsEmberFall() {
        assertEquals(1.5, EyrieLayout.weatherWeight("ember_fall", true, 1.5), 1e-9);
        assertEquals(1.0, EyrieLayout.weatherWeight("ember_fall", false, 1.5), 1e-9);
        assertEquals(1.0, EyrieLayout.weatherWeight("dragon_storm", true, 1.5), 1e-9);
        assertEquals(0.0, EyrieLayout.weatherWeight("ember_fall", true, -2), 1e-9);
    }
}
