package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class LatticeGlimpseTest {
    @Test
    void passingWellsAreInRangeNearestFirstCappedAndNeverTheStartOrTheEnd() {
        List<int[]> sites = new ArrayList<>();
        for (int i = 0; i < 40; i++) sites.add(new int[] {i * 100, 50});
        var out = LatticeGlimpse.passing(sites, 1000, 0, 1200, 5, 48, List.of(new int[] {1000, 40}, new int[] {9999, 9999}));
        assertEquals(5, out.size());
        double last = -1;
        for (int[] s : out) {
            double d = Math.hypot(s[0] + 0.5 - 1000, s[1] + 0.5);
            assertTrue(d >= last, "not nearest first");
            assertTrue(d <= 1200);
            assertFalse(s[0] == 1000, "the well the trip began at was shown as passing");
            last = d;
        }
        assertTrue(LatticeGlimpse.passing(sites, 1000, 0, 1200, 0, 48, List.of()).isEmpty());
        assertEquals(2, LatticeGlimpse.passing(sites, 0, 0, 120, 99, 0, List.of()).size(), "range not kept");
    }

    @Test
    void aDivertOnlyEverShortensATripAndNeverPicksTheStartWell() {
        // At (500, 0), bound for (2000, 0), begun at (0, 0).
        assertTrue(LatticeGlimpse.divertable(900, 300, 500, 0, 2000, 0, 0, 0, 48));
        assertFalse(LatticeGlimpse.divertable(10, 0, 500, 0, 2000, 0, 0, 0, 48), "the start well");
        assertFalse(LatticeGlimpse.divertable(2010, 0, 500, 0, 2000, 0, 0, 0, 48), "the well already bound for");
        assertFalse(LatticeGlimpse.divertable(500, 1700, 500, 0, 2000, 0, 0, 0, 48), "a well farther off than the far end");
    }

    @Test
    void theAimedPickIsInsideTheConeOnly() {
        var dirs = List.of(LatticeSky.dir(0, 0), LatticeSky.dir(Math.toRadians(90), 0), LatticeSky.dir(Math.toRadians(3), Math.toRadians(1)));
        LatticeSky.Dir look = LatticeGlimpse.look(0, 0); // yaw 0 looks south (+z)
        assertTrue(look.z() > 0.99);
        assertEquals(0, LatticeGlimpse.aimed(dirs, look, 6));
        assertEquals(2, LatticeGlimpse.aimed(dirs, LatticeGlimpse.look(4, -1), 6), "not the nearest in the cone");
        assertEquals(-1, LatticeGlimpse.aimed(dirs, LatticeGlimpse.look(45, 0), 6), "a pick outside the cone");
        // The look agrees with the sky's own bearing maths: yaw 90 looks west (-x), the way dir(90 degrees) points.
        assertEquals(1, LatticeGlimpse.aimed(dirs, LatticeGlimpse.look(90, 0), 6));
        // Pitch -30 looks up.
        assertTrue(LatticeGlimpse.look(0, -30).y() > 0.49);
    }

    @Test
    void aWellBehindTheBoundFigureCanNeverBePicked() {
        LatticeSky.Dir bound = LatticeSky.dir(0, 0);
        assertFalse(LatticeGlimpse.clearOf(LatticeSky.dir(Math.toRadians(10), 0), bound, 18, 6), "a well inside the bound figure");
        assertFalse(LatticeGlimpse.clearOf(LatticeSky.dir(Math.toRadians(23), 0), bound, 18, 6), "a well within the cone of its edge");
        assertTrue(LatticeGlimpse.clearOf(LatticeSky.dir(Math.toRadians(40), 0), bound, 18, 6));
        assertEquals(90, LatticeGlimpse.degrees(LatticeSky.dir(0, 0), LatticeSky.dir(Math.toRadians(90), 0)), 1e-6);
    }

    @Test
    void signsAreOneOfEachKindNearestFirst() {
        var s = LatticeGlimpse.signs(List.of(new LatticeGlimpse.Found(LatticeGlimpse.Sign.QUARRY, 300), new LatticeGlimpse.Found(LatticeGlimpse.Sign.CITY, 120),
                new LatticeGlimpse.Found(LatticeGlimpse.Sign.CITY, 60), new LatticeGlimpse.Found(LatticeGlimpse.Sign.DOMAIN, 300)), 8);
        assertEquals(List.of(LatticeGlimpse.Sign.CITY, LatticeGlimpse.Sign.QUARRY, LatticeGlimpse.Sign.DOMAIN), s.stream().map(LatticeGlimpse.Found::sign).toList());
        assertEquals(60, s.get(0).distance());
        assertEquals(1, LatticeGlimpse.signs(s, 1).size());
    }
}
