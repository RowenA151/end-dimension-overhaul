package io.github.rowena151.endoverhaul.life;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LifeFrontTest {
    private static final double SPEED = 0.03;
    private static final LifeFront EYRIE = new LifeFront(0, 0, 400);

    /** When the front turns block (x, z), ticks after the change. */
    private static double turns(int x, int z, boolean dying, long duration) {
        int cx = x >> 4, cz = z >> 4, col = (x & 15) << 4 | z & 15;
        int[] o = EYRIE.order(cx, cz, dying, SPEED, duration);
        for (int i = 0; i < o.length; i++) if (o[i] == col) return EYRIE.delay(cx, cz, dying, SPEED, 1000) + duration * i / 256.0;
        throw new AssertionError("column never visited");
    }

    private static double mean(int x0, boolean dying) {
        double sum = 0;
        for (int x = x0; x < x0 + 16; x++) for (int z = 0; z < 16; z++) sum += turns(x, z, dying, 1800);
        return sum / 256;
    }

    @Test
    void everyColumnIsVisitedOnce() {
        for (boolean dying : new boolean[] {true, false}) {
            Set<Integer> seen = new HashSet<>();
            for (int c : EYRIE.order(-3, 7, dying, SPEED, 1800)) assertTrue(seen.add(c));
            assertEquals(256, seen.size());
        }
    }

    @Test
    void lifeComesBackFromTheEyrieAndDrawsBackToIt() {
        assertTrue(mean(64, false) < mean(128, false) && mean(128, false) < mean(256, false), "life comes back nearest the Eyrie first");
        assertTrue(mean(256, true) < mean(128, true) && mean(128, true) < mean(64, true), "life goes farthest from the Eyrie first");
    }

    @Test
    void noChunkWaitsLongerThanOneSpan() {
        for (int c = -40; c <= 40; c++)
            for (boolean dying : new boolean[] {true, false}) {
                long d = EYRIE.delay(c, 3, dying, SPEED, 160);
                assertTrue(d >= 0 && d <= 160 / SPEED);
            }
        assertEquals(0, EYRIE.delay(5, 5, true, 0, 160));
    }

    @Test
    void theEdgeIsRaggedNotALine() {
        // Early in a chunk's turn some columns far along the front have gone before some near ones.
        int[] o = EYRIE.order(10, 0, false, SPEED, 1800);
        int near = 16, far = 0;
        for (int i = 0; i < 64; i++) far = Math.max(far, o[i] >> 4);
        for (int i = 192; i < 256; i++) near = Math.min(near, o[i] >> 4);
        assertTrue(far > near, "the front crosses the chunk as a straight line");
    }
}
