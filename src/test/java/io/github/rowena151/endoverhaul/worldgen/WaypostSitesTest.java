package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.terrain.Ribbons;
import org.junit.jupiter.api.Test;

/** Wayposts (Ribbons landmark, Dec 21): crossings are found in Ribbon regions, with both strips under the whole tower. */
class WaypostSitesTest {
    @Test
    void crossingsAreFoundAndRepeat() {
        WaypostSites.Params p = new WaypostSites.Params(384, 0.6, 6, 1.0, 4, 10, 44, 3, 5);
        int squares = 0, found = 0;
        for (long seed = 1; seed <= 3; seed++) {
            Ribbons r = Ribbons.of(seed, Ribbons.Settings.DEFAULT);
            WaypostSites.Columns cols = (x, z, out) -> r.column(x, z, 400, out);
            for (int i = -20; i <= 20; i++)
                for (int j = -20; j <= 20; j++) {
                    int mx = i * 384 + 192, mz = j * 384 + 192;
                    if (!r.mayHold(mx, mz)) continue;
                    squares++;
                    WaypostSites.Site s = WaypostSites.find(seed, r, (x, z) -> 400, cols, p, i, j);
                    if (s == null) continue;
                    found++;
                    assertEquals(s, WaypostSites.find(seed, r, (x, z) -> 400, cols, p, i, j));
                    assertTrue(s.upper() - s.floor() >= 10 && s.upper() - s.floor() <= 44, "rise " + (s.upper() - s.floor()));
                    assertEquals(i, Math.floorDiv(s.x(), 384));
                    assertEquals(j, Math.floorDiv(s.z(), 384));
                    Ribbons.Column c = new Ribbons.Column();
                    r.column(s.landX(), s.landZ(), 400, c);
                    assertTrue(WaypostSites.hasWalk(c, s.floor() + s.layout(5).upperSill() + 1, 4), "trip lands off the upper strip at " + s);
                }
        }
        System.out.println("waypost squares in ribbon regions " + squares + ", with a crossing " + found);
        assertTrue(squares > 20, "few ribbon squares: " + squares);
        assertTrue(found >= squares / 8, "few crossings: " + found + " of " + squares);
    }
}
