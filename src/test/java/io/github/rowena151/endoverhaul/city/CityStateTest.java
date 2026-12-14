package io.github.rowena151.endoverhaul.city;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CityStateTest {
    private static final long TEN_DAYS = 10 * 24000L;

    @Test
    void theRegistryPicksTheState() {
        assertEquals(CityState.DECAYING, CityState.choose(false, false, 0, TEN_DAYS), "the Wastes decay");
        assertEquals(CityState.DOMAIN, CityState.choose(true, false, 0, TEN_DAYS), "a living domain preserves");
        assertEquals(CityState.DOMAIN, CityState.choose(true, true, TEN_DAYS - 1, TEN_DAYS), "still decaying when it generates");
        assertEquals(CityState.DECAYING, CityState.choose(true, true, TEN_DAYS, TEN_DAYS), "long dead");
    }

    @Test
    void rollsAreStableAndSpread() {
        assertEquals(CityState.roll(42, 10, 70, -5, 0), CityState.roll(42, 10, 70, -5, 0));
        assertNotEquals(CityState.roll(42, 10, 70, -5, 0), CityState.roll(42, 10, 70, -5, 1), "salts are independent");
        int under = 0, n = 20000;
        for (int i = 0; i < n; i++) {
            double r = CityState.roll(7, i % 37, i / 37 % 50, i / 1850, 0);
            assertTrue(r >= 0 && r < 1);
            if (r < 0.3) under++;
        }
        assertEquals(0.3, under / (double) n, 0.02);
    }
}
