package io.github.rowena151.endoverhaul.skylife;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.Test;

class HeadingTest {
    private static final Heading.Params P = new Heading.Params(0.3, 1.2, 4, 0.8, 50, 48);

    private static Heading gliding() {
        Heading h = Heading.STILL;
        for (int i = 0; i < 100; i++) h = h.step(1.2, 0, 10);
        return h;
    }

    @Test
    void oneWhoHangsStillGetsWhatTheyAlwaysDid() {
        assertEquals(1, Heading.STILL.tries(P));
        assertTrue(Heading.STILL.counts(P, -150, 0));
        assertEquals(Math.PI, Heading.STILL.bearing(P, 0, 0.5));
    }

    @Test
    void aGliderGetsMoreTriesMostlyAhead() {
        Heading h = gliding();
        assertEquals(4, h.tries(P), 0.01);
        Random r = new Random(1);
        int ahead = 0;
        for (int i = 0; i < 1000; i++) if (Math.cos(h.bearing(P, r.nextDouble(), r.nextDouble())) > 0) ahead++;
        assertTrue(ahead > 850 && ahead < 950, ahead + " of 1000 ahead");
    }

    @Test
    void aSchoolLeftBehindNoLongerCounts() {
        Heading h = gliding();
        assertFalse(h.counts(P, -80, 0));
        assertTrue(h.counts(P, -30, 0));
        assertTrue(h.counts(P, 140, 20));
    }

    @Test
    void aTeleportIsNoFlight() {
        assertEquals(Heading.STILL, gliding().step(500, 0, 10));
        assertFalse(Heading.STILL.step(500, 0, 10).moving(P));
    }
}
