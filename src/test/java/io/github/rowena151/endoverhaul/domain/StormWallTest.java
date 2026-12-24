package io.github.rowena151.endoverhaul.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class StormWallTest {
    private static final StormWall.Params P = StormWall.Params.DEFAULT;
    private static final double R = 6720;

    /** The far wall is for the domain's edge and outside it; deep inside, the deck's cells fill the sky as before. */
    @Test
    void theWallShowsOnlyNearTheRimAndOutside() {
        assertEquals(0, StormWall.presence(860, R, P), 1e-9, "over the heart (the from-above and from-below views)");
        assertEquals(0, StormWall.presence(R - P.inner(), R, P), 1e-9);
        assertEquals(1, StormWall.presence(R - 40, R, P), 1e-9, "at the dome's edge");
        assertEquals(1, StormWall.presence(R + 160, R, P), 1e-9, "outside");
    }

    private static float[] row(int band, int tx, double strength) {
        return StormWall.tile(42, band, tx, 0, R, strength, P);
    }

    private static double top(float[] boxes) {
        double y = 0;
        for (int o = 0; o < boxes.length; o += CloudForm.F) y = Math.max(y, boxes[o + 1]);
        return y;
    }

    /** Rowen: the storm seen from outside was a few faint dots. From outside there must be a full bank of cloud. */
    @Test
    void theBankIsWholeAndHeapsInward() {
        double wide = StormWall.tileWidth(1, P);
        int rim = (int) Math.floor(-R / wide) + 1;
        assertTrue(top(row(1, rim + 6, 1)) > top(row(1, rim, 1)), "heaped toward the heart");
        for (int tx = rim; tx < rim + 6; tx++) {
            float[] b = row(1, tx, 1);
            assertTrue(b.length / CloudForm.F > 60, "boxes: " + b.length / CloudForm.F);
            assertTrue(b.length / CloudForm.F < 1200, "kept cheap: " + b.length / CloudForm.F);
            for (int o = 0; o < b.length; o += CloudForm.F) {
                assertTrue(b[o] >= tx * wide - wide * 0.1 && b[o] <= (tx + 1) * wide + wide * 0.1, "each box in its own tile");
                assertTrue(b[o + 1] < P.height() * 3, "on the deck: " + b[o + 1]);
            }
            assertArrayEquals(b, row(1, tx, 1), "deterministic");
        }
        assertEquals(0, row(1, rim - 4, 1).length, "nothing outside the domain");
    }

    @Test
    void calmAirIsSparserAndLowerAndNoneWithoutAStorm() {
        float[] full = row(1, 0, 1), calm = row(1, 0, 0.25);
        assertTrue(calm.length < full.length, calm.length + " vs " + full.length);
        assertTrue(top(calm) < top(full));
        assertEquals(0, row(1, 0, 0).length);
    }

    /** Wherever the eye stands, some band of masses is there at every distance, and nothing past the reach. */
    @Test
    void theBandsLeaveNoGap() {
        for (double d = 800; d < P.reach() * 0.8; d += 25) {
            double sum = 0;
            for (int t = 0; t < StormWall.BANDS; t++) {
                double b = StormWall.band(t, d, 420, P);
                sum += b;
                if (b > 0) assertTrue(d <= StormWall.bandEnd(t, P));
            }
            assertTrue(sum > 0.95, "at " + d + ": " + sum);
        }
        for (int t = 0; t < StormWall.BANDS; t++) assertEquals(0, StormWall.band(t, P.reach() + 1, 420, P), 1e-9);
    }

    /** A tile's boxes near its edge must be what its neighbours count on: no mass reaches farther than a tile looks. */
    @Test
    void noMassReachesPastWhatATileGathers() {
        for (int t = 0; t < 5; t++) {
            double s = StormWall.spacing(t, P);
            for (int g = 0; g < 400; g++)
                for (CloudForm.Body m : StormWall.masses(42, t, g % 20, g / 20, R, 1, P)) {
                    double out = Math.max(Math.abs(m.x() - (g % 20 + 0.5) * s), Math.abs(m.z() - (g / 20 + 0.5) * s)) + m.wide() * 1.3;
                    assertTrue(out < 3.7 * s, "band " + t + ": " + out / s);
                }
        }
    }
}
