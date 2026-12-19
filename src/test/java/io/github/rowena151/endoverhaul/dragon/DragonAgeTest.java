package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DragonAgeTest {
    @Test
    void stepsClimbOnePerStepLengthAndStopAtTheOldest() {
        assertEquals(0, DragonAge.step(0, 100, 3));
        assertEquals(0, DragonAge.step(-5, 100, 3));
        assertEquals(0, DragonAge.step(99, 100, 3));
        assertEquals(1, DragonAge.step(100, 100, 3));
        assertEquals(3, DragonAge.step(350, 100, 3));
        assertEquals(3, DragonAge.step(1_000_000, 100, 3));
        assertEquals(3, DragonAge.step(5, 0, 3));
    }

    @Test
    void theLookIsYoungFirstOldLastPlainBetween() {
        assertEquals(DragonAge.YOUNG, DragonAge.look(0, 3));
        assertEquals(DragonAge.ADULT, DragonAge.look(1, 3));
        assertEquals(DragonAge.ADULT, DragonAge.look(2, 3));
        assertEquals(DragonAge.OLD, DragonAge.look(3, 3));
        assertEquals(DragonAge.ADULT, DragonAge.look(0, 0));
    }

    @Test
    void paramsEaseFromYoungToOld() {
        var young = new DragonAge.Params(0.9, 1.2, 0.7, 0.8);
        var old = new DragonAge.Params(1.1, 0.8, 1.5, 1.3);
        assertEquals(young, DragonAge.Params.at(0, 4, young, old));
        assertEquals(old, DragonAge.Params.at(4, 4, young, old));
        var mid = DragonAge.Params.at(2, 4, young, old);
        assertEquals(1.0, mid.scale(), 1e-9);
        assertEquals(1.0, mid.speed(), 1e-9);
        assertEquals(1.1, mid.breathLength(), 1e-9);
        // older is slower with a longer, heavier breath, every step of the way
        for (int s = 1; s <= 4; s++) {
            var a = DragonAge.Params.at(s - 1, 4, young, old);
            var b = DragonAge.Params.at(s, 4, young, old);
            assertTrue(b.speed() < a.speed() && b.breathLength() > a.breathLength() && b.breathSize() > a.breathSize());
        }
    }

    @Test
    void aDragonThatCameBackStartsYoung() {
        // never killed: as old as the world
        assertEquals(500_000, DragonAge.ageTicks(true, 10, 10, 500_000));
        // resummoned (or returned) at 400 000: young again
        assertEquals(100_000, DragonAge.ageTicks(true, 10, 400_000, 500_000));
        assertEquals(-1, DragonAge.ageTicks(false, 10, 400_000, 500_000));
    }
}
