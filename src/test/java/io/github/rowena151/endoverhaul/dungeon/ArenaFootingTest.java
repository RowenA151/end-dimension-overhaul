package io.github.rowena151.endoverhaul.dungeon;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.dungeon.ArenaFooting.Cell;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ArenaFootingTest {
    /** A flat floor (its blocks at y -1) with a column standing on it up to {@code post} at (5, 0), and terraces rising a block every two past x = -4. */
    private static Set<Cell> arena(int post) {
        return ArenaFooting.from((x, y, z) -> {
            int h = x == 5 && z == 0 ? post : x < -4 ? (-4 - x + 1) / 2 : 0;
            return y == h - 1 ? h : Double.NaN;
        }, 12, 5);
    }

    @Test
    void nothingComesInOnTopOfAPillar() {
        assertFalse(arena(5).contains(new Cell(5, 4, 0)));
        assertFalse(arena(2).contains(new Cell(5, 1, 0)));
        assertTrue(arena(1).contains(new Cell(5, 0, 0)), "a block one can hop onto");
        assertTrue(arena(5).contains(new Cell(6, -1, 0)), "the floor behind it");
    }

    @Test
    void terracesAreWalkedUp() {
        assertTrue(arena(5).contains(new Cell(-8, 1, 0)));
        assertTrue(arena(5).contains(new Cell(-12, 3, 0)));
    }

    @Test
    void aFloorPastAGapIsNotReached() {
        Set<Cell> cells = ArenaFooting.from((x, y, z) -> y == -1 && (x < 5 || x > 7) ? 0 : Double.NaN, 12, 4);
        assertTrue(cells.contains(new Cell(4, -1, 0)));
        assertFalse(cells.contains(new Cell(8, -1, 0)));
    }
}
