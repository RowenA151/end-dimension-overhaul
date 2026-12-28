package io.github.rowena151.endoverhaul.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StormFogCurveTest {
    @Test
    void olderDomainsLeaveDeeperMist() {
        assertEquals(2.5F, StormFogCurve.depth(2.5, 0.05, 5, 0));
        assertEquals(3.0F, StormFogCurve.depth(2.5, 0.05, 5, 10), 1e-6F);
        assertEquals(5.0F, StormFogCurve.depth(2.5, 0.05, 5, 400));
    }

    /** Rowen, 2026-12-28: a low mist that thins out over about a minute, not five minutes of fog. */
    @Test
    void theMistGathersAtOnceAndThenOnlyThins() {
        assertEquals(0.0F, StormFogCurve.settle(-1, 1300, 60));
        assertEquals(0.0F, StormFogCurve.settle(0, 1300, 60));
        assertEquals(1.0F, StormFogCurve.settle(60, 1300, 60));
        for (int t = 61; t < 1300; t++) assertTrue(StormFogCurve.settle(t, 1300, 60) <= StormFogCurve.settle(t - 1, 1300, 60), "thicker again at " + t);
        assertTrue(StormFogCurve.settle(680, 1300, 60) < 0.55F, "half gone after half a minute");
        assertEquals(0.0F, StormFogCurve.settle(1300, 1300, 60));
    }

    @Test
    void theFogStaysInTheStorm() {
        assertEquals(1.0F, StormFogCurve.edge(10, 32, 24));
        assertTrue(StormFogCurve.edge(44, 32, 24) > 0.0F && StormFogCurve.edge(44, 32, 24) < 1.0F);
        assertEquals(0.0F, StormFogCurve.edge(56, 32, 24));
        assertEquals(0.0F, StormFogCurve.edge(500, 32, 24));
    }

    @Test
    void blendingNeverPushesThePlaneOut() {
        assertEquals(200.0F, StormFogCurve.blend(200, 48, 0));
        assertEquals(48.0F, StormFogCurve.blend(200, 48, 1));
        assertEquals(30.0F, StormFogCurve.blend(30, 48, 1)); // already closer (a short render distance): untouched
    }

    @Test
    void theNearPlaneEasesInWithTheFogAndNeverPops() {
        // vanilla terrain fog at 192: near 172.8 (far minus a tenth)
        float[] none = StormFogCurve.planes(172.8F, 192.0F, 48.0F, 0.0F, 0.1F);
        assertEquals(172.8F, none[0], 1e-3F, "no storm: vanilla's near plane untouched");
        assertEquals(192.0F, none[1], 1e-3F);
        float[] first = StormFogCurve.planes(172.8F, 192.0F, 48.0F, 0.01F, 0.1F);
        assertTrue(first[0] > 0.85F * first[1], "the first frame of fog snapped the near plane to " + first[0] + " of " + first[1]);
        float[] full = StormFogCurve.planes(172.8F, 192.0F, 48.0F, 1.0F, 0.1F);
        assertEquals(48.0F, full[1], 1e-3F);
        assertEquals(4.8F, full[0], 1e-3F, "full strength: near at a tenth of the storm's far plane");
        float prev = Float.MAX_VALUE;
        for (int i = 0; i <= 100; i++) {
            float[] p = StormFogCurve.planes(172.8F, 192.0F, 48.0F, i / 100.0F, 0.1F);
            assertTrue(p[0] <= p[1] && p[0] >= 0.0F, "near beyond far at " + i);
            assertTrue(p[1] <= prev + 1e-4F, "the far plane went back out at " + i);
            if (i > 0) assertTrue(Math.abs(p[0] - StormFogCurve.planes(172.8F, 192.0F, 48.0F, (i - 1) / 100.0F, 0.1F)[0]) < 3.0F, "the near plane jumped at " + i);
            prev = p[1];
        }
        float[] odd = StormFogCurve.planes(500.0F, 192.0F, 48.0F, 0.5F, 0.1F); // a near plane past the far one stays clamped
        assertTrue(odd[0] <= odd[1]);
    }

    @Test
    void strengthOfInvertsTheBlend() {
        for (float s = 0.0F; s <= 1.0F; s += 0.125F)
            assertEquals(s, StormFogCurve.strengthOf(192.0F, 48.0F, StormFogCurve.blend(192.0F, 48.0F, s)), 1e-5F);
        assertEquals(0.0F, StormFogCurve.strengthOf(32.0F, 48.0F, 32.0F));
    }

    /** The fog eases the same at any frame rate, and never overshoots. */
    @Test
    void easingIsFrameRateIndependent() {
        float a = 0, b = 0;
        for (int i = 0; i < 60; i++) a = StormFogCurve.ease(a, 100, 1 / 60.0, 1.5);
        for (int i = 0; i < 20; i++) b = StormFogCurve.ease(b, 100, 1 / 20.0, 1.5);
        org.junit.jupiter.api.Assertions.assertEquals(a, b, 0.01);
        org.junit.jupiter.api.Assertions.assertEquals(100 * (1 - Math.exp(-1 / 1.5)), a, 0.01);
        org.junit.jupiter.api.Assertions.assertEquals(42, StormFogCurve.ease(Float.NaN, 42, 0.1, 1.5));
        org.junit.jupiter.api.Assertions.assertEquals(42, StormFogCurve.ease(7, 42, 0.1, 0));
        org.junit.jupiter.api.Assertions.assertTrue(StormFogCurve.ease(0, 1, 100, 1.5) <= 1);
    }
}
