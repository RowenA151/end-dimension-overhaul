package io.github.rowena151.endoverhaul.skylayer;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The ruins of the Starward Shoals (docs/22): how often they come, that they stand clear, and that what is in them can be reached from their islet. */
class SkyRuinsTest {
    private static final SkyLayout.Params P = SkyLayout.Params.DEFAULT;
    private static final Set<Mat> VINES = EnumSet.of(Mat.VINE, Mat.VINE_RIPE, Mat.VINE_TIP);

    private record At(int x, int y, int z) {}

    private record World(SkyRuins.Ruin r, SkyLayout.Rock by, Map<At, Mat> blocks) {
        boolean solid(int x, int y, int z) {
            Mat m = blocks.get(new At(x, y, z));
            return m != null && !VINES.contains(m) && m != Mat.SHULKER;
        }

        /** Whether a player can be with their feet at (x, y, z): on the ground there, or holding on to a vine. */
        boolean hold(int x, int y, int z) {
            return !solid(x, y, z) && !solid(x, y + 1, z) && (solid(x, y - 1, z) || VINES.contains(blocks.get(new At(x, y, z))));
        }
    }

    private static SkyLayout.Rock largest(ClusterLattice l, int i, int j) {
        SkyLayout.Rock by = null;
        for (SkyLayout.Rock r : SkyLayout.shoals(l, P, i, j)) if (by == null || r.radius() > by.radius()) by = r;
        return by;
    }

    private static World world(ClusterLattice l, SkyRuins.Ruin r, SkyLayout.Rock by) {
        Map<At, Mat> out = new HashMap<>();
        int far = 34;
        for (int cx = (r.x() - far) >> 4; cx <= (r.x() + far) >> 4; cx++)
            for (int cz = (r.z() - far) >> 4; cz <= (r.z() + far) >> 4; cz++)
                for (SkyShapes.Shape s : SkyLayout.shapesNear(l, P, cx << 4, cz << 4)) s.fill(cx << 4, cz << 4, (x, y, z, m) -> out.put(new At(x, y, z), m));
        return new World(r, by, out);
    }

    /** Eight ruins of each kind, from several worlds. */
    private static List<World> some() {
        Map<SkyRuins.Kind, Integer> have = new EnumMap<>(SkyRuins.Kind.class);
        List<World> out = new ArrayList<>();
        for (long seed : new long[] {20261214L, 5, -77})
            for (int i = -12; i <= 12; i++)
                for (int j = -12; j <= 12; j++) {
                    ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
                    SkyRuins.Ruin r = SkyRuins.ruin(l, P, i, j);
                    if (r != null && have.merge(r.kind(), 1, Integer::sum) <= 8) out.add(world(l, r, largest(l, i, j)));
                }
        assertEquals(16, out.size(), "ruins found " + have);
        return out;
    }

    @Test
    void theyAreRareAndStandClear() {
        int cells = 0, ruins = 0, towers = 0;
        for (long seed : new long[] {1, 20261214L}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            for (int i = -30; i <= 30; i++)
                for (int j = -30; j <= 30; j++) {
                    cells++;
                    SkyRuins.Ruin r = SkyRuins.ruin(l, P, i, j);
                    if (r == null) continue;
                    ruins++;
                    if (r.kind() == SkyRuins.Kind.TORN_TOWER) towers++;
                    SkyLayout.Rock by = largest(l, i, j);
                    for (int a = i - 1; a <= i + 1; a++)
                        for (int b = j - 1; b <= j + 1; b++)
                            for (SkyLayout.Rock o : SkyLayout.shoals(l, P, a, b))
                                if (!o.equals(by)) assertTrue(Math.hypot(o.x() - r.x(), o.z() - r.z()) >= 13 + o.radius() * 1.24, "an islet grown into " + r);
                }
        }
        double share = ruins / (double) cells;
        System.out.println("sky ruins: " + ruins + " in " + cells + " cells, " + towers + " towers");
        assertTrue(share > 0.06 && share < 0.2, ruins + " ruins in " + cells + " cells");
        assertTrue(towers > ruins * 0.3 && towers < ruins * 0.85, towers + " towers of " + ruins);
    }

