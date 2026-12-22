package io.github.rowena151.endoverhaul.pond;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CubeMassTest {
    @Test
    void joiningAddsUpToTheCap() {
        assertEquals(2, CubeMass.joined(1, 1, 6));
        assertEquals(6, CubeMass.joined(4, 2, 6));
        assertEquals(0, CubeMass.joined(4, 3, 6));
        assertEquals(0, CubeMass.joined(1, 1, 1));
    }

    @Test
    void burstingLosesAndGainsNothing() {
        for (int size = 2; size <= 16; size++) {
            int[] h = CubeMass.halves(size);
            assertEquals(size, h[0] + h[1]);
            assertTrue(h[0] >= h[1] && h[1] >= 1);
            for (int held = 0; held <= size; held++) {
                int big = CubeMass.bigShare(held, size);
                assertTrue(big >= 0 && big <= h[0], "big piece over full");
                assertTrue(held - big >= 0 && held - big <= h[1], held + " of " + size + ": small piece over full");
            }
        }
    }
}
