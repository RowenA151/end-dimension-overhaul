package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import org.junit.jupiter.api.Test;

class TallTerrainTest {
    private static final TallTerrain.Settings S = TallTerrain.Settings.DEFAULT;

    @Test
    void vanillaProfileIsAboutVanillas() {
        assertEquals(62, TallTerrain.vanillaTop(80), 1.5);
        assertEquals(12, TallTerrain.vanillaBottom(80), 1.5);
        assertTrue(Double.isNaN(TallTerrain.vanillaBottom(5)));
        assertTrue(TallTerrain.vanillaBottom(20) > TallTerrain.vanillaBottom(60));
    }

    @Test
    void columnsStayInTheBuildHeightAndClearOfTheSea() {
        TallTerrain t = TallTerrain.of(11, S);
        TallTerrain.Column c = new TallTerrain.Column();
        int lifted = 0, keeled = 0;
        for (int x = -4000; x < 4000; x += 7)
            for (int z = -4000; z < 4000; z += 53) {
                double f = 30 + (Math.floorMod(x * 31 + z, 51));
                t.column(x, z, f, 60, 1, c);
                if (c.rise > 0) {
                    lifted++;
                    assertTrue(c.top1 <= 123 && c.top2 <= 123, "too tall " + c.top2);
                    assertTrue(c.rise <= S.liftMax() + 1e-9);
                }
                if (c.keelTop > c.keelBottom) {
                    keeled++;
                    assertTrue(c.keelBottom >= S.keelFloor(), "keel into the sea " + c.keelBottom);
                }
                for (int y = -48; y < 128; y += 3) {
                    double d = t.density(c, y);
                    assertTrue(d >= -1 && d <= 1);
                    if (d > 0) assertTrue(y >= c.minY() - 1 && y <= c.maxY() + 1, "rock outside the column's range at " + y);
                }
            }
        assertTrue(lifted > 0 && keeled > 0, lifted + " " + keeled);
    }

    @Test
    void maskedOrSmallOrOffIslandsAreNotLifted() {
        TallTerrain t = TallTerrain.of(11, S);
        TallTerrain.Column c = new TallTerrain.Column();
        for (int x = -2000; x < 2000; x += 13) {
            t.column(x, 0, 80, 60, 0, c);
            assertEquals(0, c.rise);
            t.column(x, 0, 80, S.liftMinRadius() - 1, 1, c);
            assertEquals(0, c.rise);
        }
        TallTerrain.Settings off = new TallTerrain.Settings(false, S.liftMax(), S.liftScale(), S.liftCover(), S.cliffF(), S.tierF(), S.tierShare(),
                S.overhang(), S.wobbleScale(), S.flare(), S.keelMax(), S.keelScale(), S.keelCover(), S.keelF(), S.keelFloor(), S.domainShare(),
                S.eyrieClear(), S.satClear(), S.pathClear(), S.clearRamp(), S.liftMinRadius(), S.liftFullRadius(), S.originClear());
        TallTerrain o = TallTerrain.of(11, off);
        for (int x = -2000; x < 2000; x += 13) {
            o.column(x, 0, 80, 60, 1, c);
            assertEquals(0, c.rise);
            assertFalse(c.keelTop > c.keelBottom);
        }
    }

    @Test
    void theEyrieSatellitesAndPathsKeepTodaysProfile() {
        ClusterLattice l = new ClusterLattice(20261214L, LatticeSettings.DEFAULT);
        int e = l.settings().endScale();
        Cluster c = l.cluster(0, 0);
        double ex = c.centerX() * e, ez = c.centerZ() * e;
        assertEquals(0, TallTerrain.mask(l, ex, ez, S, 180, 96, 56));
        assertEquals(0, TallTerrain.mask(l, ex + 180 + S.eyrieClear() - 1, ez, S, 180, 96, 56));
        for (Satellite s : c.satellites()) {
            assertEquals(0, TallTerrain.mask(l, s.x() * e, s.z() * e, S, 180, 96, 56));
            // halfway along the stepping stones
            assertEquals(0, TallTerrain.mask(l, (s.x() * e + ex) / 2, (s.z() * e + ez) / 2, S, 180, 96, 56));
        }
        assertEquals(0, TallTerrain.mask(l, 10, -20, S, 180, 96, 56), "the End's origin keeps its profile");
        // somewhere out in the Wastes the mask is full
        Cluster n = l.cluster(1, 0);
        assertEquals(1, TallTerrain.mask(l, (n.centerX() + c.centerX()) * e / 2.0, (n.centerZ() + c.centerZ()) * e / 2.0 + 3, S, 180, 96, 56), 1e-6);
    }

    @Test
    void stackedIslandsAndArchesHaveTheirShape() {
        TallTerrain t = TallTerrain.of(3, S);
        TallTerrain.Floater fl = new TallTerrain.Floater(0, 0, 100, 15, 42);
        assertTrue(t.density(fl, 0, 100, 0) > 0);
        assertTrue(t.density(fl, 0, 106, 0) < 0);
        assertTrue(t.density(fl, 40, 100, 0) < 0);
        assertTrue(t.density(fl, 0, (int) fl.minY() - 1, 0) < 0);
        TallTerrain.Arch a = new TallTerrain.Arch(0, 0, 0, 20, 60, 20, 5, 5);
        assertTrue(t.density(a, 0, 80, 0) > 0, "the arch's crown");
        assertTrue(t.density(a, 0, 70, 0) < 0, "under the span");
        assertTrue(t.density(a, 20, 61, 0) > 0, "a foot");
        assertTrue(t.density(a, 0, 80, 10) < 0, "beside the rib");
    }
}
