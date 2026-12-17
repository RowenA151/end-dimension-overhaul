package io.github.rowena151.endoverhaul.city;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CityLeanTest {
    @Test
    void aBlockFindsItselfBackWhereItLanded() {
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
            for (double angle : new double[] {0, 12, 90, 96}) {
                CityLean l = new CityLean(10, 70, -4, d[0], d[1], angle, -9);
                for (int x = 3; x < 10; x++)
                    for (int y = 70; y < 90; y += 3)
                        for (int z = -8; z < -1; z++) {
                            double[] t = l.forward(x, y, z);
                            int[] back = l.source(CityLean.floor(t[0]), CityLean.floor(t[1]), CityLean.floor(t[2]));
                            // Square angles map block to block; others to the nearest block, never more than one off.
                            if (angle % 90 == 0) assertArrayEquals(new int[] {x, y, z}, back, "angle " + angle + " dir " + d[0] + "," + d[1]);
                            else assertTrue(Math.abs(back[0] - x) + Math.abs(back[1] - y) + Math.abs(back[2] - z) <= 2, "angle " + angle);
                        }
            }
    }

    @Test
    void uprightStaysAndFlatLiesAlongTheFall() {
        CityLean still = new CityLean(0, 60, 0, 1, 0, 0, 0);
        assertArrayEquals(new double[] {-2.5, 70.5, 3.5}, still.forward(-3, 70, 3), 1e-9);
        // Tipped flat toward +x about the edge at x = 0: a block 20 up lies 20 out, at the pivot's height.
        CityLean flat = new CityLean(0, 60, 0, 1, 0, 90, -5);
        double[] t = flat.forward(-1, 80, 2);
        assertEquals(20.5, t[0], 1e-9);
        assertEquals(55.5, t[1], 1e-9); // the inner side (u = -0.5) rises half a block, then it drops 5
        assertEquals(2.5, t[2], 1e-9);
        assertTrue(new CityLean(0, 60, 0, 0, 1, 15, 0).forward(0, 80, 0)[2] > 5, "a lean toward +z moves the top along +z");
    }

    @Test
    void aTowerTipsTowardOneSideOnly() {
        assertThrows(IllegalArgumentException.class, () -> new CityLean(0, 0, 0, 1, 1, 10, 0));
        assertThrows(IllegalArgumentException.class, () -> new CityLean(0, 0, 0, 0, 0, 10, 0));
    }
}
