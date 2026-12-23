package io.github.rowena151.endoverhaul.onlooker;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class XpMathTest {
    @Test
    void pointsMatchVanillaLevelByLevel() {
        long sum = 0;
        for (int l = 0; l <= 120; l++) {
            assertEquals(sum, XpMath.pointsAtLevel(l), "level " + l);
            assertEquals(l, XpMath.levelOf(sum), "levelOf at the start of " + l);
            assertEquals(0, XpMath.remainder(sum));
            assertEquals(l, XpMath.levelOf(sum + XpMath.need(l) - 1));
            assertEquals(XpMath.need(l) - 1, XpMath.remainder(sum + XpMath.need(l) - 1));
            sum += XpMath.need(l);
        }
        assertEquals(1395, XpMath.pointsAtLevel(30));
    }

    @Test
    void takingLevelsOneByOneEmptiesABarExactly() {
        assertEquals(5, XpMath.levelStep(XpMath.total(10, 5)));
        assertEquals(XpMath.need(9), XpMath.levelStep(XpMath.total(10, 0)));
        assertEquals(0, XpMath.levelStep(0));
        long bar = XpMath.total(37, 11), taken = 0;
        for (long s; (s = XpMath.levelStep(bar)) > 0; bar -= s) taken += s;
        assertEquals(0, bar);
        assertEquals(XpMath.total(37, 11), taken);
    }

    /** Someone standing still is caught; someone running across it (0.28 blocks a tick) never is. */
    @Test
    void theBeamCatchesWhoStandsAndTrailsWhoRuns() {
        double[] aim = {0, 0, 0}, still = {2, 0, 0};
        for (int t = 0; t < 12; t++) aim = BeamMath.follow(aim, still, 0.2);
        assertArrayEquals(still, aim, 1e-9);
        aim = new double[] {0, 0, 0};
        for (int t = 0; t < 40; t++) {
            double[] runner = {2 + 0.28 * t, 0, 0};
            aim = BeamMath.follow(aim, runner, 0.2);
            assertTrue(runner[0] - aim[0] > 1.5, "caught a runner after " + t + " ticks");
        }
    }

    @Test
    void aRoundAimsThenFiresThenRests() {
        assertEquals(BeamMath.Beat.AIM, BeamMath.at(0, 30, 40, 50));
        assertEquals(BeamMath.Beat.FIRE, BeamMath.at(30, 30, 40, 50));
        assertEquals(BeamMath.Beat.REST, BeamMath.at(70, 30, 40, 50));
        assertEquals(BeamMath.Beat.OVER, BeamMath.at(120, 30, 40, 50));
    }
}
