package io.github.rowena151.endoverhaul.firstsight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class GateLineTest {
    @Test
    void aNearPairIsReachedAFarOneIsPointedAt() {
        GateLine near = GateLine.toward(0, 64, 0, 30, 64, 40, GateLine.RIFT, 64);
        assertEquals(50, near.length(), 1e-9, "a pair 50 blocks off is reached");
        assertEquals(0.6, near.dx(), 1e-9);
        assertEquals(0.8, near.dz(), 1e-9);
        double[] end = near.end();
        assertEquals(30, end[0], 1e-9);
        assertEquals(40, end[2], 1e-9);
        GateLine far = GateLine.toward(0, 64, 0, 3000, 64, 4000, GateLine.RIFT, 64);
        assertEquals(64, far.length(), 1e-9, "a far pair gets lineLength");
        assertEquals(0.6, far.dx(), 1e-9);
        assertNull(GateLine.toward(5, 5, 5, 5.2, 5, 5, GateLine.RIFT, 64), "a pair right there has no line");
    }

    @Test
    void anotherDimensionGoesStraightUp() {
        GateLine up = GateLine.up(1, 2, 3, GateLine.FRAME, 192);
        assertTrue(up.up());
        assertEquals(1, up.dy(), 0);
        assertEquals(0, up.dx(), 0);
        assertEquals(194, up.end()[1], 1e-9);
        assertNull(GateLine.up(0, 0, 0, GateLine.FRAME, 0));
    }

    @Test
    void theNearestGatesAreKept() {
        GateLine a = GateLine.up(10, 0, 0, 0, 5), b = GateLine.up(2, 0, 0, 0, 5), c = GateLine.up(-30, 0, 0, 0, 5);
        assertEquals(List.of(b, a), GateLine.nearest(List.of(a, b, c), 0, 0, 0, 2));
        assertEquals(3, GateLine.nearest(List.of(a, b, c), 0, 0, 0, 10).size());
    }

    @Test
    void pulsesRunOutwardAndUpLinesFadeAtTheTop() {
        // A crest at s = time * speed: half a second later it has moved 6 blocks out at 12 a second.
        double crest = GateLine.brightness(0, 100, false, 0, 12, 10), later = GateLine.brightness(6, 100, false, 0.5, 12, 10);
        assertEquals(1.0, crest, 1e-9);
        assertEquals(0.4 + 0.6 * Math.sqrt(1 - 0.06), later, 1e-9);
        assertTrue(GateLine.brightness(99.9, 100, true, 0, 12, 10) < 0.05, "an up line fades out at its top");
        assertTrue(GateLine.brightness(99.9, 100, false, 0, 12, 10) > 0.1, "a pointing line still shows at its end");
    }
}
