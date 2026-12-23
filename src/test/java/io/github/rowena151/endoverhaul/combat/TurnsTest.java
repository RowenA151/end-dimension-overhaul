package io.github.rowena151.endoverhaul.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class TurnsTest {
    private static final UUID YOU = new UUID(0, 1), OTHER = new UUID(0, 2);

    @Test
    void onlySoManyAtOnceAndNeverTogether() {
        Turns t = new Turns();
        assertTrue(t.claim(YOU, 1, 100, 10, 20, 2, 9));
        assertFalse(t.claim(YOU, 2, 100, 10, 20, 2, 9), "two start on the same tick");
        assertFalse(t.claim(YOU, 2, 108, 10, 20, 2, 9), "too close behind the first");
        assertTrue(t.claim(YOU, 2, 109, 10, 20, 2, 9));
        assertFalse(t.claim(YOU, 3, 119, 10, 20, 2, 9), "both places are taken");
        assertTrue(t.claim(OTHER, 3, 119, 10, 20, 2, 9), "another target has its own places");
        t.release(YOU, 1, 119);
        assertTrue(t.claim(YOU, 3, 119, 10, 20, 2, 9));
    }

    @Test
    void aPlaceRunsOutByItself() {
        Turns t = new Turns();
        assertTrue(t.claim(YOU, 1, 0, 10, 20, 1, 0));
        assertFalse(t.claim(YOU, 2, 19, 10, 20, 1, 0));
        assertTrue(t.claim(YOU, 2, 20, 10, 20, 1, 0));
    }

    @Test
    void whoeverHoldsAPlaceMayKeepIt() {
        Turns t = new Turns();
        assertTrue(t.claim(YOU, 1, 0, 10, 10, 1, 9));
        assertTrue(t.claim(YOU, 1, 3, 10, 20, 1, 9), "a follow-up needs no new turn");
        assertTrue(t.open(YOU, 1, 15, 1));
        assertFalse(t.open(YOU, 2, 15, 1));
        assertEquals(1, t.holding(YOU, 2, 15));
        assertFalse(t.claim(YOU, 2, 15, 10, 10, 1, 9));
        assertTrue(t.claim(YOU, 2, 23, 10, 10, 1, 9));
    }

    @Test
    void oldTargetsAreForgotten() {
        Turns t = new Turns();
        for (int i = 0; i < 500; i++) assertTrue(t.claim(new UUID(1, i), i, i * 100L, 10, 10, 1, 5));
        assertEquals(0, t.holding(new UUID(1, 0), -1, 50_000));
    }

    @Test
    void noTwoBlowsLandTogether() {
        Turns t = new Turns();
        assertTrue(t.claim(YOU, 1, 0, 30, 40, 3, 11));
        assertFalse(t.claim(YOU, 2, 15, 10, 20, 3, 11), "a quick blow would fall on top of the slow one");
        assertTrue(t.claim(YOU, 2, 15, 26, 36, 3, 11));
        t.release(YOU, 1, 30);
        assertFalse(t.claim(YOU, 1, 30, 12, 22, 3, 11), "nor may a follow-up");
        t.release(YOU, 2, 41);
        assertFalse(t.claim(YOU, 1, 41, 10, 20, 3, 11), "a landed blow still counts");
        assertTrue(t.claim(YOU, 1, 41, 11, 20, 3, 11));
    }

    @Test
    void aDiveKeepsTheTimeBeforeItClear() {
        Turns t = new Turns();
        assertTrue(t.claim(YOU, 1, 0, 20, 30, 3, 11));
        assertFalse(t.claim(YOU, 2, 24, 20, 30, 3, 11, 30), "a blow lands 24 ticks before the dive");
        assertFalse(t.claim(YOU, 3, 34, -5, 1, 3, 11), "refused, and forgets nothing");
        assertFalse(t.claim(YOU, 2, 29, 20, 30, 3, 11, 30));
        assertTrue(t.claim(YOU, 2, 30, 20, 30, 3, 11, 30));
        assertFalse(t.claim(YOU, 1, 31, 5, 30, 3, 11), "nor may a follow-up slip in before a dive that is coming");
        assertTrue(t.claim(YOU, 3, 41, 20, 30, 3, 11), "others wait only the usual time to begin, and to land behind it");
    }

    @Test
    void aBlowWithNoClearTimeOnlyKeepsTheGap() {
        Turns t = new Turns();
        assertTrue(t.claim(YOU, 1, 0, 10, 15, 3, 11));
        assertFalse(t.claim(YOU, 2, 11, 9, 20, 3, 11, 0));
        assertTrue(t.claim(YOU, 2, 11, 10, 20, 3, 11, 0));
    }
}
