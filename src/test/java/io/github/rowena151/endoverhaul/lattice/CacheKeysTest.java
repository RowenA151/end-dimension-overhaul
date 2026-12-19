package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The lattice caches' keys: one per cell, and hashes that scatter where packed (i, j) keys pile into few bins. */
class CacheKeysTest {
    @Test
    void everyCellHasItsOwnKey() {
        Set<Long> seen = new HashSet<>();
        for (int i = -200; i <= 200; i++)
            for (int j = -200; j <= 200; j++) assertTrue(seen.add(CacheKeys.of(i, j)), "cell " + i + ", " + j + " shares a key");
        assertNotEquals(CacheKeys.of(Integer.MAX_VALUE, Integer.MIN_VALUE), CacheKeys.of(Integer.MIN_VALUE, Integer.MAX_VALUE));
    }

    @Test
    void hashesScatterOverASquareOfCells() {
        // Packed keys hash as i ^ j: a 401 x 401 square of cells has only 512 distinct hashes. Spread, nearly all differ.
        Set<Integer> packed = new HashSet<>(), spread = new HashSet<>();
        int n = 0;
        for (int i = -200; i <= 200; i++)
            for (int j = -200; j <= 200; j++, n++) {
                packed.add(Long.hashCode(((long) i << 32) | (j & 0xFFFFFFFFL)));
                spread.add(Long.hashCode(CacheKeys.of(i, j)));
            }
        assertTrue(packed.size() < n / 100, "packed keys already scatter: " + packed.size());
        assertTrue(spread.size() > n * 0.99, "only " + spread.size() + " of " + n + " hashes differ");
    }
}
