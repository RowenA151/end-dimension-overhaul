package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class InvertedShelfTest {
    private static final InvertedShelf.Settings S = InvertedShelf.Settings.DEFAULT;

    private static InvertedShelf.Column col(InvertedShelf iv, int x, int z, double f, double radius, double strength) {
        InvertedShelf.Column c = new InvertedShelf.Column();
        iv.column(x, z, f, radius, strength, c);
        return c;
    }

    @Test
    void bigIslandsHangFarBelowTheirVanillaBottom() {
        InvertedShelf iv = InvertedShelf.of(1, S);
        double deepest = 1e9;
        for (int x = 0; x < 200; x++)
            for (int z = 0; z < 60; z += 3) {
                InvertedShelf.Column c = col(iv, x, z, 80, 70, 1);
                assertTrue(c.any(), "a plateau column hangs nothing");
                assertTrue(c.top > TallTerrain.vanillaBottom(80), "the range does not join the island");
                assertTrue(c.bottom < TallTerrain.vanillaBottom(80) - 1, "no hanging underside at " + x + "," + z);
                assertTrue(c.bottom >= S.floor(), "hangs below the floor");
                deepest = Math.min(deepest, c.bottom);
            }
        assertTrue(deepest < TallTerrain.vanillaBottom(80) - S.baseMax(), "no spire reaches past the terraces: " + deepest);
    }

    @Test
    void nothingHangsOutsideAPatchOrUnderSmallIslandsOrRims() {
        InvertedShelf iv = InvertedShelf.of(2, S);
        for (int x = 0; x < 64; x++) {
            assertFalse(col(iv, x, 5, 80, 70, 0).any(), "hangs outside a patch");
            assertFalse(col(iv, x, 5, 80, S.minRadius() - 1, 1).any(), "a small island hangs");
            assertFalse(col(iv, x, 5, S.rimF() - 1, 70, 1).any(), "a thin rim hangs");
            InvertedShelf off = InvertedShelf.of(2, new InvertedShelf.Settings(false, S.edgeRamp(), S.minRadius(), S.fullRadius(), S.rimF(), S.baseMax(),
                    S.baseStep(), S.baseJagScale(), S.spireCell(), S.spireChance(), S.spireMinR(), S.spireMaxR(), S.spireMinLen(), S.spireMaxLen(),
                    S.tierHeight(), S.shelfChance(), S.shelfEvery(), S.shelfOut(), S.shelfThick(), S.floor(), S.thickExp(), S.thinDepth(),
                    S.jagShare(), S.thinSpire(), S.fadeRadius(), S.reachUp(), S.shelfTaper(), S.innerF()));
            assertFalse(col(off, x, 5, 80, 70, 1).any(), "hangs when off");
        }
    }

    @Test
    void theUndersideIsTerracedFlat() {
        InvertedShelf iv = InvertedShelf.of(3, S);
        for (int x = 0; x < 100; x++) {
            InvertedShelf.Column c = col(iv, x, 7, 60, 70, 1);
            assertEquals(0, Math.floorMod((long) c.base, (long) S.baseStep()), "terrace off the step grid: " + c.base);
        }
    }

    /** The range thins toward the island's edge: at the rim only a bare lip is left, inside it hangs fully. */
    @Test
    void theRangeGoesTowardTheEdgeAndLeavesABareLip() {
        InvertedShelf iv = InvertedShelf.of(8, S);
        double lip = 0, inside = 0;
        for (int x = 0; x < 400; x++) {
            InvertedShelf.Column a = col(iv, x, 9, S.rimF() + 3, 50, 1), b = col(iv, x, 9, S.innerF() + 10, 50, 1);
            assertTrue(a.any(), "the lip is no part of the Shelf");
            assertEquals(0, a.shelves, "a shelf at the edge");
            lip = Math.max(lip, TallTerrain.vanillaBottom(S.rimF() + 3) - a.bottom);
            inside = Math.max(inside, TallTerrain.vanillaBottom(S.innerF() + 10) - b.bottom);
        }
        assertTrue(lip <= 3, "something hangs at the edge: " + lip);
        assertTrue(inside > 15, "nothing hangs inside: " + inside);
    }

    /** The rolling underside can be walked head down: neighbouring columns (off the spires) seldom step more than a block. */
    @Test
    void theUndersideCanBeWalked() {
        InvertedShelf iv = InvertedShelf.of(9, S);
        int steep = 0;
        double last = col(iv, 0, 3, 60, 50, 1).base;
        for (int x = 1; x < 1000; x++) {
            double b = col(iv, x, 3, 60, 50, 1).base;
            if (Math.abs(b - last) > 1) steep++;
            last = b;
        }
        assertTrue(steep < 10, "steps too high to walk: " + steep);
    }

    @Test
    void spiresNarrowTierByTierToANeedle() {
        InvertedShelf iv = InvertedShelf.of(4, S);
        int found = 0;
        for (int ci = 0; ci < 40; ci++) {
            InvertedShelf.Spire sp = iv.spire(ci, 0, 1);
            if (sp == null) continue;
            found++;
            assertTrue(sp.r() <= S.spireMaxR() + 1e-9 && sp.tiers() >= 2);
            for (int t = 1; t < sp.tiers(); t++) assertTrue(InvertedShelf.tierRadius(sp, t) < InvertedShelf.tierRadius(sp, t - 1));
            assertTrue(InvertedShelf.tierRadius(sp, sp.tiers() - 1) < 1.5, "no needle tip");
        }
        assertTrue(found > 10, "too few spires: " + found);
    }

    /** Shelves jut out past the tier above them, so their tops have open air over them: ledges to stand on. */
    @Test
    void shelvesAreLedgesWithAirOverThem() {
        int ledges = 0;
        for (long seed = 0; seed < 4; seed++) {
            InvertedShelf iv = InvertedShelf.of(seed, S);
            for (int x = 0; x < 120; x++)
                for (int z = 0; z < 120; z++) {
                    InvertedShelf.Column c = col(iv, x, z, 80, 70, 1);
                    for (int i = 0; i < c.shelves; i++) {
                        assertTrue(c.shelfTop[i] - c.shelfBottom[i] >= 1);
                        // a shelf wholly inside the hanging rock adds nothing and is dropped
                        assertFalse(c.shelfBottom[i] >= c.bottom - 0.01 && c.shelfTop[i] <= c.top + 0.01, "a shelf inside the rock was kept");
                        if (c.shelfTop[i] + 2 < c.bottom) ledges++;
                    }
                }
        }
        assertTrue(ledges > 50, "too few ledges: " + ledges);
    }

    @Test
    void densityMatchesTheIntervals() {
        InvertedShelf iv = InvertedShelf.of(5, S);
        InvertedShelf.Column c = col(iv, 30, 30, 80, 70, 1);
        for (int y = -40; y < 60; y++) {
            boolean main = y > c.bottom && y < c.top;
            boolean shelf = false;
            for (int i = 0; i < c.shelves; i++) shelf |= y > c.shelfBottom[i] && y < c.shelfTop[i];
            assertEquals(main || shelf, InvertedShelf.density(c, y) > 0, "y " + y);
        }
    }

    /** The hanging range is a pure function of seed and position: the same column twice is the same rock. */
    @Test
    void sameSeedSameRock() {
        InvertedShelf a = InvertedShelf.of(6, S);
        for (int x = 0; x < 50; x++) {
            InvertedShelf.Column p = col(a, x, x * 3, 70, 60, 0.8), q = col(a, x, x * 3, 70, 60, 0.8);
            assertEquals(p.bottom, q.bottom);
            assertEquals(p.shelves, q.shelves);
        }
    }
}
