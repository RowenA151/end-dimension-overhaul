package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

/** The sieve finds the sections that asking for each by itself does, and seldom has to ask for one by itself. */
class SectionSieveTest {
    private static final int SIDE = 17, TALL = 37, BOTTOM = -64;

    @Test
    void sameSectionsAsOneByOne() {
        Random r = new Random(7);
        SectionSieve sieve = new SectionSieve();
        long edges = 0, all = 0, seen = 0;
        for (int view = 0; view < 60; view++) {
            double cx = r.nextDouble() * 4000 - 2000, cy = r.nextDouble() * 500 - 50, cz = r.nextDouble() * 4000 - 2000;
            Matrix4f m = new Matrix4f().perspective((float) Math.toRadians(30 + r.nextInt(80)), 1.78F, 0.05F, 1200)
                    .rotateX((float) Math.toRadians(r.nextInt(181) - 90)).rotateY((float) Math.toRadians(r.nextInt(360)));
            FrustumIntersection f = new FrustumIntersection(m);
            int cut = view % 3 == 0 ? 288 : Integer.MAX_VALUE;
            sieve.start(f, cx, cy, cz, SIDE, TALL, SIDE, BOTTOM, cut);
            // in no order, as the graph hands them over
            int[] order = new Random(view).ints(0, SIDE * SIDE * TALL).distinct().limit(SIDE * SIDE * TALL).toArray();
            for (int index : order) {
                int y = BOTTOM + index / SIDE % TALL * 16;
                int x = wrapped(index % SIDE, cx), z = wrapped(index / SIDE / TALL, cz);
                float x0 = (float) (x - cx), y0 = (float) (y - cy), z0 = (float) (z - cz);
                boolean want = y < cut && f.testAab(x0, y0, z0, (float) (x + 16 - cx), (float) (y + 16 - cy), (float) (z + 16 - cz));
                int got = sieve.known(index);
                if (got == 0) got = sieve.look(index, x, z);
                all++;
                if (got == SectionSieve.EDGE) edges++;
                assertEquals(want, got == SectionSieve.IN || got == SectionSieve.EDGE && sieve.single(index), "view " + view + ", section " + index);
                if (want) seen++;
            }
        }
        assertTrue(seen > all / 20, "hardly anything was in view");
        assertTrue(edges < all / 4, edges + " of " + all + " had to be asked for one by one");
    }

    /** Where the column of a slot starts, as vanilla's grid wraps round the camera. */
    private static int wrapped(int slot, double cam) {
        int l = SIDE * 16, from = (int) Math.ceil(cam) - 8 - l / 2;
        return from + Math.floorMod(slot * 16 - from, l);
    }
}
