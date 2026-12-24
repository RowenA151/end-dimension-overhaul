package io.github.rowena151.endoverhaul.home;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HomeStateTest {
    private static final long WAIT = 1000;

    @Test
    void anOwnerIsReplacedOnlyAfterTheWait() {
        HomeState s = new HomeState(1);
        assertTrue(s.lived());
        assertTrue(s.lose(0, 500));
        assertFalse(s.lose(0, 900), "the dead die once");
        assertFalse(s.settle(1499, WAIT));
        assertEquals(0.5, s.near(1000, WAIT), 1e-9);
        assertTrue(s.settle(1500, WAIT));
        assertTrue(s.lived());
        assertEquals(HomeState.WHOLE, s.health(0), "the next one is unhurt");
        assertEquals(HomeState.NONE, s.since());
    }

    @Test
    void aPairIsGoneOnlyWhenBothAre() {
        HomeState s = new HomeState(2);
        s.lose(0, 100);
        assertTrue(s.lived());
        assertFalse(s.settle(100 + WAIT, WAIT), "a widowed one is not joined by another");
        s.lose(1, 400);
        assertFalse(s.lived());
        assertFalse(s.settle(399 + WAIT, WAIT), "the wait counts from the second death");
        assertTrue(s.settle(400 + WAIT, WAIT));
        assertTrue(s.alive(0) && s.alive(1));
    }

    @Test
    void woundsStay() {
        HomeState s = new HomeState(1);
        assertTrue(s.wound(0, 33));
        assertFalse(s.wound(0, 33), "nothing new to save");
        assertEquals(33, s.health(0));
        s.lose(0, 5);
        assertFalse(s.wound(0, 20), "the dead do not heal");
    }

    @Test
    void withoutItsHeartNobodyComesUntilAnotherIsSet() {
        HomeState s = new HomeState(1);
        s.end();
        assertTrue(s.lived(), "a living owner outlives its heart");
        s.lose(0, 100);
        assertFalse(s.settle(100 + 50 * WAIT, WAIT));
        assertEquals(0, s.near(100 + 50 * WAIT, WAIT));
        s.restart(200_000);
        assertFalse(s.settle(200_000 + WAIT - 1, WAIT), "the wait starts when the heart is set");
        assertTrue(s.settle(200_000 + WAIT, WAIT));
    }

    @Test
    void savedAndLoadedItIsTheSame() {
        HomeState s = new HomeState(2);
        s.wound(0, 12.5F);
        s.lose(1, 77);
        s.end();
        HomeState t = HomeState.unpack(s.pack());
        assertArrayEquals(s.pack(), t.pack());
        assertEquals(12.5F, t.health(0));
        assertFalse(t.alive(1));
        assertTrue(t.ended());
        assertTrue(HomeState.unpack(new long[0]).lived());
    }
}
