package io.github.rowena151.endoverhaul.sky;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.sky.GlassPick.Glass;
import io.github.rowena151.endoverhaul.sky.GlassPick.Source;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Which glass a Spyglass Improvements hotkey zoom looks through (a worn one, or in creative a carried one). */
class GlassPickTest {
    @Test
    void noGlassPicksNothing() {
        assertEquals(-1, GlassPick.pick(List.of()));
    }

    @Test
    void firstSightWinsThenAmethystThenSlotOrder() {
        Glass plain = new Glass(false, false), amethyst = new Glass(true, false), sight = new Glass(false, true), both = new Glass(true, true);
        assertEquals(0, GlassPick.pick(List.of(plain, plain)));
        assertEquals(1, GlassPick.pick(List.of(plain, amethyst)));
        assertEquals(0, GlassPick.pick(List.of(sight, amethyst)), "the worn First-sight glass names lights, so it counts");
        assertEquals(2, GlassPick.pick(List.of(sight, amethyst, both)));
        assertEquals(1, GlassPick.pick(List.of(amethyst, sight, sight)));
    }

    @Test
    void aRaisedGlassAlwaysCounts() {
        assertEquals(Source.RAISED, GlassPick.source(true, true, true, true, true));
        assertEquals(Source.RAISED, GlassPick.source(true, false, false, false, false));
    }

    @Test
    void theHotkeyZoomReadsAWornGlassElseACarriedOneInCreative() {
        assertEquals(Source.NONE, GlassPick.source(false, false, true, true, true), "not zoomed: the naked eye");
        assertEquals(Source.WORN, GlassPick.source(false, true, true, false, true));
        assertEquals(Source.WORN, GlassPick.source(false, true, true, true, true));
        assertEquals(Source.INVENTORY, GlassPick.source(false, true, false, true, true));
        assertEquals(Source.BARE, GlassPick.source(false, true, false, false, true), "survival: a carried glass is not zoomed through");
        assertEquals(Source.BARE, GlassPick.source(false, true, false, true, false));
    }
}