    /** Every place a player can get to from {@code from}: steps, climbs of one, jumps over two blocks, drops of three, and up and down a vine. */
    private static Set<At> reach(World w, At from) {
        Set<At> seen = new HashSet<>(Set.of(from));
        ArrayDeque<At> next = new ArrayDeque<>(seen);
        while (!next.isEmpty()) {
            At p = next.poll();
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++)
                    for (int dy = 1; dy >= -3; dy--) {
                        double d = Math.hypot(dx, dz);
                        if (d > 3.2 || d == 0 && dy == 0) continue;
                        At q = new At(p.x + dx, p.y + dy, p.z + dz);
                        if (!w.hold(q.x, q.y, q.z) || dy > 0 && w.solid(p.x, p.y + 2, p.z)) continue;
                        int mx = p.x + Math.round(dx / 2f), mz = p.z + Math.round(dz / 2f), hi = Math.max(p.y, q.y);
                        if (d > 1.5 && (w.solid(mx, hi, mz) || w.solid(mx, hi + 1, mz) || w.solid(p.x, p.y + 2, p.z))) continue;
                        if (seen.add(q)) next.add(q);
                    }
        }
        return seen;
    }

    @Test
    void whatIsInThemCanBeReachedFromTheirIsletAndLeft() {
        for (World w : some()) {
            At start = null; // on the islet's own ground, not up one of its needles
            for (int d = 0; start == null; d++)
                for (int y = w.by.top() + 4; y >= w.by.top() - 2 && start == null; y--)
                    if (w.hold(w.by.x() + d % 7 - 3, y, w.by.z() + d / 7 - 3)) start = new At(w.by.x() + d % 7 - 3, y, w.by.z() + d / 7 - 3);
            Set<At> on = reach(w, start);
            int prizes = 0;
            for (var b : w.blocks.entrySet()) {
                if (b.getValue() != Mat.RUIN_URN && !b.getValue().name().startsWith("CITY_CHEST")) continue;
                prizes++;
                At p = b.getKey();
                At by = on.stream().filter(q -> Math.abs(q.x - p.x) <= 1 && Math.abs(q.z - p.z) <= 1 && Math.abs(q.y - p.y) <= 1).findAny().orElse(null);
                assertNotNull(by, "no way to the " + b.getValue() + " at " + p + " of " + w.r);
                assertTrue(reach(w, by).contains(start), "no way back from " + p + " of " + w.r);
            }
            assertEquals(w.r.kind() == SkyRuins.Kind.TORN_TOWER ? 1 : w.r.urns(), prizes, "prizes of " + w.r);
        }
    }

    @Test
    void theyKeepToTheSkyAndNothingHangsFromNothing() {
        for (World w : some()) {
            int shulkers = 0;
            for (var b : w.blocks.entrySet()) {
                At p = b.getKey();
                Mat m = b.getValue();
                if (Math.hypot(p.x - w.r.x(), p.z - w.r.z()) > 13) continue;
                assertTrue(p.y >= P.biomeBottom() && p.y <= 447, m + " out of the sky at " + p);
                if (m == Mat.SHULKER) shulkers++;
                if (m == Mat.SHULKER || m == Mat.RUIN_URN) assertTrue(w.solid(p.x, p.y - 1, p.z), m + " on nothing at " + p);
                if (VINES.contains(m)) assertTrue(w.blocks.get(new At(p.x, p.y + 1, p.z)) != null, "a vine from nothing at " + p + " of " + w.r);
            }
            assertEquals(w.r.kind() == SkyRuins.Kind.TORN_TOWER ? w.r.shulkers() : 0, shulkers, "shulkers of " + w.r);
        }
    }
}
