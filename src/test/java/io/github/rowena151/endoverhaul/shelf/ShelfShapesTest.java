package io.github.rowena151.endoverhaul.shelf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShelfShapesTest {
    @Test
    void smallIslandsAreCrustedMostAndFullChunksLeast() {
        assertEquals(0.0, ShelfShapes.crustShare(0, 110, 0.55, 0.22), 1e-9);
        assertEquals(0.55, ShelfShapes.crustShare(1, 110, 0.55, 0.22), 1e-9);
        assertEquals(0.55, ShelfShapes.crustShare(110, 110, 0.55, 0.22), 1e-9);
        assertEquals(0.22, ShelfShapes.crustShare(256, 110, 0.55, 0.22), 1e-9);
        double last = 1;
        for (int n = 1; n <= 256; n++) {
            double s = ShelfShapes.crustShare(n, 110, 0.55, 0.22);
            assertTrue(s <= last + 1e-12 && s >= 0.22 - 1e-12, "share out of order at " + n);
            last = s;
        }
    }
}
