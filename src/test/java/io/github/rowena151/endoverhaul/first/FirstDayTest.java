package io.github.rowena151.endoverhaul.first;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.first.FirstDay.Phase;
import org.junit.jupiter.api.Test;

class FirstDayTest {
    @Test
    void theDayRunsWorkVigilStill() {
        assertEquals(Phase.WORK, FirstDay.phase(0, 1000, 100, 200));
        assertEquals(Phase.WORK, FirstDay.phase(699, 1000, 100, 200));
        assertEquals(Phase.VIGIL, FirstDay.phase(700, 1000, 100, 200));
        assertEquals(Phase.STILL, FirstDay.phase(800, 1000, 100, 200));
        assertEquals(Phase.STILL, FirstDay.phase(999, 1000, 100, 200));
        // Longer than the day: stillness has it first, then the vigil, and nothing breaks.
        assertEquals(Phase.STILL, FirstDay.phase(0, 1000, 5000, 5000));
        assertEquals(Phase.VIGIL, FirstDay.phase(0, 1000, 5000, 0));
    }

    @Test
    void aWellKeepsItsOwnTimeAndItGoesOnEvenly() {
        long t = FirstDay.time(5000, -300, 7000, 9600);
        assertTrue(t >= 0 && t < 9600);
        assertEquals((t + 1) % 9600, FirstDay.time(5001, -300, 7000, 9600));
        int differ = 0;
        for (int i = 1; i <= 20; i++) if (FirstDay.time(5000, -300 + 256 * i, 7000, 9600) != t) differ++;
        assertTrue(differ >= 19, "wells keep the same time");
    }

    @Test
    void theGestureVisitsEveryPlaceOnceARound() {
        for (int n = 1; n <= 7; n++) {
            int[] turns = new int[n];
            for (long now = 12345; now < 12345 + 240; now++) for (int s = 0; s < n; s++) if (FirstDay.turn(now, s, n, 240)) turns[s]++;
            for (int s = 0; s < n; s++) assertEquals(1, turns[s], "place " + s + " of " + n);
        }
    }
}
