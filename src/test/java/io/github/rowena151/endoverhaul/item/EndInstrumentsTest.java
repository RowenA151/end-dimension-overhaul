package io.github.rowena151.endoverhaul.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EndInstrumentsTest {
    @Test
    void matchesTheOverworldSun() {
        assertEquals(0.0, EndInstruments.overworldTimeOfDay(6000), 1e-9);   // noon
        assertEquals(0.5, EndInstruments.overworldTimeOfDay(18000), 1e-9);  // midnight
        assertEquals(0.0, EndInstruments.overworldTimeOfDay(6000 + 24000 * 7), 1e-9); // any day
        double dawn = EndInstruments.overworldTimeOfDay(0), dusk = EndInstruments.overworldTimeOfDay(12000);
        assertTrue(dawn > 0.75 && dawn < 1.0, "dawn " + dawn);
        assertTrue(dusk > 0.2 && dusk < 0.25, "dusk " + dusk); // afternoon, just before sunset
    }

    @Test
    void theFaceSettlesOnTheTime() {
        var w = new EndInstruments.Wobble();
        assertEquals(0.3, w.step(0, 0.3), 1e-9);
        double r = 0;
        for (long t = 1; t < 400; t++) r = w.step(t, 0.6);
        assertEquals(0.6, r, 1e-3);
        assertEquals(r, w.step(399, 0.1), 1e-12); // same tick: no step
    }
}
