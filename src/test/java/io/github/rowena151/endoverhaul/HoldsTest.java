package io.github.rowena151.endoverhaul;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.rowena151.endoverhaul.rasp.Holds;
import org.junit.jupiter.api.Test;

class HoldsTest {
    /** Standing and facing south, the back is to the north and the head end is up; flat in a glide, the back is up and the head south. */
    @Test
    void aRaspLiesAlongTheSpine() {
        Holds.Lie standing = Holds.onBack(5, 60, 5, 0, 0, 1, 0.25);
        assertArrayEquals(new double[] {5, 61, 4.75}, standing.at(), 1e-6);
        assertArrayEquals(new double[] {0, 0, -1}, standing.up(), 1e-6);
        assertArrayEquals(new double[] {0, 1, 0}, standing.ahead(), 1e-6);
        Holds.Lie flat = Holds.onBack(5, 60, 5, 0, 90, 1, 0.25);
        assertArrayEquals(new double[] {5, 60.25, 6}, flat.at(), 1e-6);
        assertArrayEquals(new double[] {0, 1, 0}, flat.up(), 1e-6);
        assertArrayEquals(new double[] {0, 0, 1}, flat.ahead(), 1e-6);
    }

    @Test
    void curvesStartAndEndWhereTheyShould() {
        assertEquals(3, Holds.curve(3, 9, -4, 7, 0), 1e-9);
        assertEquals(7, Holds.curve(3, 9, -4, 7, 1), 1e-9);
        assertArrayEquals(new double[] {1, 0, 0}, Holds.flat(new double[] {1, 5, 0}, new double[] {0, 1, 0}, null), 1e-9);
        assertArrayEquals(new double[] {0, 0, 1}, Holds.flat(new double[] {0, 5, 0}, new double[] {0, 1, 0}, new double[] {0, 0, 1}), 1e-9);
    }
}
