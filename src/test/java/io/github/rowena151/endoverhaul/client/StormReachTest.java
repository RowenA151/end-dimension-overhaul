package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How far off the storm is drawn: near in a close fog, far otherwise, and never from one to the other at once. */
class StormReachTest {
    @Test
    void theStormDrawsInAndOpensByDegrees() {
        for (float over = 0; over <= 1; over += 0.25F) {
            float last = StormBoxes.reach(691, 30, 120, over);
            for (float fog = 31; fog <= 200; fog++) {
                float now = StormBoxes.reach(691, fog, 120, over);
                assertTrue(now >= last - 0.01F && now < last * 1.09F, "from " + last + " to " + now + " at a fog of " + fog + ", over the veil " + over);
                last = now;
            }
        }
    }

    @Test
    void aCloseFogDrawsItInButNotFromOverTheVeil() {
        assertEquals(90, StormBoxes.reach(691, 60, 120, 0), 1.0E-3);
        assertEquals(691, StormBoxes.reach(691, 120, 120, 0), 1.0E-2);
        assertEquals(691, StormBoxes.reach(691, 60, 120, 1), 1.0E-2);
        assertEquals(691, StormBoxes.reach(691, 60, 0, 0), 1.0E-2);
        assertEquals(40, StormBoxes.reach(40, 30, 120, 0), 1.0E-3);
    }

    @Test
    void itTakesAboutASecondHoweverFastTheFogOpens() {
        float at = 108;
        int builds = 0;
        while (at < 1536 && builds < 100) {
            float next = StormBoxes.ease(at, 1536, 0.15);
            assertTrue(next < at * 1.5F);
            at = next;
            builds++;
        }
        assertEquals(1.05, builds * 0.15, 0.2);
        assertEquals(200, StormBoxes.ease(210, 200, 0.15), 1.0E-3);
    }
}
