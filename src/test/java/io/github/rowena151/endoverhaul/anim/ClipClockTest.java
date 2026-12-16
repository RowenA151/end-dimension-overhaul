package io.github.rowena151.endoverhaul.anim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ClipClockTest {
    @Test
    void aChangingSpeedNeverMakesTheClipJumpBack() {
        ClipClock c = new ClipClock();
        c.reset(100);
        double last = 0;
        for (int f = 1; f <= 400; f++) {
            double t = c.advance(100 + f * 0.33, 0.5 + 0.5 * Math.sin(f * 0.7) + 0.5);
            assertTrue(t >= last, "went back at frame " + f);
            assertTrue(t - last <= 0.33 * 1.5 + 1e-9, "jumped ahead at frame " + f);
            last = t;
        }
        c.reset(500);
        assertEquals(0, c.ticks());
    }

    @Test
    void lockingBringsTheClipOntoTheClockAndKeepsItThere() {
        for (double start : new double[] {0, 5, 12, 20}) {
            ClipClock c = new ClipClock();
            c.reset(0);
            c.advance(start, 1);
            double clip = 0;
            for (int f = 0; f < 20 * 6 * 3; f++) {
                double now = start + f / 3.0;
                float speed = ClipClock.lockTo(c.ticks(), now + 7, 26, 0.08F, 0.5F);
                assertTrue(speed >= 0.5F && speed <= 1.5F);
                clip = c.advance(now + 1 / 3.0, speed);
            }
            double err = ((start + 120 + 7 - clip) % 26 + 39) % 26 - 13;
            assertTrue(Math.abs(err) < 0.5, "still " + err + " ticks off from " + start);
        }
    }

    @Test
    void theErrorWrapsTheShortWayRound() {
        assertTrue(ClipClock.lockTo(25, 1, 26, 0.1F, 0.5F) > 1, "1 is just ahead of 25 on a 26-tick loop");
        assertTrue(ClipClock.lockTo(1, 25, 26, 0.1F, 0.5F) < 1);
        assertEquals(1F, ClipClock.lockTo(3, 29, 26, 0.1F, 0.5F), 1e-6);
    }
}
