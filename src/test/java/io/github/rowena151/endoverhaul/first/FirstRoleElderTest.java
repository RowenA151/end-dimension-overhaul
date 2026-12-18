package io.github.rowena151.endoverhaul.first;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A First that steps out of a well after a Peeled (docs/19) rolls with an Elder chance of 0: never an Elder. */
class FirstRoleElderTest {
    @Test
    void anElderChanceOfNoneNeverGivesAnElderInABigVillage() {
        List<FirstRole> held = List.of(FirstRole.WELLKEEPER, FirstRole.MOURNER);
        for (double roll = 0; roll < 1; roll += 0.05)
            for (double elderRoll = 0; elderRoll < 1; elderRoll += 0.05)
                assertNotEquals(FirstRole.ELDER, FirstRole.next(held, 8, 5, 0.0, roll, elderRoll));
        // ...where the ordinary chance would have made one.
        assertEquals(FirstRole.ELDER, FirstRole.next(held, 8, 5, 0.4, 0.0, 0.0));
    }
}
