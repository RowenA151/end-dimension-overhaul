package io.github.rowena151.endoverhaul.relay;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RelayFillTest {
    @Test
    void onlyAnEmptyStoreLooksEmptyAndOnlyAFullOneFull() {
        assertEquals(0, RelayFill.of(0, 1728));
        assertEquals(1, RelayFill.of(1, 100_000));
        assertEquals(500, RelayFill.of(864, 1728));
        assertEquals(RelayFill.FULL - 1, RelayFill.of(99_999, 100_000));
        assertEquals(RelayFill.FULL, RelayFill.of(1728, 1728));
        assertEquals(RelayFill.FULL, RelayFill.of(5000, 1728)); // the cap was lowered under it
    }

    @Test
    void lampsCountTheQuarters() {
        int[] fills = {0, 1, 249, 250, 500, 750, 999, 1000}, lamps = {0, 1, 1, 2, 3, 4, 4, 4};
        for (int i = 0; i < fills.length; i++) assertEquals(lamps[i], RelayFill.lamps(fills[i]), "at " + fills[i]);
    }

    @Test
    void theLightStandsHigherTheMoreIsStoredAndSettlesOnTheFill() {
        assertEquals(0F, RelayFill.height(0));
        assertEquals(1F, RelayFill.height(RelayFill.FULL), 1e-6);
        for (int f = 1; f < RelayFill.FULL; f++) assertTrue(RelayFill.height(f + 1) > RelayFill.height(f) && RelayFill.height(f) > 0.05F);
        float shown = 0;
        for (int tick = 0; tick < 60; tick++) {
            float next = RelayFill.ease(shown, 700, 1);
            assertTrue(next >= shown && next <= 700);
            shown = next;
        }
        assertEquals(700F, shown);
        assertEquals(300F, RelayFill.ease(300, 900, 0));
        assertTrue(RelayFill.ease(700, 0, 1) < 700);
    }
}
