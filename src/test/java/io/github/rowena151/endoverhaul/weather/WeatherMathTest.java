package io.github.rowena151.endoverhaul.weather;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WeatherMathTest {
    // CLEAR, STORM, EMBER, HUSH, SWARM
    static final WeatherMath.Weights W = new WeatherMath.Weights(new double[] {6, 1, 2, 1, 0.25}, new double[] {4, 2, 1.5, 1, 2}, 10);
    static final WeatherMath.Timing T = new WeatherMath.Timing(new int[] {0, 100, 200, 300, 400}, new int[] {0, 199, 299, 399, 499},
            new int[] {0, 1000, 2000, 3000, 4000});

    static Map<WeatherKind, Integer> histogram(double ageDays, boolean night, double ember) {
        Map<WeatherKind, Integer> m = new EnumMap<>(WeatherKind.class);
        int n = 10000;
        for (int i = 0; i < n; i++) m.merge(WeatherMath.pick((i + 0.5) / n, ageDays, night, ember, W), 1, Integer::sum);
        return m;
    }

    @Test
    void weightsBlendFromYoungToOld() {
        assertEquals(1.0, W.at(WeatherKind.DRAGON_STORM, 0), 1e-9);
        assertEquals(1.5, W.at(WeatherKind.DRAGON_STORM, 5), 1e-9);
        assertEquals(2.0, W.at(WeatherKind.DRAGON_STORM, 10), 1e-9);
        assertEquals(2.0, W.at(WeatherKind.DRAGON_STORM, 99), 1e-9);
        assertEquals(1.0, W.at(WeatherKind.DRAGON_STORM, -3), 1e-9);
    }

    @Test
    void pickFollowsTheWeights() {
        Map<WeatherKind, Integer> old = histogram(20, true, 1);
        // Old, night: total 10.5, storm 2 -> ~1905 of 10000.
        assertEquals(10000 * 2 / 10.5, old.get(WeatherKind.DRAGON_STORM), 2);
        assertEquals(10000 * 4 / 10.5, old.get(WeatherKind.CLEAR), 2);
    }

    @Test
    void moteSwarmOnlyAtNightAndRarerWhenYoung() {
        assertNull(histogram(20, false, 1).get(WeatherKind.MOTE_SWARM));
        int young = histogram(0, true, 1).get(WeatherKind.MOTE_SWARM), old = histogram(20, true, 1).get(WeatherKind.MOTE_SWARM);
        assertTrue(young * 4 < old, "young " + young + " old " + old);
    }

    @Test
    void emberBoostMakesEmberFallMoreLikely() {
        int plain = histogram(20, false, 1).get(WeatherKind.EMBER_FALL), boosted = histogram(20, false, 1.5).get(WeatherKind.EMBER_FALL);
        assertTrue(boosted > plain, plain + " vs " + boosted);
        assertNull(histogram(20, false, 0).get(WeatherKind.EMBER_FALL));
    }

    @Test
    void pickEdgesStayInRange() {
        assertEquals(WeatherKind.CLEAR, WeatherMath.pick(0.0, 0, true, 1, W));
        assertNotNull(WeatherMath.pick(1.0, 0, true, 1, W));
        WeatherMath.Weights none = new WeatherMath.Weights(new double[5], new double[5], 10);
        assertEquals(WeatherKind.CLEAR, WeatherMath.pick(0.5, 3, true, 1, none));
    }

    @Test
    void durationsStayWithinTheirBounds() {
        for (WeatherKind k : new WeatherKind[] {WeatherKind.DRAGON_STORM, WeatherKind.EMBER_FALL, WeatherKind.HUSH, WeatherKind.MOTE_SWARM}) {
            assertEquals(T.minTicks()[k.ordinal()], WeatherMath.duration(k, 0, T));
            assertEquals(T.maxTicks()[k.ordinal()], WeatherMath.duration(k, 0.99999999, T));
        }
    }

    @Test
    void aWeatherRunsItsCourseThenCoolsDown() {
        WeatherMath.State s = WeatherMath.State.CLEAR;
        // By day at age 0 clear is 6 of 10, storm the next 1: a roll of 0.65 is a storm.
        s = WeatherMath.step(s, 100, false, 0, 1, 0.65, 0.0, W, T);
        assertEquals(WeatherKind.DRAGON_STORM, s.kind());
        assertEquals(100, s.start());
        assertEquals(200, s.until());
        assertSame(s, WeatherMath.step(s, 150, false, 0, 1, 0.65, 0, W, T), "the storm ended early");
        s = WeatherMath.step(s, 200, false, 0, 1, 0.65, 0, W, T);
        assertEquals(WeatherKind.CLEAR, s.kind());
        assertEquals(1200, s.nextAllowed());
        assertSame(s, WeatherMath.step(s, 1199, false, 0, 1, 0.65, 0, W, T), "a weather started inside the cooldown");
        assertEquals(WeatherKind.DRAGON_STORM, WeatherMath.step(s, 1200, false, 0, 1, 0.65, 0, W, T).kind());
        // A clear roll keeps it clear, with no new cooldown.
        WeatherMath.State c = WeatherMath.step(s, 1300, false, 0, 1, 0.1, 0, W, T);
        assertSame(s, c);
    }

    @Test
    void aMoteSwarmEndsAtDawn() {
        WeatherMath.State s = WeatherMath.force(WeatherKind.MOTE_SWARM, 0, 10000);
        assertSame(s, WeatherMath.step(s, 50, true, 0, 1, 0, 0, W, T));
        WeatherMath.State dawn = WeatherMath.step(s, 60, false, 0, 1, 0, 0, W, T);
        assertEquals(WeatherKind.CLEAR, dawn.kind());
        assertEquals(60 + 4000, dawn.nextAllowed());
    }

    @Test
    void forcingClearHasNoCooldown() {
        WeatherMath.State s = WeatherMath.force(WeatherKind.CLEAR, 500, 0);
        assertEquals(500, s.nextAllowed());
        assertEquals(0, WeatherMath.remaining(s, 500));
        assertEquals(40, WeatherMath.remaining(WeatherMath.force(WeatherKind.HUSH, 0, 40), 0));
    }

    @Test
    void nightIsTheMoonsHours() {
        assertFalse(WeatherMath.night(6000));
        assertTrue(WeatherMath.night(18000));
        assertTrue(WeatherMath.night(24000 * 5 + 13000));
        assertFalse(WeatherMath.night(23000));
        assertFalse(WeatherMath.night(-1000));
    }

    @Test
    void intensityRampsInAndOut() {
        assertEquals(0, WeatherMath.intensity(0, 10, 110, 20));
        assertEquals(0.5, WeatherMath.intensity(20, 10, 110, 20), 1e-9);
        assertEquals(1, WeatherMath.intensity(60, 10, 110, 20));
        assertEquals(0, WeatherMath.intensity(110, 10, 110, 20));
        assertEquals(1, WeatherMath.intensity(10, 10, 110, 0));
    }

    @Test
    void strikeGapsStayInBounds() {
        assertEquals(40, WeatherMath.strikeGap(0, 40, 160));
        assertEquals(160, WeatherMath.strikeGap(0.9999999, 40, 160));
        assertEquals(40, WeatherMath.strikeGap(0.5, 40, 10));
    }
}
