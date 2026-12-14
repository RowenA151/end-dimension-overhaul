package io.github.rowena151.endoverhaul.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FateTest {
    @Test
    void parsesGraceAndFate() {
        assertEquals(new Fate(6000, Fate.Kind.DIE), Fate.parse("6000:die"));
        assertEquals(new Fate(168000, Fate.Kind.SHED), Fate.parse(" 168000 : Shed "));
        assertNull(Fate.parse("soon:die"));
        assertNull(Fate.parse("6000:explode"));
        assertNull(Fate.parse("-1:die"));
        assertNull(Fate.parse("6000"));
    }

    @Test
    void graceRunsFromTheClockStart() {
        Fate f = new Fate(6000, Fate.Kind.DIE);
        assertEquals(6000, f.remaining(100, 100));
        assertEquals(1000, f.remaining(100, 5100));
        assertTrue(f.remaining(100, 6100) <= 0);
        assertEquals(6000, f.remaining(500, 100), "a clock in the future counts as just started");
    }
}
