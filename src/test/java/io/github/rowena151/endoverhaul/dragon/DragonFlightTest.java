package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DragonFlightTest {
    @Test
    void aSteadyCircleStaysLevel() {
        assertEquals(0, DragonFlight.bank(0, 5.0F));
        assertEquals(0, DragonFlight.bank(0, -5.0F));
    }

    @Test
    void aSharpTurnBanksToItsSide() {
        assertEquals(1, DragonFlight.bank(0, 20.0F));
        assertEquals(-1, DragonFlight.bank(0, -20.0F));
    }

    @Test
    void aBankHoldsUntilTheTurnEases() {
        assertEquals(1, DragonFlight.bank(1, 8.0F));
        assertEquals(0, DragonFlight.bank(1, 4.0F));
        // reversing hard swaps sides at once
        assertEquals(-1, DragonFlight.bank(1, -15.0F));
        // reversing gently levels out
        assertEquals(0, DragonFlight.bank(1, -8.0F));
    }

    @Test
    void perchDelaysStayInRange() {
        assertEquals(6000, DragonFlight.perchDelay(6000, 9600, 0.0));
        assertEquals(9600, DragonFlight.perchDelay(6000, 9600, 0.999999));
        int mid = DragonFlight.perchDelay(9600, 6000, 0.5);
        assertTrue(mid >= 6000 && mid <= 9600);
    }
}
