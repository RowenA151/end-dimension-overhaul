package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShadeGridTest {
    private static ShadeGrid square() {
        ShadeGrid g = new ShadeGrid();
        g.side(-3, -2, 3, -2, 3, 2, -3, 2);
        return g;
    }

    @Test
    void aSideDarkensWhatItCoversWhicheverWayItTurns() {
        ShadeGrid g = square(), back = new ShadeGrid();
        back.side(-3, 2, 3, 2, 3, -2, -3, -2);
        for (float x = -6; x <= 6; x += 0.25F) for (float z = -6; z <= 6; z += 0.25F) assertEquals(g.at(x, z), back.at(x, z));
        assertEquals(1, g.at(0, 0));
        assertEquals(1, g.at(2.5F, -1.5F), 1e-6);
        assertEquals(0, g.at(4, 0));
        assertEquals(0, g.at(0, 3));
    }

    @Test
    void softenedItKeepsItsWeightAndFadesOutward() {
        ShadeGrid g = square();
        float before = sum(g);
        g.soften(4);
        assertEquals(before, sum(g), before * 1e-3);
        for (float x = 0; x < 8; x += 0.5F) assertTrue(g.at(x, 0) >= g.at(x + 0.5F, 0) - 1e-6);
        assertTrue(g.at(3.5F, 0) > 0);
    }

    private static float sum(ShadeGrid g) {
        float s = 0;
        for (int z = 0; z < ShadeGrid.SIZE; z++) for (int x = 0; x < ShadeGrid.SIZE; x++) s += g.at((x + 0.5F) * ShadeGrid.CELL - ShadeGrid.REACH, (z + 0.5F) * ShadeGrid.CELL - ShadeGrid.REACH);
        return s;
    }

    @Test
    void offItsEdgeNothingIsLaidAndNothingBreaks() {
        ShadeGrid g = new ShadeGrid();
        g.side(100, 100, 120, 100, 120, 120, 100, 120);
        assertTrue(g.empty());
        g.soften(3);
        assertEquals(0, g.at(0, 0));
        g.side(10, 10, 100, 10, 100, 100, 10, 100);
        g.soften(3);
        assertEquals(1, g.at(13, 13), 1e-6);
        assertEquals(0, g.at(500, -500));
    }

    @Test
    void aSideSeenOnEdgeStillLeavesAMark() {
        ShadeGrid g = new ShadeGrid();
        g.side(0.1F, 0.1F, 0.2F, 0.1F, 0.2F, 0.1F, 0.1F, 0.1F);
        assertTrue(!g.empty());
    }
}
