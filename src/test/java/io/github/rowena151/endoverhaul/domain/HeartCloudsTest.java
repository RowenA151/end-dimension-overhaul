package io.github.rowena151.endoverhaul.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HeartCloudsTest {
    private static final HeartClouds.Params P = HeartClouds.Params.DEFAULT;

    @Test
    void cellsDriftOutFromTheHeartAndThinAtTheRadius() {
        long seed = HeartClouds.seed(10, 64, -20);
        int seen = 0;
        for (int t = 0; t < 20000; t += 37)
            for (int i = 0; i < P.cells(); i++) {
                BreathDeck.Cell c = HeartClouds.cell(seed, i, t, P);
                assertTrue(c.distance() <= P.radius() + 1e-6, "past the radius");
                assertTrue(c.weight() >= 0 && c.weight() <= P.density() + 1e-9);
                if (c.life() > 0.98) assertTrue(c.weight() < 0.05, "a cell at the radius is still thick");
                if (c.weight() > 0.3) seen++;
            }
        assertTrue(seen > 100, "the Heart hardly breathes");
        // The same time, the same sky.
        assertEquals(HeartClouds.cell(seed, 3, 1234.5, P), HeartClouds.cell(seed, 3, 1234.5, P));
    }

    @Test
    void feedFadesToNothingAtTheRadius() {
        assertEquals(0.4, HeartClouds.feed(0, P, 0.4), 1e-9);
        assertTrue(HeartClouds.feed(P.radius() / 2, P, 0.4) > 0.1);
        assertEquals(0.0, HeartClouds.feed(P.radius(), P, 0.4), 1e-9);
        assertEquals(0.0, HeartClouds.feed(P.radius() * 3, P, 0.4), 1e-9);
    }
}
