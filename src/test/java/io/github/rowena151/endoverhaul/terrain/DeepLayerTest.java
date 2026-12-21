package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DeepLayerTest {
    /** Open void everywhere, every cell a slab. */
    private static final DeepLayer.Probe OPEN = new DeepLayer.Probe() {
        @Override public double islandHeight(int x, int z) { return 0; }
        @Override public double cover(int x, int z) { return 1; }
    };

    @Test
    void slabsStayInTheirBandAndAreSolidAtTheirCentre() {
        DeepLayer.Settings s = DeepLayer.Settings.DEFAULT;
        DeepLayer l = new DeepLayer(42L, s, OPEN);
        double[] col = new double[2];
        int found = 0;
        for (int cx = -5; cx <= 5; cx++)
            for (int cz = -5; cz <= 5; cz++) {
                DeepLayer.Slab sl = l.slab(cx, cz);
                assertNotNull(sl, "cover 1 gives every cell a slab");
                assertTrue(sl.top() <= s.topMax() && sl.top() >= s.topMin());
                l.column((int) sl.x(), (int) sl.z(), col);
                if (col[1] < col[0]) continue; // a spout hole or a neighbour's
                found++;
                assertTrue(col[0] >= s.bottomMin() - 1e-9, "slab reaches under bottomMin");
                assertTrue(col[1] <= s.topMax() + 1e-9, "slab over topMax");
                assertTrue(DeepLayer.density(col, (int) Math.floor((col[0] + col[1]) / 2)) > 0, "centre of the slab not rock");
                assertTrue(DeepLayer.density(col, (int) col[1] + 2) < 0, "air over the slab");
            }
        assertTrue(found > 50);
    }

    @Test
    void noCoverNoSlabs() {
        DeepLayer l = new DeepLayer(1L, DeepLayer.Settings.DEFAULT, new DeepLayer.Probe() {
            @Override public double islandHeight(int x, int z) { return 0; }
            @Override public double cover(int x, int z) { return 0; }
        });
        double[] col = new double[2];
        for (int x = -200; x < 200; x += 7) {
            l.column(x, x * 3, col);
            assertTrue(col[1] < col[0]);
        }
    }

    @Test
    void underAnIslandTheSlabSitsBelowTheKeels() {
        DeepLayer.Settings s = DeepLayer.Settings.DEFAULT;
        DeepLayer l = new DeepLayer(7L, s, new DeepLayer.Probe() {
            @Override public double islandHeight(int x, int z) { return 80; }
            @Override public double cover(int x, int z) { return 1; }
        });
        for (int cx = 0; cx < 10; cx++) {
            DeepLayer.Slab sl = l.slab(cx, 0);
            if (sl != null) assertTrue(sl.top() <= s.underTop() + 1e-9, "slab under an island above underTop");
        }
    }

    @Test
    void spoutsHaveAHoleInsideTheirChunk() {
        DeepLayer l = new DeepLayer(99L, DeepLayer.Settings.DEFAULT, OPEN);
        double[] col = new double[2];
        int spouts = 0;
        for (int cx = -8; cx <= 8; cx++)
            for (int cz = -8; cz <= 8; cz++) {
                DeepLayer.Slab sl = l.slab(cx, cz);
                if (sl == null || !sl.spout()) continue;
                spouts++;
                int lx = sl.sx() & 15, lz = sl.sz() & 15;
                assertTrue(lx >= 3 && lx <= 12 && lz >= 3 && lz <= 12, "spout centre too near its chunk's edge");
                l.column(sl.sx(), sl.sz(), col);
                assertTrue(col[1] < col[0], "no hole at the spout");
                assertTrue(l.spoutsIn(sl.sx() >> 4, sl.sz() >> 4).contains(sl), "spoutsIn missed it");
            }
        assertTrue(spouts > 0);
    }

    @Test
    void sameSeedSameLayer() {
        DeepLayer a = new DeepLayer(5L, DeepLayer.Settings.DEFAULT, OPEN), b = new DeepLayer(5L, DeepLayer.Settings.DEFAULT, OPEN);
        double[] ca = new double[2], cb = new double[2];
        for (int x = -300; x < 300; x += 13) {
            a.column(x, -x, ca);
            b.column(x, -x, cb);
            assertArrayEquals(ca, cb);
        }
    }

    @Test
    void greatSpoutStandsInOpenVoidBesideAnIsland() {
        // an island west of x = 0, open void east of it
        DeepLayer.Probe half = new DeepLayer.Probe() {
            @Override public double islandHeight(int x, int z) { return x < 0 ? 60 : 0; }
            @Override public double cover(int x, int z) { return 0; }
        };
        DeepLayer.Settings d = DeepLayer.Settings.DEFAULT;
        DeepLayer.Settings s = new DeepLayer.Settings(true, d.cell(), d.widthMin(), d.widthMax(), d.thickMin(), d.thickMax(), d.topMin(), d.topMax(),
                d.bottomMin(), d.underTop(), d.islandF(), d.spoutChance(), d.spoutMinWidth(), d.spoutRadius(), d.crownMin(), d.crownMax(), 640, 1.0, 400, d.rimWobble());
        DeepLayer l = new DeepLayer(3L, s, half);
        int[] g = l.great(0, 0);
        assertEquals(2, g.length, "no Great Spout beside the island");
        assertTrue(g[0] >= 0 && g[0] <= 16, "Great Spout not by the rim: " + g[0]);
    }
}
