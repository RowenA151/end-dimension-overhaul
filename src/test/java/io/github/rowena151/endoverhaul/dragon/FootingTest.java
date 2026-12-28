package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.dragon.Footing.Blow;
import io.github.rowena151.endoverhaul.dragon.Footing.Ground;
import org.junit.jupiter.api.Test;

/** Where a dragon sets down in the open, and what it reaches whom with there. */
class FootingTest {
    private static final Footing.Kept FREE = (x, z) -> false;

    private static double[] by(Ground g, double fromX, double fromZ, Footing.Kept kept) {
        return Footing.by(g, 0, 0, fromX, fromZ, 9, 24, 5, 2, y -> Math.abs(y - 64) <= 8, kept);
    }

    @Test
    void onFlatGroundItComesDownNearThemOnItsOwnSide() {
        double[] at = by((x, z) -> 64, 60, 0, FREE);
        assertNotNull(at);
        assertEquals(64, at[1]);
        assertEquals(9, Math.hypot(at[0], at[2]), 1);
        assertTrue(at[0] > 8, "on the far side of them");
    }

    @Test
    void neverOverTheVoidOrItsBrink() {
        assertNull(by((x, z) -> Ground.NONE, 60, 0, FREE));
        // an island 20 blocks across: they stand in its middle, and no place on it holds the dragon clear of its edge
        assertNull(by((x, z) -> Math.hypot(x, z) < 10 ? 64 : Ground.NONE, 60, 0, FREE));
        // land on one side only: there, whole under all of it
        Ground shore = (x, z) -> x < 2 ? 64 : Ground.NONE;
        double[] at = by(shore, 60, 0, FREE);
        assertNotNull(at);
        assertTrue(at[0] + 5 <= 2, "it hangs over the brink at " + at[0]);
    }

    @Test
    void neverOnATowerARoofOrASlope() {
        Ground tower = (x, z) -> Math.hypot(x - 12, z) <= 6 ? 100 : 64;
        double[] at = by(tower, 60, 0, FREE);
        assertNotNull(at);
        assertEquals(64, at[1]);
        assertTrue(Math.hypot(at[0] - 12, at[2]) > 10, "against the tower's foot");
        assertNull(by((x, z) -> 64 + x, 60, 0, FREE), "on a slope");
        assertNull(by((x, z) -> 90, 60, 0, FREE), "on a roof far over them");
    }

    @Test
    void itsNestIsKeptFree() {
        double[] at = by((x, z) -> 64, 60, 0, (x, z) -> Math.hypot(x - 12, z) < 18);
        assertNotNull(at);
        assertTrue(Math.hypot(at[0] - 12, at[2]) >= 18);
    }

    private static final Footing.Reach REACH = new Footing.Reach(10, 12, 8, 2.2, 2.4, 4, 40, 130);

    private static Blow blow(double ahead, double right) {
        return REACH.blow(ahead, right);
    }

    @Test
    void itStrikesWithWhatIsNearest() {
        assertEquals(Blow.MAUL, blow(8, 1));
        assertEquals(Blow.SLAP, blow(-9, -1));
        assertEquals(Blow.BUFFET, blow(0, 5));
        assertEquals(Blow.BUFFET, blow(1, 0), "under it");
        assertNull(blow(15, 0));
        assertNull(blow(-15, 0));
        assertNull(blow(0, 12));
    }

    /** Whoever it draws itself up for is struck if they stay, and a few steps are enough not to be. */
    @Test
    void aStepAsideIsEnough() {
        assertTrue(REACH.struck(Blow.MAUL, 8, 0));
        assertFalse(REACH.struck(Blow.MAUL, 8, 3));
        assertTrue(REACH.struck(Blow.SLAP, -9, 1));
        assertFalse(REACH.struck(Blow.SLAP, -9, 3));
        for (double[] at : new double[][] {{0, 5}, {1, 0}, {-3, 6}, {5, 5}})
            if (blow(at[0], at[1]) == Blow.BUFFET) assertTrue(REACH.struck(Blow.BUFFET, at[0], at[1]), at[0] + " " + at[1]);
        assertFalse(REACH.struck(Blow.BUFFET, 0, 9));
    }
}
