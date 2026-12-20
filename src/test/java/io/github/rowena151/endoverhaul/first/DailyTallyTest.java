package io.github.rowena151.endoverhaul.first;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DailyTallyTest {
    @Test
    void takesUpToTheCapThenNothingUntilTheDayIsOut() {
        DailyTally t = new DailyTally();
        for (int i = 0; i < 3; i++) assertTrue(t.take(1000 + i, 3));
        assertFalse(t.take(1010, 3));
        assertFalse(t.take(1000 + DailyTally.DAY - 1, 3));
        assertTrue(t.take(1000 + DailyTally.DAY, 3), "a new day takes again");
        assertEquals(1, t.taken());
    }

    @Test
    void aZeroCapTakesNoneAndABackwardsClockStartsAFreshDay() {
        DailyTally t = new DailyTally();
        assertFalse(t.take(5, 0));
        DailyTally u = new DailyTally();
        u.load(50_000, 3);
        assertFalse(u.take(50_100, 3));
        assertTrue(u.take(10, 3), "a clock set back starts a new day");
    }

    @Test
    void fullLooksWithoutCounting() {
        DailyTally t = new DailyTally();
        assertFalse(t.full(100, 2));
        assertTrue(t.full(100, 0));
        t.take(100, 2);
        t.take(101, 2);
        assertTrue(t.full(102, 2));
        assertEquals(2, t.taken());
        assertFalse(t.full(100 + DailyTally.DAY, 2), "a new day has room");
        assertFalse(t.full(50, 2), "a clock set back has room");
    }
}
