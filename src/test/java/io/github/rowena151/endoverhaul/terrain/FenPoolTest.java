package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** The outline and bed of a Breath Fen's tear pool: pure maths. */
class FenPoolTest {
    private static final FenPool.Settings S = new FenPool.Settings(3.5, 6.5, 3, 1, 14, 0.45);

    private static int[] all(int v) {
        int[] a = new int[256];
        Arrays.fill(a, v);
        return a;
    }

    @Test
    void poolsOnRoughTerracesAreJoinedAndNeverSpill() {
        Random r = new Random(7);
        int made = 0, big = 0, islets = 0;
        for (int t = 0; t < 2000; t++) {
            // Two-high terraces crossing the chunk, a few bumps and dips, and some thin rock.
            int[] ground = new int[256], solid = all(24);
            double a = r.nextDouble() * 6.28, at = 4 + r.nextInt(9);
            for (int k = 0; k < 256; k++) {
                double d = (k / 16 - 8) * Math.cos(a) + (k % 16 - 8) * Math.sin(a);
                ground[k] = 60 + 2 * (int) Math.floor(d / at) + (r.nextInt(60) == 0 ? r.nextInt(3) - 1 : 0);
                if (r.nextInt(200) == 0) solid[k] = 2;
                if (r.nextInt(400) == 0) ground[k] = FenPool.NONE;
            }
            int foot = r.nextBoolean() ? (5 + r.nextInt(6)) * 16 + 5 + r.nextInt(6) : -1;
            FenPool.Shape p = FenPool.shape(S, ground, solid, 4 + r.nextInt(8), 4 + r.nextInt(8), foot, r::nextDouble);
            if (p == null) continue;
            made++;
            if (p.cells() >= 40) big++;
            boolean[] seen = new boolean[256];
            int first = -1, wet = 0;
            for (int dx = 0; dx < 16; dx++)
                for (int dz = 0; dz < 16; dz++) {
                    if (!p.wet(dx, dz)) continue;
                    int k = dx * 16 + dz;
                    wet++;
                    if (first < 0) first = k;
                    assertTrue(dx > 0 && dz > 0 && dx < 15 && dz < 15, "tears on the chunk's edge");
                    assertTrue(p.depth()[k] <= S.depth(), "too deep");
                    assertTrue(ground[k] - p.level() <= S.dig(), "dug through a terrace");
                    if (foot >= 0) assertTrue(Math.max(Math.abs(dx - foot / 16), Math.abs(dz - foot % 16)) > 1, "tears at a tree's foot");
                    for (int i = -1; i <= 1; i++)
                        for (int j = -1; j <= 1; j++) {
                            int q = k + i * 16 + j;
                            assertTrue(ground[q] != FenPool.NONE && ground[q] >= p.level(), "a pool spills over a bank");
                            assertTrue(ground[q] - solid[q] + 1 < p.level() - p.depth()[k], "a pool spills through its bed");
                            if (!p.wet(dx + i, dz + j) && i * j == 0) assertEquals(1, p.depth()[k], "no shallows at the shore");
                        }
                }
            assertEquals(wet, p.cells());
            assertTrue(wet >= S.minCells());
            assertEquals(wet, flood(p, seen, first), "a pool in pieces");
            for (int k = 17; k < 239; k++)
                if (k % 16 > 0 && k % 16 < 15 && !p.wet(k / 16, k % 16) && k != foot && p.wet(k / 16 - 1, k % 16) && p.wet(k / 16 + 1, k % 16)) {
                    islets++;
                    break;
                }
        }
        assertTrue(made > 1200, "only " + made + " of 2000 spots took a pool");
        assertTrue(big > made / 8, "only " + big + " of " + made + " pools are wide");
        assertTrue(islets > made / 20, "only " + islets + " of " + made + " pools have an islet");
    }

    private static int flood(FenPool.Shape p, boolean[] seen, int k) {
        if (!p.wet(k / 16, k % 16) || seen[k]) return 0;
        seen[k] = true;
        return 1 + flood(p, seen, k + 1) + flood(p, seen, k - 1) + flood(p, seen, k + 16) + flood(p, seen, k - 16);
    }

    @Test
    void noPoolWithoutRoom() {
        Random r = new Random(1);
        int[] ground = all(60);
        assertNotNull(FenPool.shape(S, ground, all(24), 8, 8, -1, r::nextDouble));
        assertNull(FenPool.shape(S, ground, all(3), 8, 8, -1, r::nextDouble), "a pool in thin rock");
        for (int k = 0; k < 256; k++) ground[k] = 60 + k / 16 * 2; // a stair: every step is one column wide
        assertNull(FenPool.shape(S, ground, all(24), 8, 8, -1, r::nextDouble), "a pool on a steep slope");
    }
}
