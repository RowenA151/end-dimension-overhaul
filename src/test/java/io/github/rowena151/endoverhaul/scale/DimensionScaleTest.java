package io.github.rowena151.endoverhaul.scale;

import static io.github.rowena151.endoverhaul.scale.DimensionScale.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DimensionScaleTest {
    private final DimensionScale v = DimensionScale.vanilla();

    @Test
    void endToOverworldDividesByEight() {
        double[] p = v.scale(END, OVERWORLD, 8000, 8000).orElseThrow();
        assertArrayEquals(new double[] {1000, 1000}, p, 1e-9);
    }

    @Test
    void everyVanillaPair() {
        assertEquals(8, v.factor(OVERWORLD, END).orElseThrow(), 1e-9);
        assertEquals(1 / 8.0, v.factor(OVERWORLD, NETHER).orElseThrow(), 1e-9);
        assertEquals(8, v.factor(NETHER, OVERWORLD).orElseThrow(), 1e-9);
        assertEquals(64, v.factor(NETHER, END).orElseThrow(), 1e-9);
        assertEquals(1 / 64.0, v.factor(END, NETHER).orElseThrow(), 1e-9);
        assertEquals(1, v.factor(END, END).orElseThrow(), 1e-9);
    }

    @Test
    void unknownDimension() {
        assertTrue(v.factor("twilightforest:twilight_forest", OVERWORLD).isEmpty());
    }

    @Test
    void moddedInsertAndNeighbours() {
        List<String> errs = new ArrayList<>();
        DimensionScale s = DimensionScale.parse(8, List.of(NETHER + "=-1", OVERWORLD + "=0", "mod:middle=0.5", END + "=1", "junk", "a:b=x"), errs::add);
        assertEquals(List.of("junk", "a:b=x"), errs);
        assertEquals(Math.sqrt(8), s.factor(OVERWORLD, "mod:middle").orElseThrow(), 1e-9);
        assertEquals(8, s.factor(OVERWORLD, END).orElseThrow(), 1e-9);
        assertEquals("mod:middle", s.neighbour(OVERWORLD, 1).orElseThrow());
        assertEquals(END, s.neighbour("mod:middle", 1).orElseThrow());
        assertEquals(NETHER, s.neighbour(OVERWORLD, -1).orElseThrow());
        assertTrue(s.neighbour(END, 1).isEmpty());
        assertTrue(s.neighbour(NETHER, -1).isEmpty());
    }

    @Test
    void phaseCharges() {
        // Half charge (x4 instead of x8) and triple (x24) going up; down divides by the same.
        assertEquals(4, v.factor(OVERWORLD, END, 0.5).orElseThrow(), 1e-9);
        assertEquals(16, v.factor(OVERWORLD, END, 2).orElseThrow(), 1e-9);
        assertEquals(24, v.factor(OVERWORLD, END, 3).orElseThrow(), 1e-9);
        assertEquals(1 / 24.0, v.factor(END, OVERWORLD, 3).orElseThrow(), 1e-9);
        assertEquals(1 / 4.0, v.factor(END, OVERWORLD, 0.5).orElseThrow(), 1e-9);
    }
}
