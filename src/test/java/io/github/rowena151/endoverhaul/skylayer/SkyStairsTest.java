package io.github.rowena151.endoverhaul.skylayer;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The coils of broken stone that climb from the Shoals to the Wyrm Cradle (docs/22): common enough to find, clear of all else, and walked from islet to nest. */
class SkyStairsTest {
    private static final SkyLayout.Params P = SkyLayout.Params.DEFAULT;

    @Test
    void theyClimbFromIsletToNest() {
        int nests = 0, found = 0, walked = 0;
        List<String> bad = new ArrayList<>();
        for (long seed : new long[] {20261214L, 5, -77}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            Cluster c = l.cluster(0, 0);
            int e = l.settings().endScale(), ci = Math.floorDiv(c.centerX() * e, P.cradleCell()), cj = Math.floorDiv(c.centerZ() * e, P.cradleCell());
            for (int i = ci - 10; i <= ci + 10; i++)
                for (int j = cj - 10; j <= cj + 10; j++) {
                    if (SkyLayout.cradleRock(l, P, i, j) == null) continue;
                    nests++;
                    SkyStairs.Stair s = SkyStairs.stair(l, P, i, j);
                    if (s == null) continue;
                    found++;
                    SkyStairs.Stone last = null;
                    for (SkyStairs.Stone t : s.stones()) {
                        assertTrue(last == null || t.y() - last.y() <= 1 && t.y() >= last.y() && Math.hypot(Math.round(t.x()) - Math.round(last.x()), Math.round(t.z()) - Math.round(last.z())) < 3.7, "a stone out of reach " + t + " after " + last);
                        last = t;
                    }
                    if (Math.max(Math.abs(i - ci), Math.abs(j - cj)) > 6) continue; // walking one takes a while: every one of the inner nests
                    walked++;
                    if (!climbs(l, s)) bad.add("seed " + seed + " nest " + s.nest() + " foot " + s.foot());
                }
        }
        System.out.println("stairs " + found + " of " + nests + " nests, " + walked + " walked, " + bad.size() + " not climbed");
        assertTrue(bad.isEmpty(), bad.size() + " of " + walked + " not climbed: " + String.join("\n", bad));
        assertTrue(found > nests * 0.08, "stairs: " + found + " for " + nests + " nests");
    }

    /** Nests whose stairs once had a hop too long, or another stair's stone at head height. */
    @Test
    void theOnesThatOnceFailed() {
        ClusterLattice l = new ClusterLattice(1000, LatticeSettings.DEFAULT);
        for (int[] at : new int[][] {{1755, 3961}, {-1777, 513}, {462, 8105}, {880, 2153}})
            for (int i = -1; i <= 1; i++)
                for (int j = -1; j <= 1; j++) {
                    SkyStairs.Stair s = SkyStairs.stair(l, P, Math.floorDiv(at[0], P.cradleCell()) + i, Math.floorDiv(at[1], P.cradleCell()) + j);
                    if (s == null) continue;
                    assertTrue(climbs(l, s), "not climbed: " + s.nest() + " from " + s.foot() + ", up to y " + high);
                }
    }

    private static int high;

    private static boolean climbs(ClusterLattice l, SkyStairs.Stair s) {
        SkyLayout.Rock n = s.nest(), f = s.foot();
        SkyWalk w = SkyWalk.of(l, P, n.x(), n.z(), 90);
        int x = f.x(), z = f.z(), y = f.top() + 12;
        while (!w.hold(x, y, z) || !w.solid(x, y - 1, z)) if (--y < 300) break;
        Set<SkyWalk.At> to = w.reach(new SkyWalk.At(x, y, z));
        high = to.stream().mapToInt(SkyWalk.At::y).max().orElse(0);
        return to.stream().anyMatch(a -> Math.hypot(a.x() - n.x(), a.z() - n.z()) < n.radius() * 0.6 && a.y() >= n.top() - 4);
    }

    @Test
    void nothingElseGrowsIntoOne() {
        ClusterLattice l = new ClusterLattice(5, LatticeSettings.DEFAULT);
        Cluster c = l.cluster(0, 0);
        int e = l.settings().endScale(), ci = Math.floorDiv(c.centerX() * e, P.cradleCell()), cj = Math.floorDiv(c.centerZ() * e, P.cradleCell()), all = 0, cut = 0;
        StringBuilder where = new StringBuilder();
        for (int i = ci - 9; i <= ci + 9; i++)
            for (int j = cj - 9; j <= cj + 9; j++) {
                SkyStairs.Stair s = SkyStairs.stair(l, P, i, j);
                if (s == null) continue;
                all++;
                Set<SkyWalk.At> own = new HashSet<>(), top = new HashSet<>(), hit = new HashSet<>();
                Set<String> kinds = new java.util.TreeSet<>();
                SkyLayout.Rock n = s.nest();
                for (int cx = (n.x() - 90) >> 4; cx <= (n.x() + 90) >> 4; cx++)
                    for (int cz = (n.z() - 90) >> 4; cz <= (n.z() + 90) >> 4; cz++) {
                        int x0 = cx << 4, z0 = cz << 4;
                        own.clear();
                        top.clear();
                        new SkyStairs.StairShape(s, P.dressing()).fill(x0, z0, (x, y, z, m) -> {
                            assertTrue(x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16, "written outside its chunk");
                            own.add(new SkyWalk.At(x, y, z));
                            if (m == SkyShapes.Mat.END_STONE || m == SkyShapes.Mat.BREATH_MOSS) top.add(new SkyWalk.At(x, y, z));
                        });
                        for (SkyShapes.Shape o : SkyLayout.shapesNear(l, P, x0, z0))
                            if (!(o instanceof SkyStairs.StairShape k && k.s().equals(s)) && !(o instanceof SkyShapes.RockShape q && q.r().equals(s.foot()))) o.fill( // (its own foot it may lean on)
                                    x0, z0, (x, y, z, m) -> {
                                if ((own.contains(new SkyWalk.At(x, y, z)) || top.contains(new SkyWalk.At(x, y - 1, z)) || top.contains(new SkyWalk.At(x, y - 2, z))) && !SkyWalk.VINES.contains(m) && y < n.top() - 2 && hit.add(new SkyWalk.At(x, y, z))) kinds.add(o.getClass().getSimpleName());
                            });
                    }
                if (hit.isEmpty()) continue;
                cut++;
                where.append("\n").append(n).append(" by ").append(kinds).append(" at ").append(hit.iterator().next());
            }
        assertTrue(all > 10 && cut == 0, cut + " of " + all + " stairs run into something" + where);
    }
}
