package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class WindRidgeTest {
    private static final WindRidge.Settings S = new WindRidge.Settings(0.6, 120, 0.75, 1.5, 4, 25);

    private static List<WindRidge> near(double x, double z, double range) {
        List<WindRidge> out = new ArrayList<>();
        WindRidge.near(S, 42, x, z, range, out);
        return out;
    }

    @Test
    void everyChunkFindsTheSameRidges() {
        var all = new HashSet<>(near(0, 0, 400));
        assertTrue(all.size() > 100, "only " + all.size() + " ridges");
        for (int x = -200; x <= 200; x += 16)
            for (int z = -200; z <= 200; z += 16)
                for (WindRidge r : near(x, z, 30)) assertTrue(all.contains(r), "a chunk made up its own ridge " + r);
    }

    @Test
    void noRidgeReachesPastItsBound() {
        for (WindRidge r : near(0, 0, 600))
            for (int d = -30; d <= 30; d++)
                for (int e = -30; e <= 30; e++) {
                    int x = (int) Math.floor(r.x()) + d, z = (int) Math.floor(r.z()) + e;
                    int h = r.halves(x, z);
                    assertTrue(h >= -2 && h <= 2 * S.maxHeight(), "a change of " + h);
                    if (Math.max(Math.abs(x + 0.5 - r.x()), Math.abs(z + 0.5 - r.z())) > WindRidge.REACH) assertEquals(0, h, r + " reaches " + d + ", " + e);
                }
    }

    @Test
    void theNoseIsSteepAndTheTailRunsOut() {
        for (WindRidge r : near(0, 0, 400)) {
            int nose = 0, tail = 0;
            for (double t = 0.02; t < 1; t += 0.02) {
                double u = (t - 0.5) * r.length();
                int h = r.halves((int) Math.floor(r.x() + u * r.windX()), (int) Math.floor(r.z() + u * r.windZ()));
                if (t < 0.3) nose = Math.max(nose, h);
                if (t > 0.85) tail = Math.max(tail, h);
            }
            assertTrue(nose > tail, "nose " + nose + " tail " + tail + " of " + r);
        }
    }

    @Test
    void mostOfTheGroundIsLeftAsItWas() {
        int changed = 0, n = 0;
        List<WindRidge> all = near(0, 0, 330);
        for (int x = -200; x < 200; x += 3)
            for (int z = -200; z < 200; z += 3) {
                n++;
                for (WindRidge r : all) if (r.halves(x, z) != 0) {
                    changed++;
                    break;
                }
            }
        double share = changed / (double) n;
        assertTrue(share > 0.02 && share < 0.3, "ridges and scoops change " + share + " of the ground");
    }
}
