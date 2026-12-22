package io.github.rowena151.endoverhaul.skylayer;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The Moult (docs/22): stands clear of the sky's other places, is all one net to walk, and its Great Skin is climbed from tail to jaws. */
class SkyMoultTest {
    private static final SkyLayout.Params P = SkyLayout.Params.DEFAULT;
    private static final Set<Mat> SOFT = EnumSet.of(Mat.TATTERS, Mat.TATTERS_TIP, Mat.SCALE_PILE);

    private static ClusterLattice lattice(long seed) {
        return new ClusterLattice(seed, LatticeSettings.DEFAULT);
    }

    private record Spot(ClusterLattice l, SkyMoult.Moult m) {}

    private static List<Spot> some(int n) {
        List<Spot> out = new ArrayList<>();
        for (long seed : new long[] {20261214L, 5, -77, 4242})
            for (int i = -6; i <= 6 && out.size() < n; i++)
                for (int j = -6; j <= 6 && out.size() < n; j++) {
                    SkyMoult.Moult m = SkyMoult.moult(lattice(seed), P, i, j);
                    if (m != null) out.add(new Spot(lattice(seed), m));
                }
        return out;
    }

    private static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | y & 0xFFF;
    }

    private static Map<Long, Mat> blocks(SkyMoult.Moult m) {
        Map<Long, Mat> out = new HashMap<>();
        for (int cx = (m.x() - 110) >> 4; cx <= (m.x() + 110) >> 4; cx++)
            for (int cz = (m.z() - 110) >> 4; cz <= (m.z() + 110) >> 4; cz++) {
                int x0 = cx << 4, z0 = cz << 4;
                new SkyMoult.MoultShape(m).fill(x0, z0, (x, y, z, mat) -> {
                    assertTrue(x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16, "a shape writes only inside its chunk");
                    out.put(key(x, y, z), mat);
                });
            }
        return out;
    }

    @Test
    void itStandsAloneInTheSky() {
        int found = 0, cells = 0;
        for (long seed : new long[] {1, 20261214L, -77}) {
            ClusterLattice l = lattice(seed);
            for (int i = -8; i <= 8; i++)
                for (int j = -8; j <= 8; j++) {
                    cells++;
                    SkyMoult.Moult m = SkyMoult.moult(l, P, i, j);
                    if (m == null) continue;
                    found++;
                    int r = P.moult().radius();
                    assertEquals(SkyLayout.Biome.MOULT, SkyLayout.biomeAt(l, P, m.x(), 360, m.z()));
                    assertEquals(SkyLayout.Biome.MOULT, SkyLayout.biomeAt(l, P, m.x() + r - 4, 440, m.z()), "it holds its column to the top");
                    assertFalse(SkyLayout.nearRoost(l, P, m.x(), m.z(), r), "a Moult in a Roost");
                    for (int a = 0; a < 16; a++) {
                        double x = m.x() + Math.cos(a * Math.PI / 8) * r, z = m.z() + Math.sin(a * Math.PI / 8) * r;
                        assertNull(SkyLayout.haloAt(l, P, x, z, 0), "a Moult in a Halo");
                    }
                    if (found > 6) continue;
                    // nothing else of the sky's grows into it
                    for (int cx = (m.x() - r) >> 4; cx <= (m.x() + r) >> 4; cx++)
                        for (int cz = (m.z() - r) >> 4; cz <= (m.z() + r) >> 4; cz++)
                            if (Math.hypot((cx << 4) + 8 - m.x(), (cz << 4) + 8 - m.z()) < r - 16)
                                for (SkyShapes.Shape s : SkyLayout.shapesNear(l, P, cx << 4, cz << 4)) assertInstanceOf(SkyMoult.MoultShape.class, s);
                }
        }
        assertTrue(found > cells * 0.3, "Moults: " + found + " in " + cells);
    }

    @Test
    void itHasItsNeedlesSeatsAndSkins() {
        for (Spot s : some(24)) {
            SkyMoult.Moult m = s.m();
            assertTrue(m.needles().size() >= 6, "only " + m.needles().size() + " needles");
            assertTrue(m.swags().size() >= m.needles().size() - 1, "a needle no skin reaches");
            assertFalse(m.seats().isEmpty(), "nowhere for a dragon to sit");
            for (int[] seat : m.seats()) assertTrue(seat[3] >= 6, "a seat " + seat[3] + " across");
            assertEquals(m, SkyMoult.stand(P.moult(), m.x(), m.z(), m.seed()), "same seed, same Moult");
            Map<Long, Mat> b = blocks(m);
            int skin = 0, stone = 0;
            for (var e : b.entrySet()) {
                int y = (int) (e.getKey() & 0xFFF);
                assertTrue(y >= P.biomeBottom() && y <= 445, "a block at y " + y);
                if (e.getValue() == Mat.SLOUGH) skin++;
                if (e.getValue() == Mat.END_STONE) stone++;
            }
            assertTrue(skin > 2500 && skin < 20000, "skin " + skin);
            assertTrue(stone > 6000, "stone " + stone);
        }
    }

    private static boolean solid(Map<Long, Mat> b, int x, int y, int z) {
        Mat m = b.get(key(x, y, z));
        return m != null && !SOFT.contains(m);
    }

    private static boolean stand(Map<Long, Mat> b, int x, int y, int z) {
        return solid(b, x, y - 1, z) && !solid(b, x, y, z) && !solid(b, x, y + 1, z);
    }

    /** Every foothold reached from {@code from} by steps, single-block climbs, jumps over one block and drops of three. */
    private static Set<Long> reach(Map<Long, Mat> b, int[] from) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> next = new ArrayDeque<>();
        next.add(from);
        seen.add(key(from[0], from[1], from[2]));
        while (!next.isEmpty()) {
            int[] p = next.poll();
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d == 0 || d > 2.1) continue;
                    for (int dy = 1; dy >= -3; dy--) {
                        int x = p[0] + dx, y = p[1] + dy, z = p[2] + dz;
                        if (!stand(b, x, y, z) || dy > 0 && solid(b, p[0], p[1] + 2, p[2])) continue;
                        int mx = p[0] + dx / 2, mz = p[2] + dz / 2, hi = Math.max(p[1], y);
                        if (d > 1.5 && (solid(b, mx, hi, mz) || solid(b, mx, hi + 1, mz))) continue;
                        if (seen.add(key(x, y, z))) next.add(new int[] {x, y, z});
                    }
                }
        }
        return seen;
    }

    private static boolean beside(Set<Long> on, int[] at, int up) {
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) for (int k = -up; k <= up; k++) if (on.contains(key(at[0] + i, at[1] + 1 + k, at[2] + j))) return true;
        return false;
    }

    @Test
    void itIsWalkedFromAnySeatToTheJaws() {
        for (Spot s : some(40)) {
            SkyMoult.Moult m = s.m();
            Map<Long, Mat> b = blocks(m);
            for (int[] seat : m.seats()) {
                int y = seat[1] + 1;
                while (solid(b, seat[0], y, seat[2])) y++;
                Set<Long> on = reach(b, new int[] {seat[0], y, seat[2]});
                String where = " from the seat " + seat[0] + "," + y + "," + seat[2] + " of the Moult at " + m.x() + "," + m.z();
                assertTrue(beside(on, m.tail(), 1), "the tail can't be reached" + where);
                assertTrue(beside(on, m.jaws(), 1), "the jaws can't be reached" + where);
                for (int[] u : m.urns()) assertTrue(beside(on, u, 2), "an urn can't be reached" + where);
            }
            assertEquals(P.moult().urns(), m.urns().size(), "its urns");
        }
    }
}
