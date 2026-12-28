package io.github.rowena151.endoverhaul.hoard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.util.Random;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The 16 charges of a Hoard Crystal: how often each is found, what they are worth, and that they never pay more than they cost. */
class HoardChargesTest {
    @Test
    void naturalOnesHoldTheAgreedShares() {
        int n = 200_000;
        int[] of = new int[17];
        long sum = 0;
        for (int i = 0; i < n; i++) {
            int c = HoardCharges.natural((i + 0.5) / n, 0.22, 0.07, 0.01);
            of[c]++;
            sum += c;
        }
        double few = of[1] + of[2] + of[3] + of[4], mid = of[5] + of[6] + of[7] + of[8], high = 0;
        for (int c = 9; c < 16; c++) high += of[c];
        assertEquals(0.70, few / n, 0.001);
        assertEquals(0.22, mid / n, 0.001);
        assertEquals(0.07, high / n, 0.001);
        assertEquals(0.01, of[16] / (double) n, 0.001);
        for (int c = 1; c <= 16; c++) assertTrue(of[c] > 0, c + " charges are never found");
        assertEquals(125, sum * 30.0 / n, 3, "the average crystal's XP");
        assertEquals(4, HoardCharges.natural(0.99, 0, 0, 0), "with every share off none has more than 4");
        for (double roll = 0; roll < 1; roll += 0.01) assertEquals(16, HoardCharges.natural(roll, 0.5, 0.5, 1));
    }

    @Test
    void noFortuneAndNoConfigGivesMoreThanWasPoured() {
        Random r = new Random(7);
        for (int i = 0; i < 200_000; i++) {
            int steep = 1 + r.nextInt(400), cost = 1 + r.nextInt(200), min = r.nextInt(100), max = r.nextInt(400), full = 1 + r.nextInt(5);
            int fortune = r.nextBoolean() ? r.nextInt(12) : r.nextInt(70_000);
            int start = HoardCharges.steeped(steep, cost), added = r.nextInt(17 - start);
            int paid = HoardCharges.steepCost(steep, cost) + added * cost;
            int got = HoardCharges.mined(start + added, fortune, full, min, max, cost, r::nextDouble);
            assertTrue(got >= 0 && got <= paid, got + " XP for " + paid);
        }
    }

    @Test
    void aChargeGivesTwentyToFortyAndFortuneThreeAllOfIt() {
        Random r = new Random(1);
        for (int fortune = 0; fortune < 5; fortune++) {
            int lo = 999, hi = 0;
            for (int i = 0; i < 20_000; i++) {
                int xp = HoardCharges.mined(1, fortune, 3, 20, 40, 40, r::nextDouble);
                lo = Math.min(lo, xp);
                hi = Math.max(hi, xp);
            }
            assertEquals(fortune >= 3 ? 40 : 20 + 20 * fortune / 3, lo);
            assertEquals(40, hi);
        }
        assertEquals(640, HoardCharges.mined(16, 3, 3, 20, 40, 40, r::nextDouble));
        assertEquals(4, HoardCharges.steeped(160, 40));
    }

    @Test
    void itsLightRunsFromOneToFifteen() {
        assertEquals(1, HoardCharges.light(1, 1, 15));
        assertEquals(15, HoardCharges.light(16, 1, 15));
        for (int c = 2; c <= 16; c++) assertTrue(HoardCharges.light(c, 1, 15) >= HoardCharges.light(c - 1, 1, 15));
    }

    /** Rowen, 2026-12-28: "The more it gets the more it glows": each charge's glow gives clearly more light than the last, and covers no less. */
    @Test
    void everyChargeGlowsMoreThanTheLast() throws Exception {
        double was = 0;
        int lit = 0;
        for (int c = 1; c <= HoardCharges.MAX; c++) {
            BufferedImage im = ImageIO.read(HoardChargesTest.class.getResource("/assets/endoverhaul/textures/block/hoard_crystal/glow_" + c + ".png"));
            double sum = 0;
            int n = 0;
            for (int x = 0; x < im.getWidth(); x++)
                for (int y = 0; y < im.getHeight(); y++) {
                    int p = im.getRGB(x, y);
                    if (p >>> 24 == 0) continue;
                    n++;
                    sum += 0.2126 * (p >> 16 & 255) + 0.7152 * (p >> 8 & 255) + 0.0722 * (p & 255);
                }
            assertTrue(sum > was + 255, "charge " + c + " glows with " + sum + ", the one before with " + was); // more than one whole white pixel's worth
            assertTrue(n >= lit, "charge " + c + " lights fewer pixels");
            was = sum;
            lit = n;
        }
        assertTrue(lit < 256, "a full one is still a stone with crystal in it");
    }
}
