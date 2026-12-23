package io.github.rowena151.endoverhaul.anim.motion;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CrewMotionTest {
    @Test
    void limbsJerkNowAndThenAndSeldomTogether() {
        int any = 0, both = 0, all = 0;
        for (int seed = 1; seed < 40; seed++) {
            float last = CrewMotion.jerk(0, seed * 7919, CrewMotion.LEFT);
            for (float t = 0; t < 60; t += 0.01F) {
                float l = CrewMotion.jerk(t, seed * 7919, CrewMotion.LEFT), r = CrewMotion.jerk(t, seed * 7919, CrewMotion.RIGHT);
                assertTrue(Math.abs(l) <= 1.0001F);
                assertTrue(Math.abs(l - last) < 0.2F, "it leaps at " + t);
                last = l;
                all++;
                if (l != 0) any++;
                if (l != 0 && r != 0) both++;
            }
        }
        assertTrue(any > all / 20 && any < all / 3, any + " of " + all);
        assertTrue(both < any / 3, both + " of " + any);
    }

    @Test
    void aSlackLimbDropsHangsAndIsTakenUpAgain() {
        assertEquals(0, CrewMotion.slack(0, 1.7F));
        assertEquals(1, CrewMotion.slack(0.8F, 1.7F));
        assertEquals(0, CrewMotion.slack(1.7F, 1.7F));
        assertTrue(Math.abs(CrewMotion.swing(3)) < 1 && Math.abs(CrewMotion.swing(0.25F)) > 15);
    }
}
