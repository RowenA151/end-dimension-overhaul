package io.github.rowena151.endoverhaul.overcharge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ConsumableBoostTest {
    @Test
    void amplifierModeAddsALevel() {
        assertEquals(new ConsumableBoost.Effect(3600, 1), ConsumableBoost.boost(3600, 0, false, true, 1, 1.5));
        assertEquals(new ConsumableBoost.Effect(1, 2), ConsumableBoost.boost(1, 1, true, true, 1, 1.5));
    }

    @Test
    void durationModeStretchesLastingEffectsOnly() {
        assertEquals(new ConsumableBoost.Effect(5400, 0), ConsumableBoost.boost(3600, 0, false, false, 1, 1.5));
        assertEquals(new ConsumableBoost.Effect(1, 1), ConsumableBoost.boost(1, 0, true, false, 1, 1.5), "an instant effect gains the level instead");
        assertEquals(new ConsumableBoost.Effect(-1, 1), ConsumableBoost.boost(-1, 0, false, false, 1, 1.5), "an endless effect gains the level instead");
    }

    @Test
    void levelsAreCapped() {
        assertEquals(ConsumableBoost.MAX_AMPLIFIER, ConsumableBoost.boost(100, 126, false, true, 5, 1.0).amplifier());
    }
}
