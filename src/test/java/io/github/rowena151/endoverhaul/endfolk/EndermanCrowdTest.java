package io.github.rowena151.endoverhaul.endfolk;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EndermanCrowdTest {
    @Test
    void fewerWhereTheEndLives() {
        assertEquals(35, EndermanCrowd.most(0, 70, 0.5, 0.25));
        assertEquals(18, EndermanCrowd.most(1, 70, 0.5, 0.25));
        assertEquals(27, EndermanCrowd.most(0.5, 70, 0.5, 0.25));
        assertEquals(18, EndermanCrowd.most(7, 70, 0.5, 0.25), "life past full is full");
        assertEquals(70, EndermanCrowd.most(0.3, 70, 1, 1), "vanilla's cap");
        assertEquals(0, EndermanCrowd.most(0.3, 70, 0, 0));
    }

    @Test
    void othersKeepTheirPlace() {
        assertEquals(7, EndermanCrowd.mostOthers(70, 10, 1), "one in eleven of 70, rounded up");
        assertEquals(35, EndermanCrowd.mostOthers(70, 10, 10));
        assertEquals(0, EndermanCrowd.mostOthers(70, 10, 0));
    }
}
