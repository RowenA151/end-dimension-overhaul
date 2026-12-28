package io.github.rowena151.endoverhaul.gravity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.rowena151.endoverhaul.gravity.UpfallCrystalBlock.End;
import io.github.rowena151.endoverhaul.gravity.UpfallCrystalBlock.Part;
import org.junit.jupiter.api.Test;

class UpfallPartTest {
    @Test
    void aStandingCrystalHasAFootAShaftAndAPoint() {
        assertEquals(Part.FOOT, Part.of(true, false, End.AIR, End.ROCK, false));
        assertEquals(Part.SHAFT, Part.of(true, true, End.AIR, End.AIR, true));
        assertEquals(Part.TIP, Part.of(false, true, End.AIR, End.AIR, true));
    }

    @Test
    void aHangingOneIsTheSameTurnedOver() {
        assertEquals(Part.HEAD, Part.of(false, true, End.ROCK, End.AIR, false));
        assertEquals(Part.DROP, Part.of(true, false, End.AIR, End.AIR, false));
        assertEquals(Part.STUB_DOWN, Part.of(false, false, End.ROCK, End.AIR, false));
    }

    @Test
    void anEndWithSomethingOnItIsBroken() {
        assertEquals(Part.BROKEN, Part.of(false, true, End.THING, End.AIR, false));
        assertEquals(Part.BROKEN_DOWN, Part.of(true, false, End.AIR, End.THING, false));
    }

    @Test
    void setInAmongBlocksItIsRough() {
        assertEquals(Part.ROUGH, Part.of(false, false, End.ROCK, End.ROCK, false));
        assertEquals(Part.ROUGH, Part.of(false, false, End.AIR, End.ROCK, true));
        assertEquals(Part.STUB, Part.of(false, false, End.AIR, End.ROCK, false));
    }
}
