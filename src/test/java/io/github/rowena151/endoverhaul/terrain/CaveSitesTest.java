package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class CaveSitesTest {
    private static final CaveSites.Kind GROTTO = new CaveSites.Kind("endoverhaul:weeping_grotto", 0x7E3A91C2D45B0E17L, 256, 15, 22, 0.8,
            18, 24, 10, 14, 2, 0, 2, 4);
    private static final CaveSites.Kind HOLLOW = new CaveSites.Kind("endoverhaul:lantern_hollow", 0x51C3A0F7B2E9D46BL, 256, 15, 22, 0.8,
            18, 24, 10, 14, 2, 0.5, 6, 0);

    @Test
    void sitesSitInsideTheirCellAndTheirBand() {
        CaveSites cs = new CaveSites(7L, List.of(GROTTO), (k, x, z, r) -> 1);
        for (int cx = -4; cx <= 4; cx++)
            for (int cz = -4; cz <= 4; cz++) {
                CaveSites.Site s = cs.site(0, cx, cz);
                assertNotNull(s, "chance 1 gives every cell a site");
                assertEquals(cx, Math.floorDiv(s.x(), GROTTO.cell()));
                assertEquals(cz, Math.floorDiv(s.z(), GROTTO.cell()));
                assertTrue(s.floor() >= GROTTO.floorMin() && s.floor() <= GROTTO.floorMax());
                assertTrue(s.rx() >= GROTTO.rMin() && s.rx() <= GROTTO.rMax());
                assertTrue(CaveSites.inChamber(s, s.x(), s.floor() + 1, s.z(), 0), "the chamber's centre is open");
                assertFalse(CaveSites.inChamber(s, s.x(), s.floor() - 2, s.z(), 0), "the floor is rock");
                assertSame(s, cs.at(s.x(), s.floor() + 1, s.z(), 0));
            }
    }

    @Test
    void theShaftRunsFromTheDomeUpward() {
        CaveSites cs = new CaveSites(11L, List.of(GROTTO), (k, x, z, r) -> 1);
        CaveSites.Site s = cs.site(0, 0, 0);
        for (int y = s.top() - 3; y < s.top() + 40; y++) {
            double[] a = CaveSites.axis(s, y);
            assertTrue(CaveSites.inShaft(s, (int) Math.floor(a[0]), y, (int) Math.floor(a[1]), 1), "shaft blocked at y " + y);
        }
        assertFalse(CaveSites.inShaft(s, s.sx(), s.top() - 6, s.sz(), 0), "the shaft starts at the dome");
    }

    @Test
    void everySpotWithinTheClearanceOfARoomIsNearIt() {
        CaveSites cs = new CaveSites(7L, List.of(GROTTO), (k, x, z, r) -> 1);
        CaveSites.Site s = cs.site(0, 0, 0);
        int cell = GROTTO.cell();
        for (int x = 0; x < cell; x += 3)
            for (int z = 0; z < cell; z += 3)
                if (Math.hypot(x - s.x(), z - s.z()) < s.rx() + 10) assertTrue(cs.nearRoom(x, z, 10), "a room is missed at " + x + " " + z);
        assertFalse(new CaveSites(1L, List.of(GROTTO), (k, x, z, r) -> 0).nearRoom(0, 0, 10));
    }

    @Test
    void theNearestSiteIsTheNearestOfAll() {
        CaveSites cs = new CaveSites(7L, List.of(GROTTO), (k, x, z, r) -> 0.15);
        int c = GROTTO.cell();
        for (int[] p : new int[][] {{0, 0}, {c - 1, 5}, {-3 * c + 7, 2 * c - 2}, {40, -9 * c}}) {
            CaveSites.Site best = null;
            for (int i = -30; i <= 30; i++)
                for (int j = -30; j <= 30; j++) {
                    CaveSites.Site s = cs.site(0, i, j);
                    if (s != null && (best == null || Math.hypot(s.x() - p[0], s.z() - p[1]) < Math.hypot(best.x() - p[0], best.z() - p[1]))) best = s;
                }
            assertSame(best, cs.nearest(0, p[0], p[1], 20 * c));
        }
        assertNull(new CaveSites(7L, List.of(GROTTO), (k, x, z, r) -> 0).nearest(0, 0, 0, 5 * c));
    }

    @Test
    void aFlaredShaftWidensToItsMouth() {
        CaveSites cs = new CaveSites(3L, List.of(HOLLOW), (k, x, z, r) -> 1);
        CaveSites.Site s = cs.site(0, 1, 1);
        double low = CaveSites.shaftRadius(s, s.top(), 0), high = CaveSites.shaftRadius(s, s.top() + 40, 0);
        assertTrue(high > low * 2, "no flare: " + low + " -> " + high);
        assertTrue(high <= HOLLOW.mouthR() * 1.3);
    }

    @Test
    void chanceZeroMeansNoSitesAndTheEarlierKindWins() {
        assertNull(new CaveSites(1L, List.of(GROTTO), (k, x, z, r) -> 0).site(0, 0, 0));
        CaveSites both = new CaveSites(5L, List.of(GROTTO, HOLLOW), (k, x, z, r) -> 1);
        for (int cx = -3; cx <= 3; cx++)
            for (int cz = -3; cz <= 3; cz++) {
                CaveSites.Site h = both.site(1, cx, cz);
                if (h == null) continue;
                for (int gx = cx - 1; gx <= cx + 1; gx++)
                    for (int gz = cz - 1; gz <= cz + 1; gz++) {
                        CaveSites.Site g = both.site(0, gx, gz);
                        double d = Math.hypot(g.x() - h.x(), g.z() - h.z());
                        assertTrue(d >= h.rx() + GROTTO.rMax() + 24, "hollow overlaps a grotto");
                    }
            }
    }

    @Test
    void sameSeedSameSites() {
        CaveSites a = new CaveSites(99L, List.of(GROTTO), (k, x, z, r) -> 0.5), b = new CaveSites(99L, List.of(GROTTO), (k, x, z, r) -> 0.5);
        for (int c = -6; c <= 6; c++) assertEquals(a.site(0, c, -c), b.site(0, c, -c));
    }

    // The shipped breach (cell 720 since Dec 21), so this test never drifts from the default config.
    private static final CaveSites.Breach BREACH_SHAPE = io.github.rowena151.endoverhaul.config.UnderConfig.BREACH_SHAPE;
    private static final CaveSites.Kind BREACH = io.github.rowena151.endoverhaul.config.UnderConfig.BREACH;

    @Test
    void aBreachIsOpenFromTheMouthDownToItsLandingSlab() {
        CaveSites cs = new CaveSites(5L, List.of(BREACH), (k, x, z, r) -> 1);
        for (int c = -3; c <= 3; c++) {
            CaveSites.Site s = cs.site(0, c, -c);
            assertNotNull(s);
            // the shaft's axis is open from the Throat up past the mouth
            for (int y = s.top(); y < 90; y++) {
                double[] a = CaveSites.axis(s, y);
                assertTrue(CaveSites.inShaft(s, (int) Math.floor(a[0]), y, (int) Math.floor(a[1]), 0), "shaft shut at y " + y);
            }
            // the Throat is a bell: wide at its lip, narrowing up
            assertTrue(CaveSites.throatRadius(s, s.floor()) > CaveSites.throatRadius(s, s.top()) + 3);
            for (int y = s.floor(); y <= s.top(); y++) {
                double[] a = CaveSites.axis(s, y);
                assertTrue(CaveSites.inChamber(s, (int) Math.floor(a[0]), y, (int) Math.floor(a[1]), 0), "throat shut at y " + y);
            }
            // under the lip: open down to the slab, whose top is rock right under the axis
            double[] c0 = CaveSites.slabCentre(s);
            int top = CaveSites.slabTop(s), cx = (int) Math.floor(c0[0]), cz = (int) Math.floor(c0[1]);
            assertTrue(top <= -15 && top >= -25);
            assertTrue(CaveSites.inChamber(s, cx, top + 1, cz, 0), "the drop is shut over the slab");
            assertTrue(CaveSites.inSlab(s, cx, top, cz) && CaveSites.inSlab(s, cx, top - 6, cz), "no landing slab under the Throat");
            assertFalse(CaveSites.inSlab(s, cx, top + 1, cz));
            // the forced keel is round the lip, never in the Throat
            double r = CaveSites.throatRadius(s, s.floor()) * CaveSites.wobble(s, 0) + 2;
            assertTrue(CaveSites.inKeel(s, (int) Math.floor(c0[0] + r), s.floor() + 1, cz), "no keel round the lip");
            assertFalse(CaveSites.inKeel(s, cx, s.floor() + 1, cz));
            assertSame(s, cs.at(cx, top, cz, 0), "the landing slab is part of the breach");
        }
    }

    @Test
    void breachLedgesSpiralEveryStepAndAreRock() {
        CaveSites cs = new CaveSites(9L, List.of(BREACH), (k, x, z, r) -> 1);
        CaveSites.Site s = cs.site(0, 2, 2);
        for (int y = s.top() + BREACH.ledgeStep(); y < 50; y += BREACH.ledgeStep()) {
            double t = CaveSites.ledgeAngle(s, y);
            double[] a = CaveSites.axis(s, y);
            double d = CaveSites.shaftRadius(s, y, t) - 1;
            int x = (int) Math.floor(a[0] + Math.cos(t) * d), z = (int) Math.floor(a[1] + Math.sin(t) * d);
            assertFalse(CaveSites.inShaft(s, x, y, z, 0), "no ledge at y " + y);
            assertTrue(CaveSites.inKeel(s, x, y, z) || y > s.top() + BREACH_SHAPE.keelUp(), "the keel leaves the low ledge open at y " + y + " (top " + s.top() + ", d " + d + ", r " + CaveSites.shaftRadius(s, y, t) + ")");
        }
        assertTrue(BREACH.reach() > BREACH.rMax());
    }

    /** BreachRockDensity skips every y outside this band before looking any site up: no rock may lie there. */
    @Test
    void noBreachRockLiesOutsideItsKindsBand() {
        CaveSites.Breach b = BREACH_SHAPE;
        // the shipped shape, and one whose slab reaches over its floor and whose thickness is no whole number
        CaveSites.Breach high = new CaveSites.Breach(b.wander(), b.ledgeArc(), b.ledgeWidth(), b.mouthFromY(), b.keelWall(), b.keelSlope(), 0, -12, 0,
                b.slabRMin(), b.slabRMax(), 6.5);
        CaveSites.Kind k = BREACH, odd = new CaveSites.Kind(k.id(), k.salt(), k.cell(), k.rMin(), k.rMax(), k.zScale(), k.hMin(), k.hMax(), -10, -4,
                k.shaftR(), k.flare(), k.mouthR(), k.ledgeStep(), high);
        for (CaveSites.Kind kind : List.of(k, odd)) {
            CaveSites cs = new CaveSites(11L, List.of(kind), (q, x, z, r) -> 1);
            int rock = 0;
            for (int c = 0; c < 12; c++) {
                CaveSites.Site s = cs.site(0, c, -c);
                int reach = (int) kind.reach() + 2;
                for (int x = s.x() - reach; x <= s.x() + reach; x += 2)
                    for (int z = s.z() - reach; z <= s.z() + reach; z += 2)
                        for (int y = -64; y < 128; y++) {
                            if (!CaveSites.inKeel(s, x, y, z) && !CaveSites.inSlab(s, x, y, z)) continue;
                            rock++;
                            assertTrue(y >= kind.breachMinY() && y <= kind.breachMaxY(), "breach rock at y " + y + " outside " + kind.breachMinY() + ".." + kind.breachMaxY());
                        }
            }
            assertTrue(rock > 0);
        }
    }

    private static final java.util.Map<String, CaveSites.Kind> SHIPPED = java.util.Map.of("bowl", io.github.rowena151.endoverhaul.config.UnderConfig.HEART,
            "lobes", io.github.rowena151.endoverhaul.config.UnderConfig.LANTERN, "shards", io.github.rowena151.endoverhaul.config.UnderConfig.CRYSTAL);

    /** Every hollow has its own floor (gallery finding 20): flat in the middle, raised toward the wall, always with a way under the roof. */
    @Test
    void eachHollowHasItsOwnFloor() {
        for (var e : SHIPPED.entrySet())
            for (long seed = 1; seed <= 12; seed++) {
                CaveSites cs = new CaveSites(seed, List.of(e.getValue()), (k, x, z, r) -> 1);
                CaveSites.Site s = cs.site(0, 0, 0);
                int raised = 0, all = 0, top = 0;
                for (int x = s.x() - 26; x <= s.x() + 26; x++)
                    for (int z = s.z() - 26; z <= s.z() + 26; z++) {
                        double q = CaveSites.out(s, x, z);
                        if (q >= 1) continue;
                        all++;
                        int r = CaveSites.rise(s, x, z);
                        if (q < 0.4) assertEquals(0, r, e.getKey() + " is not flat in its middle");
                        assertTrue(r >= 0 && r <= CaveSites.Form.MAX_RISE);
                        if (r > 0) raised++;
                        top = Math.max(top, r);
                        if (q < 0.9) {
                            assertFalse(CaveSites.inChamber(s, x, s.floor() + r - 1, z, 0), "open under its floor");
                            assertTrue(CaveSites.inChamber(s, x, s.floor() + r + 1, z, 0), e.getKey() + " is shut over its floor at " + q + ", rise " + r);
                        }
                    }
                assertTrue(raised > all / 8 && raised < all * 0.75, e.getKey() + " seed " + seed + ": " + raised + " of " + all + " columns raised");
                assertTrue(top >= 3, e.getKey() + " seed " + seed + " rises only " + top);
                if (e.getKey().equals("bowl")) assertNotNull(CaveSites.flat(s, new java.util.SplittableRandom(seed), 0.5, 0.7, 4), "seed " + seed + " has no flat place for a pool");
                if (e.getKey().equals("shards")) {
                    int[] b = CaveSites.basin(s);
                    for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) assertEquals(0, CaveSites.rise(s, b[0] + dx, b[1] + dz));
                }
            }
    }
}
