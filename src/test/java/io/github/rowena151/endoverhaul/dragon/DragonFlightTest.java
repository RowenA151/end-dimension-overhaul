package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DragonFlightTest {
    @Test
    void perchDelaysStayInRange() {
        assertEquals(6000, DragonFlight.perchDelay(6000, 9600, 0.0));
        assertEquals(9600, DragonFlight.perchDelay(6000, 9600, 0.999999));
        int mid = DragonFlight.perchDelay(9600, 6000, 0.5);
        assertTrue(mid >= 6000 && mid <= 9600);
    }
}
