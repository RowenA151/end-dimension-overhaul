package io.github.rowena151.endoverhaul.dragon;

import static io.github.rowena151.endoverhaul.dragon.DragonMood.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DragonMoodTest {
    private static DragonMood at(boolean curled, double near) {
        return DragonMood.of(true, true, curled, false, near, 16);
    }

    @Test
    void itTakesAVisitorByHowNearTheyCome() {
        assertEquals(ASLEEP, at(true, -1));
        assertEquals(REST_WATCH, at(true, 40));
        assertEquals(ALERT, at(false, 40));
        assertEquals(WARN, at(true, 10));
        assertEquals(WARN, at(false, 10));
    }

    @Test
    void aHushKeepsItAsleepAndABlowWakesItsTemper() {
        assertEquals(ASLEEP, DragonMood.of(true, true, true, true, 5, 16));
        assertEquals(FIGHTING, DragonMood.of(false, true, true, false, -1, 16));
        assertEquals(ALERT, DragonMood.of(true, false, false, false, 5, 16));
    }

    @Test
    void itsHeadFollowsUntilTheyAreBehindIt() {
        assertEquals(90, Gaze.side(0, 90, false), 0.01);
        assertEquals(-20, Gaze.side(350, 330, false), 0.01);
        assertEquals(20, Gaze.side(350, 10, false), 0.01);
        assertEquals(140, Gaze.side(0, 140, true), 0.01);
        assertEquals(0, Gaze.side(0, 140, false), 0.01);
        assertEquals(0, Gaze.side(0, 170, true), 0.01);
    }
}
