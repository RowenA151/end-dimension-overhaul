package io.github.rowena151.endoverhaul.structure;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.structure.EyrieLanding.Paving;
import org.junit.jupiter.api.Test;

/** The Eyrie landing's court: enough of it left to read as a ring, whatever the seed, and the dragon's furrows across it. */
class EyrieLandingTest {
    private static final int RING = 9;

    @Test
    void theCourtReadsAsARingWithFurrowsAcrossIt() {
        int[] halves = new int[12];
        for (int i = 0; i < 6; i++) {
            halves[2 * i] = (int) Math.round(Math.cos(i * Math.PI / 3) * RING);
            halves[2 * i + 1] = (int) Math.round(Math.sin(i * Math.PI / 3) * RING);
        }
        for (long seed = 0; seed < 200; seed++) {
            int kerb = 0, brick = 0, furrow = 0, stray = 0, bench = 0;
            for (int x = -20; x <= 20; x++)
                for (int z = -20; z <= 20; z++) {
                    Paving p = EyrieLanding.paving(seed * 7919, RING, halves, x, z);
                    if (p == Paving.KERB) kerb++;
                    if (p == Paving.BRICK) brick++;
                    if (p == Paving.FURROW) furrow++;
                    if (p == Paving.BENCH || p == Paving.BENCH_END) bench++;
                    if (p != Paving.NONE && Math.hypot(x, z) > RING + 6) stray++;
                }
            assertTrue(kerb >= 25, "seed " + seed + ": only " + kerb + " of the kerb left");
            assertTrue(brick >= 80, "seed " + seed + ": only " + brick + " paving stones left");
            assertTrue(furrow >= 12 && furrow <= 45, "seed " + seed + ": furrows of " + furrow + " blocks");
            assertTrue(bench >= 10 && bench <= 24, "seed " + seed + ": " + bench + " blocks of the bench left");
            assertTrue(stray == 0, "seed " + seed + ": " + stray + " columns outside the piece's box");
        }
    }
}
