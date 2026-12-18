package io.github.rowena151.endoverhaul.first;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

class TrinketGiftsTest {
    @Test
    void parsesCountsAndWeightsAndSkipsJunk() {
        var g = TrinketGifts.parse(List.of("minecraft:diamond=3", "minecraft:emerald*4=5", "bad", "x=0", "y*0=2", "z*q=1", " minecraft:end_rod * 2 = 1 "));
        assertEquals(List.of(new TrinketGifts.Gift("minecraft:diamond", 1, 3), new TrinketGifts.Gift("minecraft:emerald", 4, 5),
                new TrinketGifts.Gift("minecraft:end_rod", 2, 1)), g);
        assertEquals(9, TrinketGifts.totalWeight(g));
    }

    @Test
    void rollsLandOnTheirWeights() {
        var g = TrinketGifts.parse(List.of("a=3", "b*4=5", "c=1"));
        assertEquals("a", TrinketGifts.pick(g, 0).id());
        assertEquals("a", TrinketGifts.pick(g, 2).id());
        assertEquals("b", TrinketGifts.pick(g, 3).id());
        assertEquals("b", TrinketGifts.pick(g, 7).id());
        assertEquals("c", TrinketGifts.pick(g, 8).id());
        assertEquals("c", TrinketGifts.pick(g, 99).id());
        assertEquals("a", TrinketGifts.pick(g, -5).id());
        assertNull(TrinketGifts.pick(List.of(), 0));
    }
}
