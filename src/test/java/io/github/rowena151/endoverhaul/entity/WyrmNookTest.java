package io.github.rowena151.endoverhaul.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class WyrmNookTest {
    /** A flat floor at y = -1 with walls at the given (x, z) columns, one block high at y = 0. */
    private static WyrmNook.Probe ground(int[]... walls) {
        Set<Long> w = new HashSet<>();
        for (int[] c : walls) w.add(((long) c[0] << 32) | (c[1] & 0xFFFFFFFFL));
        return (dx, dy, dz) -> dy < 0 || (dy == 0 && w.contains(((long) dx << 32) | (dz & 0xFFFFFFFFL)));
    }

    @Test
    void aCellWalledOnThreeSidesIsANook() {
        assertEquals(1, WyrmNook.size(ground(new int[] {1, 0}, new int[] {-1, 0}, new int[] {0, 1})));
    }

    @Test
    void openGroundIsNot() {
        assertEquals(0, WyrmNook.size(ground()));
        assertEquals(0, WyrmNook.size(ground(new int[] {1, 0})));
    }

    @Test
    void aTwoBlockTrenchIsANook() {
        // Cells (0,0) and (0,-1) open, walled east and west, (0,-1) also walled at its far end: a 1x2 trench.
        assertEquals(2, WyrmNook.size(ground(new int[] {1, 0}, new int[] {-1, 0}, new int[] {1, -1}, new int[] {-1, -1}, new int[] {0, -2})));
    }

    @Test
    void noRoofRoomOrNoFloorIsNot() {
        WyrmNook.Probe roofed = (dx, dy, dz) -> dy != 0 || dx != 0 || dz != 0;
        assertEquals(0, WyrmNook.size(roofed));
        WyrmNook.Probe floorless = (dx, dy, dz) -> dy == 0 && (dx != 0 || dz != 0);
        assertEquals(0, WyrmNook.size(floorless));
    }
}
