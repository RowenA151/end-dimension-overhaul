package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.config.TerrainShapeConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import org.junit.jupiter.api.Test;

/** Waymark Arches (Dec 21): the End Wastes' arches are taller, and each within range of a well opens toward it. */
class WaymarkArchTest {
    @Test
    void waymarksOpenTowardTheirWell() {
        int waymarks = 0, pointing = 0, other = 0, low = 0;
        for (long seed : new long[] {20261214L, 2L, 3L, 4L}) {
            ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
            TallTerrain.Settings ts = TerrainShapeConfig.tallTerrain();
            int cell = TerrainShapeConfig.features().cell();
            for (int ci = -30; ci < 30; ci++)
                for (int cj = -30; cj < 30; cj++) {
                    if (!(TallTerrainDensity.cell(l, ts, ci, cj, cell) instanceof TallTerrain.Arch a)) continue;
                    if (!a.waymark()) {
                        other++;
                        continue;
                    }
                    waymarks++;
                    assertTrue(a.rise() >= 10, "a waymark rises only " + a.rise());
                    if (a.rise() < 16) low++; // on high land the arches' own ceiling cuts it down
                    if (!a.pointsToWell()) continue;
                    pointing++;
                    // the span runs square to the way to the well, so the opening faces it
                    double to = Math.atan2(a.wellZ() - a.z(), a.wellX() - a.x());
                    assertEquals(0, Math.cos(a.angle() - to), 1e-9, "the arch's opening doesn't face its well");
                    assertTrue(Math.hypot(a.wellX() - a.x(), a.wellZ() - a.z()) <= TerrainShapeConfig.waymarkWellRange() + 1);
                }
        }
        System.out.println("waymark arches " + waymarks + " (" + pointing + " pointing), other arches " + other);
        // about one per 800-1,300 blocks of End Wastes (Rowen: "about one per 800"): the mean of eight seeds is about 75 in this square (82 on the old, boxy patches)
        assertTrue(waymarks >= 240 && pointing >= waymarks / 3, waymarks + " waymarks, " + pointing + " pointing to a well");
        assertTrue(low <= waymarks / 10, low + " of " + waymarks + " waymarks rise under 16 blocks");
    }
}
