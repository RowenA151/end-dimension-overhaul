package io.github.rowena151.endoverhaul.skylayer;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The ruins of the Starward Shoals (docs/22): how often they come, that they stand clear, and that what is in them can be reached from their islet. */
class SkyRuinsTest {
    private static final SkyLayout.Params P = SkyLayout.Params.DEFAULT;
    private record World(SkyRuins.Ruin r, SkyLayout.Rock by, SkyWalk land) {}

    private static SkyLayout.Rock largest(ClusterLattice l, int i, int j) {
        SkyLayout.Rock by = null;
        for (SkyLayout.Rock r : SkyLayout.shoals(l, P, i, j)) if (by == null || r.radius() > by.radius()) by = r;
        return by;
    }

    private static World world(ClusterLattice l, SkyRuins.Ruin r, SkyLayout.Rock by) {
        return new World(r, by, SkyWalk.of(l, P, r.x(), r.z(), 34));
    }

    /** Eight ruins of each kind, from several worlds. */
    private static List<World> some() {
        Map<SkyRuins.Kind, Integer> have = new EnumMap<>(SkyRuins.Kind.class);
        List<World> out = new ArrayList<>();
        for (long seed : new long[] {20261214L, 5, -77})
            for (int i = -24; i <= 24; i++)
                for (int j = -24; j <= 24; j++) {
                    ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
                    SkyRuins.Ruin r = SkyRuins.ruin(l, P, i, j);
                    if (r != null && have.merge(r.kind(), 1, Integer::sum) <= 8) out.add(world(l, r, largest(l, i, j)));
                }
        assertEquals(24, out.size(), "ruins found " + have);
        return out;
    }

    @Test
    void theyAreRareAndStandClear() {
        int cells = 0, ruins = 0, towers = 0, ships = 0;
        for (long seed : new long[] {1, 20261214L}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            for (int i = -30; i <= 30; i++)
                for (int j = -30; j <= 30; j++) {
                    cells++;
                    SkyRuins.Ruin r = SkyRuins.ruin(l, P, i, j);
                    if (r == null) continue;
                    ruins++;
                    if (r.kind() == SkyRuins.Kind.TORN_TOWER) towers++;
                    if (r.kind() == SkyRuins.Kind.STRANDED_SHIP) ships++;
                    SkyLayout.Rock by = largest(l, i, j);
                    for (int a = i - 1; a <= i + 1; a++)
                        for (int b = j - 1; b <= j + 1; b++)
                            for (SkyLayout.Rock o : SkyLayout.shoals(l, P, a, b))
                                if (!o.equals(by)) assertTrue(Math.hypot(o.x() - r.x(), o.z() - r.z()) >= (r.kind() == SkyRuins.Kind.TORN_TOWER && !r.turret() ? SkyRuins.ALONE : r.kind().reach) + SkyShapes.farthest(o), "an islet grown into " + r);
                }
        }
        double share = ruins / (double) cells;
        System.out.println("sky ruins: " + ruins + " in " + cells + " cells, " + towers + " towers, " + ships + " ships");
        assertTrue(share > 0.015 && share < 0.05, ruins + " ruins in " + cells + " cells");
        assertTrue(towers > ruins * 0.22 && towers < ruins * 0.6, towers + " towers of " + ruins);
        assertTrue(ships > ruins * 0.15 && ships < ruins * 0.5, ships + " ships of " + ruins);
    }

    /** Where {@code locate skyruin} sends a player: nothing at their feet or head, ground at most a step below. */
    @Test
    void theWayInIsClear() {
        int ruins = 0;
        for (long seed : new long[] {20261214L, 104729})
            for (int i = -28; i <= 28; i++)
                for (int j = -28; j <= 28; j++) {
                    ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
                    SkyRuins.Ruin r = SkyRuins.ruin(l, P, i, j);
                    if (r == null) continue;
                    ruins++;
                    SkyWalk land = world(l, r, largest(l, i, j)).land;
                    int[] d = r.door();
                    assertTrue(!land.solid(d[0], d[1] + 1, d[2]) && !land.solid(d[0], d[1] + 2, d[2]), "the way in is walled up at " + r);
                    assertTrue(land.solid(d[0], d[1], d[2]) || land.solid(d[0], d[1] - 1, d[2]), "no ground at the way in to " + r);
                }
        assertTrue(ruins > 100, ruins + " ruins");
    }

