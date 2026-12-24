package io.github.rowena151.endoverhaul.skylayer;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The Great Shoals (docs/22): clear of the sky's other places, whole, and walked from the stones in their lee to the vent and out of the cave. */
class SkyGreatTest {
    private static final SkyLayout.Params P = SkyLayout.Params.DEFAULT;

    private record Spot(ClusterLattice l, SkyGreat.Great g) {}

    private static List<Spot> some(int each) {
        List<Spot> out = new ArrayList<>();
        for (long seed : new long[] {20261214L, 5, -77, 4242}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            int n = 0;
            for (int i = -5; i <= 5 && n < each; i++)
                for (int j = -5; j <= 5 && n < each; j++) {
                    SkyGreat.Great g = SkyGreat.great(l, P, i, j);
                    if (g == null) continue;
                    out.add(new Spot(l, g));
                    n++;
                }
        }
        return out;
    }

    @Test
    void theyLieInOpenSkyClearOfItsOtherPlaces() {
        int found = 0, cells = 0, stones = 0;
        for (long seed : new long[] {1, 20261214L, -77}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            for (int i = -10; i <= 10; i++)
                for (int j = -10; j <= 10; j++) {
                    cells++;
                    SkyGreat.Great g = SkyGreat.great(l, P, i, j);
                    if (g == null) continue;
                    found++;
                    stones += g.stones().size();
                    for (int k = -1; k <= 1; k++) {
                        int[] c = g.column(g.length() * k, 0);
                        assertEquals(SkyLayout.Biome.STARWARD_SHOALS, SkyLayout.biomeAt(l, P, c[0], 360, c[1]));
                    }
                }
        }
        assertTrue(found > cells * 0.4, "Great Shoals: " + found + " in " + cells);
        assertTrue(stones > found * 4, "stones: " + stones + " by " + found);
    }

    @Test
    void nothingElseGrowsIntoOne() {
        for (Spot s : some(12)) {
            SkyGreat.Great g = s.g();
            for (int cx = (g.x() - 80) >> 4; cx <= (g.x() + 80) >> 4; cx++)
                for (int cz = (g.z() - 80) >> 4; cz <= (g.z() + 80) >> 4; cz++) {
                    Set<SkyWalk.At> own = new HashSet<>();
                    int x0 = cx << 4, z0 = cz << 4;
                    new SkyGreat.GreatShape(g, P.dressing()).fill(x0, z0, (x, y, z, m) -> {
                        assertTrue(x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16, "written outside its chunk");
                        assertTrue(y >= P.biomeBottom() - 4 && y < 391, "a block at y " + y);
                        own.add(new SkyWalk.At(x, y, z));
                    });
                    for (SkyShapes.Shape o : SkyLayout.shapesNear(s.l(), P, x0, z0))
                        if (!(o instanceof SkyGreat.GreatShape)) o.fill(x0, z0, (x, y, z, m) -> assertFalse(own.contains(new SkyWalk.At(x, y, z)), o + " grows into " + g));
                }
        }
    }

