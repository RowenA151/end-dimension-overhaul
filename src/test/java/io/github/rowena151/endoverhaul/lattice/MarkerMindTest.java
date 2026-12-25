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