    @Test
    void whatIsInThemCanBeReachedFromTheirIsletAndLeft() {
        for (World w : some()) {
            SkyWalk.At start = null; // on the islet's own ground, not up one of its needles
            for (int d = 0; start == null; d++)
                for (int y = w.by.top() + 4; y >= w.by.top() - 2 && start == null; y--)
                    if (w.land.hold(w.by.x() + d % 7 - 3, y, w.by.z() + d / 7 - 3)) start = new SkyWalk.At(w.by.x() + d % 7 - 3, y, w.by.z() + d / 7 - 3);
            Set<SkyWalk.At> on = w.land.reach(start);
            int prizes = 0;
            for (var b : w.land.blocks().entrySet()) {
                if (b.getValue() == Mat.WICK) assertTrue(on.contains(b.getKey()), "no way to the Wick at " + b.getKey() + " of " + w.r);
                if (b.getValue() != Mat.RUIN_URN && !b.getValue().name().startsWith("CITY_VAULT") && !b.getValue().name().startsWith("SHIP_VAULT")) continue;
                prizes++;
                SkyWalk.At p = b.getKey();
                SkyWalk.At by = on.stream().filter(q -> Math.abs(q.x() - p.x()) <= 1 && Math.abs(q.z() - p.z()) <= 1 && Math.abs(q.y() - p.y()) <= 1).findAny().orElse(null);
                assertNotNull(by, "no way to the " + b.getValue() + " at " + p + " of " + w.r);
                assertTrue(w.land.reach(by).contains(start), "no way back from " + p + " of " + w.r);
            }
            assertEquals(w.r.kind() == SkyRuins.Kind.TORN_TOWER ? w.r.turret() ? 2 : 1 : w.r.urns() + (w.r.kind() == SkyRuins.Kind.STRANDED_SHIP ? 1 : 0), prizes, "prizes of " + w.r);
        }
    }

    @Test
    void theyKeepToTheSkyAndNothingHangsFromNothing() {
        for (World w : some()) {
            int shulkers = 0, wicks = 0, stilled = 0;
            for (var b : w.land.blocks().entrySet()) {
                SkyWalk.At p = b.getKey();
                Mat m = b.getValue();
                if (Math.hypot(p.x() - w.r.x(), p.z() - w.r.z()) > w.r.kind().reach) continue;
                assertTrue(p.y() >= P.biomeBottom() && p.y() <= 447, m + " out of the sky at " + p);
                if (m == Mat.SHULKER) shulkers++;
                if (m == Mat.WICK) wicks++;
                if (m == Mat.STILLED || m == Mat.MENDER) stilled++;
                if (m.living() || m == Mat.RUIN_URN) assertTrue(w.land.solid(p.x(), p.y() - 1, p.z()), m + " on nothing at " + p);
                if (SkyWalk.VINES.contains(m)) assertTrue(w.land.blocks().get(new SkyWalk.At(p.x(), p.y() + 1, p.z())) != null, "a vine from nothing at " + p + " of " + w.r);
            }
            assertEquals(w.r.shulkers() * (w.r.kind() == SkyRuins.Kind.SLIPPED_MOORING ? 0 : 1), shulkers, "shulkers of " + w.r);
            assertEquals(w.r.kind() == SkyRuins.Kind.TORN_TOWER && w.r.resident() ? 1 : 0, wicks, "Wicks of " + w.r);
            assertEquals(w.r.kind() == SkyRuins.Kind.STRANDED_SHIP && w.r.resident() ? 1 : 0, stilled, "Stilled of " + w.r);
        }
    }

