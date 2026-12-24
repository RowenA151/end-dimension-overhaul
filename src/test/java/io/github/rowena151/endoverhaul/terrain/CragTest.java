package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class CragTest {
    private static Crag make(SplittableRandom r) {
        double a = r.nextDouble() * Math.PI * 2;
        return new Crag(r.nextDouble(), r.nextDouble(), 3.5 + r.nextDouble() * 3.5, Math.cos(a), Math.sin(a), 0.25 + r.nextDouble() * 0.4,
                Crag.Kind.values()[r.nextInt(3)], r.nextLong());
    }

    /** Nearly all of it hangs together with its sunk foot, and nothing reaches past what it says. */
    @Test
    void liesOnTheGroundWithinItsReach() {
        SplittableRandom r = new SplittableRandom(11);
        for (int i = 0; i < 150; i++) {
            Crag c = make(r);
            int n = c.reach() + 4;
            Set<Long> all = new HashSet<>(), seen = new HashSet<>();
            ArrayDeque<int[]> open = new ArrayDeque<>();
            for (int x = -n; x <= n; x++)
                for (int z = -n; z <= n; z++) {
                    boolean out = Math.abs(x + 0.5 - c.x()) > c.reach() || Math.abs(z + 0.5 - c.z()) > c.reach();
                    if (out) assertEquals(0, c.shift(x, z), "ground moved past the reach of " + c);
                    for (int y = -Crag.SUNK; y < 24; y++) {
                        if (c.at(x, y, z) == Crag.Part.NONE) continue;
                        assertTrue(!out, "a block past the reach of " + c);
                        all.add(key(x, y, z));
                        if (y <= 0 && seen.add(key(x, y, z))) open.add(new int[] {x, y, z});
                    }
                }
            while (!open.isEmpty()) {
                int[] p = open.poll();
                for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                    long k = key(p[0] + d[0], p[1] + d[1], p[2] + d[2]);
                    if (all.contains(k) && seen.add(k)) open.add(new int[] {p[0] + d[0], p[1] + d[1], p[2] + d[2]});
                }
            }
            assertEquals(all.size(), seen.size(), "blocks of " + c + " hang in the air");
        }
    }

    /** The hall's door came down whole on nearly every ruin: a lintel over an opening one can see through, joined to both jambs. */
    @Test
    void aRuinKeepsItsDoor() {
        SplittableRandom r = new SplittableRandom(12);
        int doors = 0, all = 300;
        for (int i = 0; i < all; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            Crag c = new Crag(r.nextDouble(), r.nextDouble(), 4 + r.nextDouble() * 2.4, Math.cos(a), Math.sin(a), 0.28 + 0.34 * r.nextDouble(), Crag.Kind.RUIN, r.nextLong());
            boolean whole = false;
            for (int y = 2; y < 16 && !whole; y++) {
                whole = true;
                for (double v = -1.2; v <= 1.2; v += 0.3) whole &= part(c, y, v) == Crag.Part.TRIM;
                whole &= part(c, y - 1, 0) == Crag.Part.NONE && part(c, y - 2, 0) == Crag.Part.NONE;
            }
            if (whole) doors++;
        }
        assertTrue(doors > all * 0.9, "only " + doors + " of " + all + " ruins have a whole door");
    }

    /** The block in the hall's wall, {@code v} blocks along it from the door's middle. */
    private static Crag.Part part(Crag c, int y, double v) {
        double w = v - c.r() * 0.2;
        return c.at((int) Math.floor(c.x() + c.wall() * c.dirX() - w * c.dirZ()), y, (int) Math.floor(c.z() + c.wall() * c.dirZ() + w * c.dirX()));
    }

    private static long key(int x, int y, int z) {
        return (x + 512L) << 40 | (y + 512L) << 20 | z + 512L;
    }
}
