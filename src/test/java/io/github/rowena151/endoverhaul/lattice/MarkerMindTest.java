package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MarkerMindTest {
    private static final MarkerMind.Rules R = MarkerMind.Rules.DEFAULT;

    private static void run(MarkerMind m, double seconds, double off) {
        for (int i = 0; i < Math.round(seconds * 60); i++) m.step(1 / 60.0, off, 20, R);
    }

    @Test
    void itGoesWhenLookedAtAndComesBackWhenNot() {
        MarkerMind m = new MarkerMind();
        assertEquals(0, m.there());
        run(m, 2, 60);
        assertEquals(1, m.there());
        run(m, 1.4, 5);
        assertEquals(1, m.there(), "it bears a glance");
        run(m, 1, 5);
        assertEquals(0, m.there());
        run(m, 30, 5);
        assertEquals(0, m.there(), "it stays gone while watched for");
        run(m, 2.5, 60);
        assertEquals(1, m.there());
    }

    @Test
    void aClockSetBackALittleIsNoNewRide() {
        assertEquals(0.05, MarkerMind.between(100, 101), 1e-9);
        assertEquals(0, MarkerMind.between(101, 100));
        assertEquals(0, MarkerMind.between(110, 100));
        assertTrue(Double.isNaN(MarkerMind.between(Double.NaN, 100)));
        assertTrue(Double.isNaN(MarkerMind.between(100, 200)));
        assertTrue(Double.isNaN(MarkerMind.between(200, 100)));
    }

    @Test
    void withNoPatienceItGoesAtOnce() {
        MarkerMind m = new MarkerMind();
        run(m, 2, 60);
        for (int i = 0; i < 60; i++) m.step(1 / 60.0, 5, 20, new MarkerMind.Rules(0, 9, 0.35, 0.7, 0.9, 11, 1.9));
        assertEquals(0, m.there());
    }

    @Test
    void itsGazeStraysThenIsBackOnTheTraveller() {
        MarkerMind m = new MarkerMind();
        run(m, 1, 60);
        assertTrue(m.gazeX() > 0.5);
        run(m, 1.5, 60);
        assertEquals(0, m.gazeX());
        assertEquals(0, m.gazeY());
        run(m, 9.5, 60); // straying again
        assertTrue(m.gazeX() > 0.5);
        run(m, 0.1, 5);
        assertEquals(0, m.gazeX(), "looked at, it looks back");
    }
}
