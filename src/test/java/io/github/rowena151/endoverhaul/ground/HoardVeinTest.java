package io.github.rowena151.endoverhaul.ground;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HoardVeinTest {
    private static final int CELL = 16;

    /** Counts vein blocks per cell over a 160-block cube. */
    private static Map<Long, Integer> veins(long seed, double chance) {
        Map<Long, Integer> sizes = new HashMap<>();
        for (int x = 0; x < 160; x++)
            for (int y = 0; y < 160; y++)
                for (int z = 0; z < 160; z++)
                    if (GroundMath.hoardVein(seed, x, y, z, CELL, chance, 1.5, 0.6)) {
                        long key = ((long) (x / CELL) * 1000 + y / CELL) * 1000 + z / CELL;
                        sizes.merge(key, 1, Integer::sum);
                    }
        return sizes;
    }

    @Test
    void veinsAreSmallAndAboutAsCommonAsAsked() {
        Map<Long, Integer> sizes = veins(42, 0.2);
        int cells = 10 * 10 * 10;
        // about a fifth of the cells hold one
        assertTrue(sizes.size() > cells * 0.15 && sizes.size() < cells * 0.25, "veins: " + sizes.size());
        int total = 0;
        for (int n : sizes.values()) {
            assertTrue(n >= 1 && n <= 19, "vein of " + n);
            total += n;
        }
        double mean = total / (double) sizes.size();
        assertTrue(mean > 3 && mean < 10, "mean vein " + mean);
    }

    @Test
    void sameSeedSameVeinsAndNoneWhenOff() {
        assertEquals(veins(7, 0.2), veins(7, 0.2));
        assertTrue(veins(7, 0).isEmpty());
        assertFalse(GroundMath.hoardVein(7, 5, 5, 5, 4, 1.0, 1.5, 0.6), "cells too small to hold a vein");
    }

    @Test
    void worksAcrossNegativeCoordinates() {
        int found = 0;
        for (int x = -64; x < 0; x++)
            for (int y = -64; y < 0; y++)
                for (int z = -64; z < 0; z++)
                    if (GroundMath.hoardVein(3, x, y, z, CELL, 1.0, 1.5, 0.6)) found++;
        // every one of the 64 cells holds a vein when chance is 1
        assertTrue(found >= 64, "found " + found);
    }
}
