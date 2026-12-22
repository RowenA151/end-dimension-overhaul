package io.github.rowena151.endoverhaul.brewer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The light of a change starts and ends at nothing, is whole at the swap on both sides, and never jumps between ticks. */
class ChangeGlowTest {
    private interface Curve {
        float at(float t);
    }

    private static void smooth(String name, Curve c, float from, float to, float end) {
        assertEquals(from, c.at(0), 0.001F, name + " starts");
        assertEquals(to, c.at(end), 0.001F, name + " ends");
        for (float t = 0; t < end; t += 0.05F) {
            assertTrue(c.at(t) >= 0 && c.at(t) <= 1, name + " out of range at " + t);
            assertTrue(Math.abs(c.at(t + 0.05F) - c.at(t)) < 0.5F, name + " jumps at " + t);
        }
    }

    @Test
    void theLightCarriesOverTheSwap() {
        smooth("swellLit", ChangeGlow::swellLit, 0, 1, ChangeGlow.SWELL);
        smooth("grownLit", ChangeGlow::grownLit, 1, 0, 2.0F);
        smooth("shrinkLit", ChangeGlow::shrinkLit, 0, 1, ChangeGlow.SHRINK);
        smooth("shrunkLit", ChangeGlow::shrunkLit, 1, 0, 1.6F);
        smooth("flashIn", t -> ChangeGlow.flashIn(t, ChangeGlow.SWELL), 0, 1, ChangeGlow.SWELL);
        smooth("flashOut", ChangeGlow::flashOut, 1, 0, 1.0F);
    }

    @Test
    void eachSwellFlaresBrighterThanTheLast() {
        float a = ChangeGlow.swellLit(0.72F), b = ChangeGlow.swellLit(1.14F), c = ChangeGlow.swellLit(1.62F);
        assertTrue(a > 0.3F && b > a && c > b, a + " " + b + " " + c);
        assertTrue(ChangeGlow.swellLit(0.95F) < a, "it dims between them");
    }
}
