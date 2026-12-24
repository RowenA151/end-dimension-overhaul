package io.github.rowena151.endoverhaul.endfolk;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EndermanCrowdTest {
    @Test
    void fewerWhereTheEndLives() {
        assertEquals(35, EndermanCrowd.most(0, 289, 0.5, 0.25));
        assertEquals(18, EndermanCrowd.most(1, 289, 0.5, 0.25));
        assertEquals(27, EndermanCrowd.most(0.5, 289, 0.5, 0.25));
        assertEquals(18, EndermanCrowd.most(7, 289, 0.5, 0.25), "life past full is full");
        assertEquals(70, EndermanCrowd.most(0, 578, 0.5, 0.25), "two players far apart: twice as many");
        assertEquals(70, EndermanCrowd.most(0.3, 289, 1, 1), "vanilla's cap");
        assertEquals(0, EndermanCrowd.most(0.3, 289, 0, 0));
    }
}