    @Test
    void itIsWalkedFromItsStonesToItsVentAndOutOfItsCave() {
        List<String> bad = new ArrayList<>();
        for (Spot s : some(10)) {
            SkyGreat.Great g = s.g();
            SkyWalk w = SkyWalk.of(s.l(), P, g.x(), g.z(), SkyGreat.REACH);
            int[] flat = g.flat(), vent = g.vent(), cave = g.cave(), mouth = g.mouth();
            Set<SkyWalk.At> back = w.reach(new SkyWalk.At(flat[0], flat[1] + 1, flat[2]));
            if (!back.contains(new SkyWalk.At(vent[0], vent[1] + 1, vent[2]))) bad.add("flat to vent " + g);
            Set<SkyWalk.At> in = w.reach(new SkyWalk.At(mouth[0], mouth[1] + 1, mouth[2]));
            if (in.stream().noneMatch(a -> Math.abs(a.x() - cave[0]) <= 1 && Math.abs(a.z() - cave[2]) <= 1 && a.y() <= cave[1] + 2)) bad.add("mouth to cave " + g);
            // the beam's way is open all the way up, and it ends over the rim
            for (int y = cave[1] + 2; y < cave[1] + 4 * SkyGreat.BEAM; y++)
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (w.solid(cave[0] + dx, y, cave[2] + dz)) bad.add("vent stopped at y " + y + " in " + g);
            if (cave[1] + 1 + 4 * SkyGreat.BEAM < vent[1] + 2) bad.add("the beam ends under the rim, " + (cave[1] + 1 + 4 * SkyGreat.BEAM) + " of " + vent[1]);
            if (w.blocks().get(new SkyWalk.At(cave[0], cave[1] + 1, cave[2])) != Mat.UPFALL_BEAM || !w.solid(cave[0], cave[1], cave[2])) bad.add("no beam on the floor of " + g);
            // no holes in its back but the vent: under all its open ground lie three blocks of rock
            for (int u = 14; u < g.length(); u++) // ahead of the leaning blades
                for (int v = -g.width(); v < g.width(); v++) {
                    int[] c = g.column(u, v);
                    if (SkyGreat.spread(g, c[0], c[1]) > 0.7 || Math.hypot(u - g.length() * SkyGreat.VENT, v) < 6) continue;
                    int y = SkyGreat.top(g, c[0], c[1]);
                    if (w.solid(c[0], y, c[1]) && !w.solid(c[0], y - 1, c[1]) || !w.solid(c[0], y - 6, c[1]) && !w.solid(c[0], y - 2, c[1])) bad.add("thin ground at " + c[0] + " " + y + " " + c[1] + " in " + g);
                }
            int hoard = 0, tears = 0, chorus = 0, leaks = 0;
            for (var e : w.blocks().entrySet()) {
                if (g.across(e.getKey().x(), e.getKey().z()) > g.width() * 1.3 || Math.abs(g.along(e.getKey().x(), e.getKey().z())) > g.length() || Math.abs(g.across(e.getKey().x(), e.getKey().z())) > g.width() * 1.3) continue;
                SkyWalk.At a = e.getKey();
                if (e.getValue() == Mat.HOARD) hoard++;
                if (e.getValue() == Mat.CHORUS) chorus++;
                if (e.getValue() != Mat.TEARS) continue;
                tears++;
                for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}}) if (w.blocks().get(new SkyWalk.At(a.x() + d[0], a.y() + d[1], a.z() + d[2])) == null) leaks++;
            }
            if (hoard < 6 || tears < 60 || chorus < 8 || leaks > 0) bad.add("hoard " + hoard + " tears " + tears + " chorus " + chorus + " leaks " + leaks + " in " + g);
        }
        assertTrue(bad.isEmpty(), bad.size() + ": " + String.join("\n", bad.stream().map(b -> b.replaceAll("stones=.*", "")).toList()));
    }

    /** Hopped to: from the back to its stones, by jumps a gap crystal-free players make with a bridge of four blocks at most. */
    @Test
    void itsStonesLieAHopApart() {
        for (Spot s : some(20)) {
            SkyLayout.Rock last = null;
            for (SkyLayout.Rock r : s.g().stones()) {
                double gap = SkyGreat.off(s.g(), r);
                assertTrue(gap >= P.shoalGapMin() - 0.5, "a stone in the rock, " + gap);
                if (last != null && gap > P.shoalGapMax() + 3) assertTrue(SkyShapes.hop(last, r)[0] <= P.shoalGapMax() + 3, "a stone out of reach");
                last = r;
            }
        }
    }

    @Test
    void theShoalsGatherAndThinOut() {
        ClusterLattice l = new ClusterLattice(20261214L, LatticeSettings.DEFAULT);
        int crowded = 0, thin = 0, n = 0;
        double sum = 0;
        for (int i = -60; i < 60; i++)
            for (int j = -60; j < 60; j++) {
                double c = SkyLayout.crowd(l, P, i, j);
                sum += c;
                n++;
                if (c > 1.4) crowded++;
                if (c < 0.6) thin++;
            }
        assertEquals(1, sum / n, 0.15, "as many islets as before, on the whole");
        assertTrue(crowded > n / 8 && thin > n / 8, crowded + " crowded and " + thin + " thin of " + n);
    }
}
