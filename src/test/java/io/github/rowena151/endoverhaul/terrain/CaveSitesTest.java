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
}
