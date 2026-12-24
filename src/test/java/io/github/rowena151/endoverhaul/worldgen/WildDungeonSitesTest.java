package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Every dungeon theme turns up within a sensible journey (gallery finding 5, Dec 21: the first Lantern Crypt was 294,000
 * blocks out, the first Chime Warren 68,000): measured over the CI's seeds, by the free-standing arenas alone (the gates
 * only add to them), from where players come into the End and from the first dragon's Eyrie.
 */
class WildDungeonSitesTest {
    private static final long[] SEEDS = {20261214L, 1L, 2L, 3L, 77L, 123456789L, -42L, 987654321L};
    private static final double MOST = 15_000;

    @Test
    void theLooksAreDealtSoTwoStepsHoldThemAll() {
        for (long seed : SEEDS)
            for (int i = -7; i <= 7; i++)
                for (int j = -7; j <= 7; j++) {
                    EnumSet<ArenaStyle> s = EnumSet.noneOf(ArenaStyle.class);
                    for (int a = -2; a <= 2; a++)
                        for (int b = -2; b <= 2; b++) if (Math.abs(a) + Math.abs(b) <= 2) s.add(WildDungeonSites.styleOf(seed, i + a, j + b));
                    assertEquals(ArenaStyle.values().length, s.size(), "seed " + seed + " square " + i + "," + j + " lacks a look: " + s);
                }
    }

    @Test
    void everyThemeLiesWithinReachOfSpawn() {
        int homes = 0, all = 0;
        long began = System.nanoTime();
        Map<ArenaStyle, int[]> home = new EnumMap<>(ArenaStyle.class);
        for (long seed : SEEDS) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            io.github.rowena151.endoverhaul.lattice.EndLattice.setActiveSeed(seed);
            Cluster c = l.nearestCluster(0, 0);
            double e = l.settings().endScale();
            for (double[] from : new double[][] {{0, 0}, {c.centerX() * e, c.centerZ() * e}}) {
                Map<ArenaStyle, Double> d = new EnumMap<>(ArenaStyle.class);
                for (WildDungeonSites.Site s : WildDungeonSites.near(l, from[0], from[1], MOST * 1.3)) {
                    d.putIfAbsent(s.style(), s.distance(from[0], from[1]));
                    int[] h = home.computeIfAbsent(s.style(), k -> new int[2]);
                    h[1]++;
                    all++;
                    if (s.home()) {
                        h[0]++;
                        homes++;
                    }
                }
                StringBuilder sb = new StringBuilder();
                d.forEach((k, v) -> sb.append(' ').append(k).append(' ').append(Math.round(v)));
                System.out.println("dungeon themes, seed " + seed + " from " + Math.round(from[0]) + "," + Math.round(from[1]) + ":" + sb);
                for (ArenaStyle s : ArenaStyle.values()) {
                    assertTrue(d.containsKey(s), "seed " + seed + ": no " + s + " within " + MOST * 1.3);
                    assertTrue(d.get(s) <= MOST, "seed " + seed + ": the nearest " + s + " is " + Math.round(d.get(s)) + " blocks off");
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        home.forEach((k, v) -> sb.append(' ').append(k).append(' ').append(v[0]).append('/').append(v[1]));
        System.out.println("planning " + all + " arenas took " + (System.nanoTime() - began) / 1_000_000 + " ms");
        System.out.println("arenas on their own ground: " + homes + " of " + all + ":" + sb);
        assertTrue(homes > all * 0.65, "too many arenas off their own ground: " + homes + " of " + all);
    }

    /** The round of Dec 24: arenas stood on the arrival room and its court (seed 77 at -11731, 6339, seen in a world). */
    @Test
    void noArenaStandsOnAnArrivalRoom() {
        int reach = io.github.rowena151.endoverhaul.structure.DungeonIslandPiece.reach(DungeonConfig.islandRadius());
        for (long[] was : new long[][] {{77, -11731, 6339}, {77, 22860, -15174}, {4, -23794, -21163}, {-42, -15620, 14103}, {1, 6571, 3549}, {20261214, 18296, -12980}}) {
            ClusterLattice l = new ClusterLattice(was[0], LatticeSettings.DEFAULT);
            io.github.rowena151.endoverhaul.lattice.EndLattice.setActiveSeed(was[0]);
            assertFalse(WildDungeonSites.stands(l, (int) was[1], (int) was[2], reach), "seed " + was[0] + ": an arena may stand at " + was[1] + ", " + was[2]);
            double e = l.settings().endScale();
            for (WildDungeonSites.Site s : WildDungeonSites.near(l, was[1], was[2], 5000)) {
                var sat = l.nearestSatellite(s.x() / e, s.z() / e);
                double d = Math.hypot(sat.x() * e - s.x(), sat.z() * e - s.z());
                assertTrue(d >= reach + DungeonConfig.wildSatelliteClearance(), "seed " + was[0] + ": " + s + " lies " + Math.round(d) + " blocks from a satellite");
            }
        }
    }

    @Test
    void sitesKeepTheirSquareAndRepeat() {
        ClusterLattice l = new ClusterLattice(5L, LatticeSettings.DEFAULT);
        int span = DungeonConfig.wildSpacingChunks() * 16;
        for (int i = -3; i <= 3; i++)
            for (int j = -3; j <= 3; j++) {
                var s = WildDungeonSites.site(l, i, j);
                if (s.isEmpty()) continue;
                assertEquals(i, Math.floorDiv(s.get().x(), span));
                assertEquals(j, Math.floorDiv(s.get().z(), span));
                WildDungeonSites.clearCache();
                assertEquals(s, WildDungeonSites.site(l, i, j));
            }
    }
}
