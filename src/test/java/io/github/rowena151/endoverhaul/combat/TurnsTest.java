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
        assertTrue(t.claim(YOU, 1, 100, 20, 2, 9));
        assertFalse(t.claim(YOU, 2, 100, 20, 2, 9), "two start on the same tick");
        assertFalse(t.claim(YOU, 2, 108, 20, 2, 9), "too close behind the first");
        assertTrue(t.claim(YOU, 2, 109, 20, 2, 9));
        assertFalse(t.claim(YOU, 3, 119, 20, 2, 9), "both places are taken");
        assertTrue(t.claim(OTHER, 3, 119, 20, 2, 9), "another target has its own places");
        t.release(YOU, 1, 119);
        assertTrue(t.claim(YOU, 3, 119, 20, 2, 9));
    }

    @Test
    void aPlaceRunsOutByItself() {
        Turns t = new Turns();
        assertTrue(t.claim(YOU, 1, 0, 20, 1, 0));
        assertFalse(t.claim(YOU, 2, 19, 20, 1, 0));
        assertTrue(t.claim(YOU, 2, 20, 20, 1, 0));
    }

    @Test
    void whoeverHoldsAPlaceMayKeepIt() {
        Turns t = new Turns();
        assertTrue(t.claim(YOU, 1, 0, 10, 1, 9));
        assertTrue(t.claim(YOU, 1, 3, 20, 1, 9), "a follow-up needs no new turn");
        assertTrue(t.open(YOU, 1, 15, 1));
        assertFalse(t.open(YOU, 2, 15, 1));
        assertEquals(1, t.holding(YOU, 2, 15));
        assertFalse(t.claim(YOU, 2, 15, 10, 1, 9));
        assertTrue(t.claim(YOU, 2, 23, 10, 1, 9));
    }

    @Test
    void oldTargetsAreForgotten() {
        Turns t = new Turns();
        for (int i = 0; i < 500; i++) assertTrue(t.claim(new UUID(1, i), i, i * 100L, 10, 1, 5));
        assertEquals(0, t.holding(new UUID(1, 0), -1, 50_000));
    }
}
