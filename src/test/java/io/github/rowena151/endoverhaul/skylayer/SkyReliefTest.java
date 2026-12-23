package io.github.rowena151.endoverhaul.skylayer;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import org.junit.jupiter.api.Test;

/** A sky dungeon's floor given a lie of its own ({@link SkyVolume#relief}). */
class SkyReliefTest {
    /** A rise beside a hollow has level floor between them. */
    @Test
    void aRiseBesideAHollowIsStillAStepAtATime() {
        SkyVolume v = new SkyVolume(14, -20, 20);
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) v.set(x, 0, z, Mat.END_STONE);
        v.relief(0, 9, 3, Mat.END_STONE, (x, z) -> x < 0 ? -9 : 9);
        for (int x = -10; x < 10; x++) for (int z = -10; z < 10; z++) assertTrue(Math.abs(top(v, x, z) - top(v, x + 1, z)) <= 1 && Math.abs(top(v, x, z) - top(v, x, z + 1)) <= 1, "a wall at " + x + ", " + z);
        assertEquals(3, top(v, 5, 0));
        assertEquals(-3, top(v, -6, 0));
    }

    /** Every sky arena, at every setting: its floor goes as far as it is told, never more than a block between neighbours. */
    @Test
    void everySkyArenaKeepsToItsSetting() {
        for (int most = 0; most <= 3; most++)
            for (int k = 0; k < 6; k++) {
                for (SkyAerie.Form f : SkyAerie.Form.values()) {
                    SkyAerie.Aerie flat = new SkyAerie.Aerie(0, 0, 0, f, k * 1.1, 3, 2, 0, true, true, 77 + k), a = new SkyAerie.Aerie(0, 0, 0, f, k * 1.1, 3, 2, most, true, true, 77 + k);
                    keeps(new SkyAerie.AerieShape(flat), new SkyAerie.AerieShape(a), a.core()[1] - 1, most, f + " " + k);
                }
                var flat = new SkyObservatory.Observatory(0, 0, 0, k, 0, 1, 3, 0, 3, true, 77 + k);
                var o = new SkyObservatory.Observatory(0, 0, 0, k, 0, 1, 3, most, 3, true, 77 + k);
                keeps(new SkyObservatory.ObservatoryShape(flat), new SkyObservatory.ObservatoryShape(o), o.core()[1] - 1, most, "observatory " + k);
            }
    }

    private static java.util.Map<java.util.List<Integer>, Mat> blocks(SkyShapes.Shape s) {
        var out = new java.util.HashMap<java.util.List<Integer>, Mat>();
        for (int x = -2; x < 2; x++) for (int z = -2; z < 2; z++) s.fill(x * 16, z * 16, (bx, by, bz, m) -> out.put(java.util.List.of(bx, by, bz), m));
        return out;
    }

    private static void keeps(SkyShapes.Shape flat, SkyShapes.Shape shaped, int floor, int most, String what) {
        var was = blocks(flat);
        var is = blocks(shaped);
        if (most == 0) assertEquals(was, is, what + " moved at 0");
        int[][] h = new int[25][25];
        int far = 0;
        for (int x = -12; x <= 12; x++)
            for (int z = -12; z <= 12; z++) {
                h[x + 12][z + 12] = 99;
                // floor that lay bare when it was flat
                boolean bare = was.get(java.util.List.of(x, floor, z)) != null;
                for (int y = 1; y <= 6; y++) bare &= was.get(java.util.List.of(x, floor + y, z)) == null;
                if (!bare) continue;
                int y = floor + 4;
                while (is.get(java.util.List.of(x, y, z)) == null) y--;
                h[x + 12][z + 12] = y - floor;
                far = Math.max(far, Math.abs(y - floor));
            }
        assertEquals(most, far, what + " goes as far as " + far);
        for (int x = 0; x < 24; x++)
            for (int z = 0; z < 24; z++)
                for (int n : new int[] {h[x + 1][z], h[x][z + 1]}) assertTrue(h[x][z] == 99 || n == 99 || Math.abs(h[x][z] - n) <= 1, what + " at " + most + " has a wall at " + (x - 12) + ", " + (z - 12));
    }

    private static int top(SkyVolume v, int x, int z) {
        for (int h = 4; h >= -8; h--) if (v.get(x, h, z) != null) return h;
        return -99;
    }

    @Test
    void theFloorMovesAStepAtATimeAndStaysLevelAtWhatStands() {
        for (int side = -1; side <= 1; side += 2) {
            SkyVolume v = new SkyVolume(14, -20, 20);
            for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) v.set(x, 0, z, Mat.BREATH_MOSS);
            v.set(6, 1, 0, Mat.URN);
            int want = side * 9;
            v.relief(0, 9, 3, Mat.END_STONE, (x, z) -> want);
            assertSame(Mat.URN, v.get(6, 1, 0));
            assertSame(Mat.BREATH_MOSS, v.get(6, 0, 0), "what stands on the floor lost its footing");
            int far = 0;
            for (int x = -9; x <= 9; x++)
                for (int z = -9; z <= 9; z++) {
                    if (x == 6 && z == 0) continue;
                    int h = top(v, x, z);
                    assertTrue(Math.abs(h) <= 3 && h * side >= 0, "the floor went to " + h);
                    assertSame(Mat.BREATH_MOSS, v.get(x, h, z), "it lost what it is laid in");
                    if (h != 0) assertNotNull(v.get(x, h - 1, z), "a sunk or raised floor with nothing under it");
                    for (int[] q : new int[][] {{1, 0}, {0, 1}})
                        if (!(x + q[0] == 6 && z + q[1] == 0)) assertTrue(Math.abs(h - top(v, x + q[0], z + q[1])) <= 1, "a wall in the floor at " + x + ", " + z);
                    far = Math.max(far, Math.abs(h));
                }
            assertEquals(3, far);
            assertEquals(0, top(v, 0, 0), "the core moved");
        }
    }
}
