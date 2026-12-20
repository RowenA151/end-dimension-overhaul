package io.github.rowena151.endoverhaul.anim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class IdleCycleTest {
    @Test
    void holdsOneClipThroughASlotAndUsesEveryVariation() {
        int[] seen = new int[4];
        int changes = 0, last = -1;
        for (long t = 0; t < 200 * 400; t++) {
            int p = IdleCycle.pick(t, 17, 4, 200, 0.4);
            assertTrue(p >= 0 && p < 4);
            seen[p]++;
            if (p != last) changes++;
            last = p;
        }
        for (int i = 0; i < 4; i++) assertTrue(seen[i] > 0, "clip " + i + " never played");
        assertTrue(seen[0] > seen[1] && seen[0] > seen[2], "the main idle plays most");
        assertTrue(changes <= 401, "changes only at slot edges");
    }

    @Test
    void picksChangeOnlyWhereThePhaseWrapsAround() {
        for (int seed = 0; seed < 20; seed++)
            for (long t = 0; t < 2000; t++)
                if (IdleCycle.phase(t + 1, seed, 150) > IdleCycle.phase(t, seed, 150))
                    assertEquals(IdleCycle.pick(t, seed, 5, 150, 0.0), IdleCycle.pick(t + 1, seed, 5, 150, 0.0), "changed mid-slot at " + t);
    }

    @Test
    void creaturesDoNotChangeTogether() {
        int differ = 0;
        for (int seed = 0; seed < 40; seed++) if (IdleCycle.pick(1000, seed, 4, 200, 0.4) != IdleCycle.pick(1000, seed + 1, 4, 200, 0.4)) differ++;
        assertTrue(differ > 10);
        assertEquals(0, IdleCycle.pick(5, 3, 1, 200, 0.0));
        int neg = IdleCycle.pick(-500, 3, 3, 200, 0.5);
        assertTrue(neg >= 0 && neg < 3);
    }
}
