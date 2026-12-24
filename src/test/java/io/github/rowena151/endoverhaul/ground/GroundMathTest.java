package io.github.rowena151.endoverhaul.ground;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GroundMathTest {
    @Test
    void soilIsPatchesOverEndStone() {
        assertEquals(GroundMath.Soil.END_STONE, GroundMath.soil(-50, 300, 0.999, 0.15), "outside the Grove");
        assertEquals(GroundMath.Soil.END_STONE, GroundMath.soil(0, 300, 0.999, 0.15), "at the edge");
        assertEquals(GroundMath.Soil.END_STONE, GroundMath.soil(4000, 300, 0.8, 0.15), "deep inside, still End Stone off a patch");
        assertEquals(GroundMath.Soil.CRUSTED, GroundMath.soil(4000, 300, 0.855, 0.15), "a patch's rim");
        assertEquals(GroundMath.Soil.PEBBLED, GroundMath.soil(4000, 300, 0.88, 0.15));
        assertEquals(GroundMath.Soil.LOAM, GroundMath.soil(4000, 300, 0.95, 0.15), "a patch's core");
        assertEquals(GroundMath.Soil.END_STONE, GroundMath.soil(4000, 300, 0.95, 0), "no cover, no soil");
        // Fewer patches near the edge than deep in.
        assertEquals(GroundMath.Soil.END_STONE, GroundMath.soil(30, 300, 0.9, 0.15));
    }

    @Test
    void patchesCoverAboutTheirShareInSmallBlobs() {
        int soil = 0, n = 0, inPatch = 0, edges = 0;
        for (int x = 0; x < 400; x++)
            for (int z = 0; z < 400; z++) {
                boolean s = GroundMath.soil(4000, 300, GroundMath.patchRank(99, x, z, 14), 0.15) != GroundMath.Soil.END_STONE;
                boolean e = GroundMath.soil(4000, 300, GroundMath.patchRank(99, x + 1, z, 14), 0.15) != GroundMath.Soil.END_STONE;
                n++;
                if (s) soil++;
                if (s) inPatch++;
                if (s != e) edges++;
            }
        double share = soil / (double) n;
        assertTrue(share > 0.09 && share < 0.22, "soil share " + share);
        // Patches, not specks: many blocks per patch edge crossing (a speckle would be ~1).
        assertTrue(inPatch / (double) Math.max(1, edges) > 2.5, "patches too speckled: " + inPatch + " / " + edges);
    }

    @Test
    void noiseIsSmoothBoundedAndSeeded() {
        for (int x = -100; x < 100; x += 7)
            for (int z = -100; z < 100; z += 11) {
                double n = GroundMath.noise(42, x, z, 24);
                assertTrue(n >= -1 && n <= 1);
                assertTrue(Math.abs(n - GroundMath.noise(42, x + 1, z, 24)) < 0.2, "noise jumps at " + x + "," + z);
                assertEquals(n, GroundMath.noise(42, x, z, 24));
            }
        assertTrue(GroundMath.noise(1, 5, 5, 24) != GroundMath.noise(2, 5, 5, 24));
    }

    @Test
    void slateDepthStaysWithinItsJitter() {
        for (int x = 0; x < 50; x++) {
            int d = GroundMath.slateDepth(9, x, -x, 10, 3);
            assertTrue(d >= 7 && d <= 13, "depth " + d);
        }
        assertEquals(10, GroundMath.slateDepth(9, 1, 1, 10, 0));
    }

    /** A cover setting gives that share of the ground, whatever the patches' size. */
    @Test
    void patchRankGivesTheShareAsked() {
        for (int scale : new int[] {4, 14, 320})
            for (double cover : new double[] {0.05, 0.2}) {
                int in = 0, n = 200_000;
                for (int i = 0; i < n; i++) {
                    int x = (int) (GroundMath.unit(5, i, 1, scale) * 80_000) - 40_000, z = (int) (GroundMath.unit(5, i, 2, scale) * 80_000) - 40_000;
                    if (GroundMath.patchRank(i, x, z, scale) > 1 - cover) in++;
                }
                assertEquals(cover, in / (double) n, cover * 0.06, "scale " + scale);
            }
    }

    /** Patches have no favourite direction: once, their edges ran along the world's own axes and whole biomes were boxes. */
    @Test
    void patchEdgesRunEveryWay() {
        for (double cover : new double[] {0.1, 0.2}) {
            double c = 0, s = 0, length = 0;
            int scale = 48;
            for (int i = 0; i < 1_200_000; i++) {
                int x = (int) (GroundMath.unit(7, i, 1, 0) * 80_000), z = (int) (GroundMath.unit(7, i, 2, 0) * 80_000);
                double r = GroundMath.patchRank(i, x, z, scale) - (1 - cover);
                if (Math.abs(r) > 0.01) continue;
                double dx = GroundMath.patchNoise(i, x + 2, z, scale) - GroundMath.patchNoise(i, x - 2, z, scale);
                double dz = GroundMath.patchNoise(i, x, z + 2, scale) - GroundMath.patchNoise(i, x, z - 2, scale);
                double g = Math.hypot(dx, dz), a = 4 * Math.atan2(dz, dx); // four times over: north, south, east and west are one direction here
                // a gentle edge fills more of the band looked at than a steep one of the same length
                c += Math.cos(a) * g;
                s += Math.sin(a) * g;
                length += g;
            }
            // 0: every way alike. 0.14 to 0.15 on the world's grid
            double lean = Math.hypot(c, s) / length;
            assertTrue(lean < 0.09, "cover " + cover + ": the patches' edges lean " + lean + " toward one grid");
        }
    }
}
