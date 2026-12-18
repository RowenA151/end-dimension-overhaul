package io.github.rowena151.endoverhaul.pinstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PinstoneMathTest {
    @Test
    void thickestAtTheCentreThinnerToTheEdgeRareInTheWastesNoneDeep() {
        double c = PinstoneMath.chance(0.0, false, 0.5, 0.08, 0.01);
        double mid = PinstoneMath.chance(0.5, false, 0.5, 0.08, 0.01);
        double edge = PinstoneMath.chance(1.0, false, 0.5, 0.08, 0.01);
        double wastes = PinstoneMath.chance(1.5, false, 0.5, 0.08, 0.01);
        assertEquals(0.5, c, 1e-9);
        assertEquals(0.08, edge, 1e-9);
        assertTrue(c > mid && mid > edge && edge > wastes, c + " " + mid + " " + edge + " " + wastes);
        assertEquals(0.01, wastes, 1e-9);
        assertEquals(0.0, PinstoneMath.chance(3.0, true, 0.5, 0.08, 0.01));
        assertEquals(0.0, PinstoneMath.chance(0.0, true, 0.5, 0.08, 0.01));
        assertEquals(0.0, PinstoneMath.chance(Double.NaN, false, 0.5, 0.08, 0.01));
    }

    @Test
    void distanceToABlockIsZeroInsideAndMeasuredFromItsFaces() {
        assertEquals(0.0, PinstoneMath.distSqrToBlock(0.5, 0.5, 0.5, 0, 0, 0));
        assertEquals(36.0, PinstoneMath.distSqrToBlock(7.0, 0.5, 0.5, 0, 0, 0), 1e-9);
        assertEquals(36.0, PinstoneMath.distSqrToBlock(-6.0, 0.5, 0.5, 0, 0, 0), 1e-9);
        assertEquals(2.0, PinstoneMath.distSqrToBlock(2.0, 2.0, 0.5, 0, 0, 0), 1e-9);
    }

    @Test
    void veinsRunFromTheirLeastToTheirMost() {
        assertEquals(3, PinstoneMath.veinSize(3, 9, 0.0));
        assertEquals(9, PinstoneMath.veinSize(3, 9, 0.9999999));
        for (double r = 0; r < 1; r += 0.01) {
            int n = PinstoneMath.veinSize(3, 9, r);
            assertTrue(n >= 3 && n <= 9, "size " + n);
        }
        assertEquals(4, PinstoneMath.veinSize(4, 2, 0.5));
    }
}
