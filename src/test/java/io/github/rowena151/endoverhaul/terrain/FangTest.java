package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class FangTest {
    /** Every layer stands on the one below it: no piece of a spike floats. */
    @Test
    void holdsTogether() {
        SplittableRandom r = new SplittableRandom(7);
        for (int i = 0; i < 4000; i++) {
            int h = 1 + r.nextInt(14);
            double a = r.nextDouble() * Math.PI * 2, lean = r.nextDouble() * h * 0.35;
            Fang f = new Fang(r.nextDouble(), r.nextDouble(), h, 0.8 + r.nextDouble() * 1.4, 0.3 + r.nextDouble() * 0.5, Math.cos(a) * lean, Math.sin(a) * lean);
            for (int y = 0; y < h; y++) {
                boolean any = false, held = y == 0;
                for (int x = -8; x <= 8; x++)
                    for (int z = -8; z <= 8; z++)
                        if (f.in(x, y, z)) {
                            any = true;
                            held |= f.in(x, y - 1, z);
                        }
                assertTrue(any && held, "layer " + y + " of " + f + (any ? " hangs loose" : " is empty"));
            }
        }
    }
}
