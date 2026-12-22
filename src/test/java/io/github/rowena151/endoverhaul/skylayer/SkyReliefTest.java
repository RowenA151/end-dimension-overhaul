package io.github.rowena151.endoverhaul.skylayer;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import org.junit.jupiter.api.Test;

/** A sky dungeon's floor given a lie of its own ({@link SkyVolume#relief}). */
class SkyReliefTest {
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
