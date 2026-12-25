package io.github.rowena151.endoverhaul.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WyrmRulesTest {
    @Test
    void itsBackHasNoStepsOneWouldFallOver() {
        for (double b = 0.5; b < WyrmRules.LENGTH - 6; b += 0.1) {
            assertTrue(WyrmRules.width(b) > 1.2, "too narrow to stand on " + b + " behind its head: " + WyrmRules.width(b));
            assertTrue(Math.abs(WyrmRules.back(b + 0.1) - WyrmRules.back(b)) < 0.2, "a step " + b + " behind its head");
        }
        assertTrue(WyrmRules.back(WyrmRules.middle(WyrmRules.ISLETS[0])) > WyrmRules.back(WyrmRules.middle(WyrmRules.ISLETS[0] + 3)) + 0.2, "one does not stand higher on the ground it carries");
    }

    @Test
    void itRollsOnceLinkAfterLink() {
        for (int i = 0; i < WyrmRules.LINKS; i++) {
            double was = 0, most = 0;
            for (int t = 0; t <= WyrmRules.rollEnds(); t++) {
                double r = WyrmRules.roll(i, t);
                if (r > 0) assertTrue(r >= was, "link " + i + " turns back");
                most = Math.max(most, was = r);
            }
            assertTrue(most > 340, "link " + i + " gets only " + most + " degrees round");
            assertEquals(0, WyrmRules.roll(i, WyrmRules.rollEnds()), "link " + i + " is not back up at the end");
        }
        assertTrue(WyrmRules.roll(0, 13) > 170 && WyrmRules.roll(25, 13) == 0, "all of it rolls at once");
    }

    @Test
    void itsStarsAreWhereItIsOpen() {
        assertEquals(1.5, WyrmRules.share(true, false, false, 3, 1.5, 0.5, 0.2, 0.4));
        assertEquals(0.75, WyrmRules.share(true, true, false, 3, 1.5, 0.5, 0.2, 0.4));
        assertEquals(0.2, WyrmRules.share(false, false, false, 1, 1.5, 0.5, 0.2, 0.4));
        assertEquals(0.4, WyrmRules.share(false, true, true, 1, 1.5, 0.5, 0.2, 0.4));
        assertEquals(1, WyrmRules.share(false, true, false, 0, 1.5, 0.5, 0.2, 0.4));
        for (int s : WyrmRules.STARS) for (int i : WyrmRules.ISLETS) assertTrue(Math.abs(s - i) > 2, "a star sits in the ground it carries");
    }
}