    /** The top of a mooring's vine has ground square beside it with room to stand, not just at a corner. */
    @Test
    void aMooringsVineIsClimbedOutOfStraight() {
        for (World w : some()) {
            if (w.r.kind() != SkyRuins.Kind.SLIPPED_MOORING) continue;
            int g = w.r.ground(), out = 0;
            for (var b : w.land.blocks().entrySet()) {
                SkyWalk.At p = b.getKey();
                if (p.y() != g + 1 || !SkyWalk.VINES.contains(b.getValue()) || Math.hypot(p.x() - w.r.x(), p.z() - w.r.z()) > 5) continue;
                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                    if (w.land.solid(p.x() + d[0], g, p.z() + d[1]) && !w.land.solid(p.x() + d[0], g + 1, p.z() + d[1]) && !w.land.solid(p.x() + d[0], g + 2, p.z() + d[1])) out++;
            }
            assertTrue(out > 0, "no straight way out of the shaft of " + w.r);
        }
    }

    /** From the ground through the hole into a ship's hold, on up to its cabin and its deck; and its figurehead still on its beak. */
    @Test
    void aStrandedShipIsWalkedFromStemToStern() {
        for (World w : some()) {
            if (w.r.kind() != SkyRuins.Kind.STRANDED_SHIP) continue;
            int[] d = w.r.door();
            SkyWalk.At in = null;
            for (int y = d[1] + 4; y >= d[1] - 1 && in == null; y--) if (w.land.hold(d[0], y, d[2])) in = new SkyWalk.At(d[0], y, d[2]);
            assertNotNull(in, "nowhere to stand at the way in to " + w.r);
            Set<SkyWalk.At> on = w.land.reach(in);
            for (int[] place : new int[][] {{0, 3, 12}, {0, 6, 23}, {1, 8, 11}, {1, 10, 24}}) { // hold, cabin, deck, after deck
                int[] c = SkyShipwreck.cell(w.r, place[0], place[1], place[2]);
                assertTrue(on.contains(new SkyWalk.At(c[0], c[1], c[2])), "no way to " + Arrays.toString(place) + " of " + w.r);
            }
            int heads = 0, husks = 0, cargo = 0, props = 0;
            for (var b : w.land.blocks().entrySet()) {
                SkyWalk.At p = b.getKey();
                String m = b.getValue().name();
                if (Math.hypot(p.x() - w.r.x(), p.z() - w.r.z()) > w.r.kind().reach) continue;
                if (m.startsWith("HEAD_")) heads++;
                if (!m.startsWith("HUSK_") && !m.startsWith("HEAD_")) continue;
                if (m.startsWith("HUSK_")) husks++;
                int[] face = m.endsWith("EAST") ? new int[] {1, 0} : m.endsWith("WEST") ? new int[] {-1, 0} : m.endsWith("SOUTH") ? new int[] {0, 1} : new int[] {0, -1};
                assertTrue(w.land.solid(p.x() - face[0], p.y(), p.z() - face[1]), m + " hangs on nothing at " + p + " of " + w.r);
                assertFalse(w.land.solid(p.x() + face[0], p.y(), p.z() + face[1]), m + " looks at a wall at " + p + " of " + w.r);
            }
            // beside it on the ground: props on the side away from its islet, what was thrown out on the other
            int[] way = SkyRuins.way(w.r);
            for (var b : w.land.blocks().entrySet()) {
                int dx = b.getKey().x() - w.r.x(), dz = b.getKey().z() - w.r.z(), a = dx * way[0] + dz * way[1], c = Math.abs(dx * way[1]) + Math.abs(dz * way[0]);
                if (a == -5 && c < 9 && b.getValue() == Mat.PURPUR_PILLAR) props++;
                if (a >= 5 && a <= 11 && c < 9 && Set.of(Mat.PURPUR_PILLAR, Mat.PURPUR_BEAM_X, Mat.PURPUR_BEAM_Z, Mat.PURPUR, Mat.PURPUR_SLAB, Mat.END_STONE_BRICKS, Mat.CHISELED_BRICKS).contains(b.getValue())) cargo++;
            }
            assertEquals(1, heads, "figureheads of " + w.r);
            assertTrue(husks >= 5, husks + " husks of " + w.r);
            assertTrue(props >= 6, props + " blocks of props of " + w.r);
            assertTrue(cargo >= 7, cargo + " blocks of cargo of " + w.r);
        }
    }
}
