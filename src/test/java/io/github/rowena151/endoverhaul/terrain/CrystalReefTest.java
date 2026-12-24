package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.under.CaveShapes;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class CrystalReefTest {
    @Test
    void bedsCoverAboutTheirShareAndLeaveBareSeaBetween() {
        for (double share : new double[] {0.15, 0.25, 0.4}) {
            int in = 0, deep = 0, n = 0;
            for (long seed = 1; seed <= 4; seed++) {
                CrystalReef reef = new CrystalReef(seed, 190, share);
                for (int x = -8000; x < 8000; x += 80)
                    for (int z = -8000; z < 8000; z += 80, n++) {
                        double d = reef.depth(x, z);
                        assertTrue(d >= 0 && d <= 1);
                        if (d > 0) in++;
                        if (d > 0.7) deep++;
                    }
            }
            assertEquals(share, in / (double) n, 0.06, "share " + share);
            assertTrue(deep > 0, "no bed has a middle at share " + share);
        }
    }

    @Test
    void aStandStandsOnOneFootWithItsGreatCrystalTallest() {
        SplittableRandom r = new SplittableRandom(5);
        for (int i = 0; i < 500; i++) {
            double tall = 8 + r.nextDouble() * 20;
            var stand = CrystalReef.stand(0.5, 0, 0.5, tall, 2, 5, 0.75, 10, r);
            assertEquals(6, stand.size());
            double first = 0;
            for (CaveShapes.Crystal k : stand) {
                assertEquals(1, k.ux() * k.ux() + k.uy() * k.uy() + k.uz() * k.uz(), 1e-9);
                double up = k.uy() * k.length();
                if (first == 0) first = up;
                assertTrue(up <= first + 1e-9, "one of the others is taller: " + up + " over " + first);
                assertTrue(Math.hypot(k.ux(), k.uz()) * k.length() <= 10 + 1e-9, "leans out of reach");
                assertTrue(Math.hypot(k.x() - 0.5, k.z() - 0.5) <= 2, "its foot is off the stand");
            }
        }
    }
}
