package io.github.rowena151.endoverhaul.first;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FirstRoleTest {
    @Test
    void theWellkeeperComesFirst() {
        assertEquals(FirstRole.WELLKEEPER, FirstRole.next(List.of(), 5, 5, 1.0, 0.3, 0.0));
        assertEquals(FirstRole.WELLKEEPER, FirstRole.next(List.of(FirstRole.MENDER), 5, 5, 1.0, 0.3, 0.0));
    }

    @Test
    void anElderOnlyInBigVillages() {
        assertEquals(FirstRole.ELDER, FirstRole.next(List.of(FirstRole.WELLKEEPER), 5, 5, 0.5, 0.0, 0.1));
        assertTrue(FirstRole.next(List.of(FirstRole.WELLKEEPER), 4, 5, 1.0, 0.0, 0.0) != FirstRole.ELDER);
        assertTrue(FirstRole.next(List.of(FirstRole.WELLKEEPER), 5, 5, 0.5, 0.0, 0.9) != FirstRole.ELDER);
        assertTrue(FirstRole.next(List.of(FirstRole.WELLKEEPER, FirstRole.ELDER), 5, 5, 1.0, 0.0, 0.0) != FirstRole.ELDER);
    }

    @Test
    void everyOrdinaryRoleOnceBeforeRepeats() {
        for (double roll : new double[] {0, 0.3, 0.6, 0.99}) {
            List<FirstRole> held = new ArrayList<>(List.of(FirstRole.WELLKEEPER));
            for (int i = 0; i < 4; i++) held.add(FirstRole.next(held, 5, 99, 0, roll, 1));
            assertTrue(held.containsAll(List.of(FirstRole.MOURNER, FirstRole.MENDER, FirstRole.GATHERER, FirstRole.WAYFINDER)), held.toString());
        }
    }

    @Test
    void theSuccessorIsARepeatThenTheRoleless() {
        assertEquals(2, FirstRole.successor(List.of(FirstRole.MENDER, FirstRole.ELDER, FirstRole.MENDER)));
        assertEquals(1, FirstRole.successor(List.of(FirstRole.ELDER, FirstRole.NONE)));
        assertEquals(1, FirstRole.successor(List.of(FirstRole.ELDER, FirstRole.MOURNER)));
        assertEquals(0, FirstRole.successor(List.of(FirstRole.ELDER)));
        assertEquals(-1, FirstRole.successor(List.of()));
    }
}
