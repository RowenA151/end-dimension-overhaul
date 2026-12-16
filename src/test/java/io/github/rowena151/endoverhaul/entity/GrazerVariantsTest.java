package io.github.rowena151.endoverhaul.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;
import org.junit.jupiter.api.Test;

class GrazerVariantsTest {
    private static double[] shares(double lavender, double rose) {
        Random r = new Random(42);
        int[] n = new int[GrazerVariants.COUNT];
        int total = 200_000;
        for (int i = 0; i < total; i++) n[GrazerVariants.roll(r.nextDouble(), lavender, rose)]++;
        return new double[] {n[0] / (double) total, n[1] / (double) total, n[2] / (double) total};
    }

    @Test
    void groveRollsVioletLavenderRoseGold80_15_5() {
        double[] s = shares(0.15, 0.05);
        assertEquals(0.80, s[GrazerVariants.VIOLET], 0.01);
        assertEquals(0.15, s[GrazerVariants.LAVENDER], 0.01);
        assertEquals(0.05, s[GrazerVariants.ROSE_GOLD], 0.01);
    }

    @Test
    void nearTheRoostRoseGoldIsAQuarter() {
        assertEquals(0.25, shares(0.15, 0.25)[GrazerVariants.ROSE_GOLD], 0.01);
    }

    @Test
    void theFirstMarginIsMostlyLavender() {
        double[] s = shares(0.85, 0.05);
        assertEquals(0.85, s[GrazerVariants.LAVENDER], 0.01);
    }

    @Test
    void roostWinsOverMargin() {
        assertEquals(GrazerVariants.Place.ROOST, GrazerVariants.place(true, true));
        assertEquals(GrazerVariants.Place.MARGIN, GrazerVariants.place(false, true));
        assertEquals(GrazerVariants.Place.GROVE, GrazerVariants.place(false, false));
        assertEquals(GrazerVariants.VIOLET, GrazerVariants.clamp(7));
    }
}
