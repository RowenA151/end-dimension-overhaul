package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BreathZoneTest {
    @Test
    void radiusStaysInRangeAndAveragesNearTheMiddle() {
        double sum = 0, lo = Double.MAX_VALUE, hi = 0;
        int n = 0;
        for (long seed = 0; seed < 400; seed++) {
            BreathZone.Shape s = BreathZone.shape(seed * 7919, (int) seed * 13, (int) -seed * 5);
            for (int k = 0; k < 64; k++) {
                double r = BreathZone.radius(s, k * Math.PI / 32, 48, 64, 96);
                assertTrue(r >= 48 && r <= 96, "radius " + r);
                sum += r;
                lo = Math.min(lo, r);
                hi = Math.max(hi, r);
                n++;
            }
        }
        double mean = sum / n;
        assertTrue(mean > 60 && mean < 70, "mean " + mean);
        assertTrue(lo < 54 && hi > 84, "range " + lo + ".." + hi + ": luck should reach toward both ends");
    }

    @Test
    void notACircle() {
        BreathZone.Shape s = BreathZone.shape(42, 100, 200);
        double lo = Double.MAX_VALUE, hi = 0;
        for (int k = 0; k < 64; k++) {
            double r = BreathZone.radius(s, k * Math.PI / 32, 48, 64, 96);
            lo = Math.min(lo, r);
            hi = Math.max(hi, r);
        }
        assertTrue(hi - lo > 8, "the zone wanders only " + (hi - lo) + " blocks round the perch");
    }

    @Test
    void depthAndLifelessAreDeterministicAndFadeAtTheEdge() {
        BreathZone.Shape s = BreathZone.shape(99, 0, 0);
        assertEquals(1.0, BreathZone.depth(s, 5, 5, 0, 0, 48, 64, 96, 12));
        assertTrue(BreathZone.lifeless(s, 20, -10, 0, 0, 48, 64, 96, 12));
        assertEquals(0.0, BreathZone.depth(s, 200, 0, 0, 0, 48, 64, 96, 12));
        assertFalse(BreathZone.lifeless(s, 0, 200, 0, 0, 48, 64, 96, 12));
        for (int x = 0; x < 120; x += 3)
            assertEquals(BreathZone.lifeless(s, x, 7, 0, 0, 48, 64, 96, 12), BreathZone.lifeless(BreathZone.shape(99, 0, 0), x, 7, 0, 0, 48, 64, 96, 12));
        assertFalse(BreathZone.lifeless(s, 0, 0, 0, 0, 0, 0, 0, 12));
    }
}
